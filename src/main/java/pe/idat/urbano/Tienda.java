package pe.idat.urbano;

import com.google.gson.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.sqlite.SQLiteConfig;

final class Tienda {
    record Producto(String id, String name, int price, String category) {}
    static final List<Producto> CATALOGO = List.of(
        new Producto("polo","Polo de algodón",3990,"Polos"),
        new Producto("jogger","Pantalón jogger",6990,"Pantalones"),
        new Producto("casaca","Casaca de denim",11990,"Casacas"));
    private static final Map<String,Integer> PRECIOS = CATALOGO.stream().collect(
        java.util.stream.Collectors.toMap(Producto::id, Producto::price));
    private static final SecureRandom RANDOM = new SecureRandom();
    private final String url;
    private final SQLiteConfig config = new SQLiteConfig();

    static final class ErrorCliente extends RuntimeException {
        final int status;
        ErrorCliente(int status, String mensaje) { super(mensaje); this.status = status; }
    }
    record Respuesta(Object datos, String cookie) {}
    Tienda(Path archivo) throws Exception {
        Files.createDirectories(archivo.toAbsolutePath().getParent());
        url = "jdbc:sqlite:" + archivo.toAbsolutePath();
        config.enforceForeignKeys(true);
        config.setBusyTimeout(10000);
        config.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
        try (var recurso = Tienda.class.getResourceAsStream("/esquema.sql");
             var db = conexion(); var sql = db.createStatement()) {
            for (String ddl : new String(recurso.readAllBytes(),StandardCharsets.UTF_8).split(";"))
                if (!ddl.isBlank()) sql.execute(ddl);
        }
    }
    private Connection conexion() throws SQLException { return config.createConnection(url); }
    private static PreparedStatement preparar(Connection db, String sql, Object... args) throws SQLException {
        var stmt = db.prepareStatement(sql);
        for (int i=0; i<args.length; i++) stmt.setObject(i+1,args[i]);
        return stmt;
    }
    private static void escribir(Connection db, String sql, Object... args) throws SQLException {
        try (var stmt = preparar(db,sql,args)) { stmt.executeUpdate(); }
    }
    private static String usuario(Connection db, String token) throws SQLException {
        try (var stmt = preparar(db,"SELECT email FROM sessions WHERE token=? AND expires>?",token,ahora());
             var filas = stmt.executeQuery()) { return filas.next() ? filas.getString(1) : null; }
    }
    private static long ahora() { return Instant.now().getEpochSecond(); }
    private static Map<String,Integer> carrito(Connection db, String correo) throws SQLException {
        var lineas = new LinkedHashMap<String,Integer>();
        try (var stmt = preparar(db,"SELECT product,quantity FROM cart WHERE email=?",correo);
             var filas = stmt.executeQuery()) {
            while (filas.next()) if (PRECIOS.containsKey(filas.getString(1)))
                lineas.put(filas.getString(1),filas.getInt(2));
        }
        return lineas;
    }
    Object estado(String token) throws SQLException {
        try (var db = conexion()) {
            String correo = usuario(db,token);
            var datos = new LinkedHashMap<String,Object>();
            datos.put("user",correo);
            datos.put("products",CATALOGO);
            datos.put("cart",carrito(db,correo));
            return datos;
        }
    }
    private static String texto(JsonObject obj,String campo) {
        var valor=obj.get(campo);
        return valor instanceof JsonPrimitive p && p.isString() ? p.getAsString() : "";
    }
    private static byte[] azar(int longitud) {
        byte[] valor=new byte[longitud];
        RANDOM.nextBytes(valor);
        return valor;
    }
    private static byte[] derivar(String clave,byte[] sal) throws GeneralSecurityException {
        var spec=new PBEKeySpec(clave.toCharArray(),sal,310000,256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); }
    }
    private static Respuesta ok(String cookie) { return new Respuesta(Map.of("ok",true),cookie); }
    private static Respuesta acceso(Connection db,String ruta,JsonObject datos,String token) throws Exception {
        String correo=texto(datos,"email").strip().toLowerCase(Locale.ROOT);
        String clave=texto(datos,"password");
        if (!correo.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || correo.length()>254 || clave.length()>256)
            throw new ErrorCliente(400,"Comprueba el correo y la contraseña.");
        byte[] sal=null, guardado=null;
        try (var stmt=preparar(db,"SELECT salt,digest FROM users WHERE email=?",correo);
             var filas=stmt.executeQuery()) {
            if (filas.next()) { sal=filas.getBytes(1); guardado=filas.getBytes(2); }
        }
        if (ruta.equals("register")) {
            if (clave.length()<8) throw new ErrorCliente(400,"Usa al menos 8 caracteres en la contraseña.");
            if (sal!=null) throw new ErrorCliente(409,"Este correo ya está registrado.");
            sal=azar(16);
            escribir(db,"INSERT INTO users VALUES(?,?,?)",correo,sal,derivar(clave,sal));
            return ok(null);
        }
        byte[] candidato=derivar(clave,sal==null ? new byte[16] : sal);
        if (guardado==null || !MessageDigest.isEqual(guardado,candidato))
            throw new ErrorCliente(401,"Correo o contraseña incorrectos.");
        escribir(db,"DELETE FROM sessions WHERE expires<=? OR token=?",ahora(),token);
        String nuevo=Base64.getUrlEncoder().withoutPadding().encodeToString(azar(32));
        escribir(db,"INSERT INTO sessions VALUES(?,?,?)",nuevo,correo,ahora()+28800);
        return ok("sid="+nuevo+"; Path=/; HttpOnly; SameSite=Strict; Max-Age=28800");
    }
    private static Respuesta compra(Connection db,String correo,String direccion) throws SQLException {
        if (direccion.length()<5 || direccion.length()>200)
            throw new ErrorCliente(400,"Escribe una dirección de 5 a 200 caracteres.");
        var lineas=carrito(db,correo);
        if (lineas.isEmpty()) throw new ErrorCliente(409,"El carrito está vacío.");
        int total=lineas.entrySet().stream().mapToInt(e->PRECIOS.get(e.getKey())*e.getValue()).sum();
        String pedido="HU-"+HexFormat.of().withUpperCase().formatHex(azar(8));
        escribir(db,"INSERT INTO orders VALUES(?,?,?,?,?)",pedido,correo,direccion,total,ahora());
        for (var linea:lineas.entrySet()) escribir(db,"INSERT INTO items VALUES(?,?,?,?)",
            pedido,linea.getKey(),linea.getValue(),PRECIOS.get(linea.getKey()));
        escribir(db,"DELETE FROM cart WHERE email=?",correo);
        return new Respuesta(Map.of("order",pedido,"total",total),null);
    }
    private static Respuesta operar(Connection db,String ruta,JsonObject datos,String token) throws Exception {
        if (ruta.equals("login") || ruta.equals("register")) return acceso(db,ruta,datos,token);
        String correo=usuario(db,token);
        if (correo==null) throw new ErrorCliente(401,"Inicia sesión para continuar.");
        switch (ruta) {
            case "logout":
                escribir(db,"DELETE FROM sessions WHERE token=?",token);
                return ok("sid=; Path=/; HttpOnly; SameSite=Strict; Max-Age=0");
            case "cart":
                String id=texto(datos,"id");
                var cantidad=datos.get("quantity");
                if (!PRECIOS.containsKey(id) || !(cantidad instanceof JsonPrimitive p) ||
                    !p.isNumber() || !p.getAsString().matches("0|[1-9][0-9]?"))
                    throw new ErrorCliente(400,"Selecciona un producto y una cantidad de 0 a 99.");
                int unidades=cantidad.getAsInt();
                if (unidades==0) escribir(db,"DELETE FROM cart WHERE email=? AND product=?",correo,id);
                else escribir(db,"INSERT OR REPLACE INTO cart VALUES(?,?,?)",correo,id,unidades);
                return ok(null);
            case "checkout": return compra(db,correo,texto(datos,"address").strip());
            default: throw new ErrorCliente(404,"Operación desconocida.");
        }
    }
    Respuesta ejecutar(String ruta,JsonObject datos,String token) throws Exception {
        try (var db=conexion()) {
            db.setAutoCommit(false);
            try {
                var respuesta=operar(db,ruta,datos,token);
                db.commit();
                return respuesta;
            } catch (Exception ex) { db.rollback(); throw ex; }
        }
    }
}
