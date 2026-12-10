package pe.idat.urbano;

import com.google.gson.*;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.Map;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class TiendaTest {
    @TempDir Path carpeta;
    Path archivo;
    Tienda tienda;
    String token="";
    final String correo="cliente@example.test";
    final String clave="HiloUrbano42!";

    @BeforeEach void preparar() throws Exception {
        archivo=carpeta.resolve("pruebas.sqlite3");
        tienda=new Tienda(archivo);
        llamar("register",Map.of("email",correo,"password",clave));
    }
    Tienda.Respuesta llamar(String ruta,Map<String,?> datos) throws Exception {
        return tienda.ejecutar(ruta,new Gson().toJsonTree(datos).getAsJsonObject(),token);
    }
    void entrar() throws Exception {
        token=llamar("login",Map.of("email",correo,"password",clave)).cookie().split(";")[0].substring(4);
    }
    void rechazo(int status,String ruta,Map<String,?> datos) {
        assertEquals(status,assertThrows(Tienda.ErrorCliente.class,()->llamar(ruta,datos)).status);
    }
    @Test void compraPersistente() throws Exception {
        entrar();
        llamar("cart",Map.of("id","polo","quantity",2));
        llamar("cart",Map.of("id","jogger","quantity",1));
        var direccion=Map.of("address","Calle de Pruebas 125");
        llamar("checkout",direccion);
        rechazo(409,"checkout",direccion);
        try(var db=DriverManager.getConnection("jdbc:sqlite:"+archivo);var sql=db.createStatement();
            var fila=sql.executeQuery("SELECT total,(SELECT SUM(price*quantity) FROM items WHERE order_id=orders.id) FROM orders")) {
            assertTrue(fila.next());
            assertEquals(14970,fila.getInt(1));
            assertEquals(14970,fila.getInt(2));
            assertFalse(fila.next());
        }
    }
    @Test void accesoDenegado() {
        rechazo(401,"login",Map.of("email",correo,"password","Incorrecta"));
        rechazo(401,"login",Map.of("email","otro@example.test","password",clave));
        rechazo(409,"register",Map.of("email",correo,"password",clave));
        rechazo(401,"cart",Map.of("id","polo","quantity",1));
    }
    @Test void cierreConservaCarrito() throws Exception {
        entrar();
        llamar("cart",Map.of("id","casaca","quantity",1));
        llamar("logout",Map.of());
        var direccion=Map.of("address","Calle de Pruebas 125");
        rechazo(401,"checkout",direccion);
        tienda=new Tienda(archivo);
        entrar();
        assertEquals(11990,((Map<?,?>)llamar("checkout",direccion).datos()).get("total"));
    }
}
