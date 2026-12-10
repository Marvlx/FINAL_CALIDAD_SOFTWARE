package pe.idat.urbano;

import com.google.gson.*;
import com.sun.net.httpserver.*;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.Executors;

public final class Servidor {
    private static final Gson JSON = new GsonBuilder().serializeNulls().create();
    private final Tienda tienda;
    private final Path web = Path.of("tienda/web").toRealPath();

    private Servidor(Path db) throws Exception { tienda=new Tienda(db); }
    public static void main(String[] args) throws Exception {
        int puerto=Integer.getInteger("puerto",18876);
        var app=new Servidor(Path.of(System.getProperty("bd","tienda/datos/tienda.sqlite3")));
        var http=HttpServer.create(new InetSocketAddress("127.0.0.1",puerto),0);
        http.createContext("/",app::atender);
        http.setExecutor(Executors.newCachedThreadPool());
        http.start();
        System.out.println("Urbano: http://127.0.0.1:"+http.getAddress().getPort());
        try { new java.util.concurrent.CountDownLatch(1).await(); }
        finally { http.stop(0); }
    }
    private static void enviar(HttpExchange x,int status,String tipo,byte[] bytes) throws IOException {
        x.getResponseHeaders().set("Content-Type",tipo);
        x.sendResponseHeaders(status,bytes.length);
        x.getResponseBody().write(bytes);
    }
    private static void json(HttpExchange x,int status,Object dato) throws IOException {
        x.getResponseHeaders().set("Cache-Control","no-store");
        enviar(x,status,"application/json; charset=utf-8",JSON.toJson(dato).getBytes(StandardCharsets.UTF_8));
    }
    private void atender(HttpExchange x) throws IOException {
        try {
            String path=x.getRequestURI().getPath();
            if (!path.startsWith("/api/")) {
                if (!x.getRequestMethod().equals("GET")) throw new Tienda.ErrorCliente(405,"Método no permitido.");
                Path file=web.resolve(path.equals("/") ? "index.html" : path.substring(1)).normalize();
                if (!file.startsWith(web) || !Files.isRegularFile(file) || !file.toRealPath().startsWith(web))
                    throw new Tienda.ErrorCliente(404,"Archivo no encontrado.");
                String tipo=switch(file.getFileName().toString().replaceFirst(".*\\.","")) {
                    case "html" -> "text/html; charset=utf-8"; case "js" -> "text/javascript; charset=utf-8";
                    case "css" -> "text/css; charset=utf-8"; case "webp" -> "image/webp";
                    case "ico" -> "image/x-icon"; default -> "application/octet-stream";
                };
                enviar(x,200,tipo,Files.readAllBytes(file));
                return;
            }
            String token="";
            for(String cookie:x.getRequestHeaders().getOrDefault("Cookie",List.of()))
                for(String part:cookie.split(";")) if(part.strip().startsWith("sid=")) token=part.strip().substring(4);
            if (x.getRequestMethod().equals("GET") && path.equals("/api/state")) {
                json(x,200,tienda.estado(token)); return;
            }
            if (!x.getRequestMethod().equals("POST")) throw new Tienda.ErrorCliente(405,"Método no permitido.");
            String tipo=x.getRequestHeaders().getFirst("Content-Type");
            if (tipo==null || !tipo.split(";",2)[0].strip().equalsIgnoreCase("application/json"))
                throw new Tienda.ErrorCliente(415,"Se requiere un objeto JSON.");
            byte[] bytes=x.getRequestBody().readNBytes(8193);
            if (bytes.length>8192) throw new Tienda.ErrorCliente(400,"Tamaño de solicitud inválido.");
            var body=JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8));
            if (!body.isJsonObject()) throw new Tienda.ErrorCliente(400,"Se requiere un objeto JSON.");
            var respuesta=tienda.ejecutar(path.substring(5),body.getAsJsonObject(),token);
            if (respuesta.cookie()!=null) x.getResponseHeaders().set("Set-Cookie",respuesta.cookie());
            json(x,200,respuesta.datos());
        } catch(Tienda.ErrorCliente e) { json(x,e.status,Map.of("error",e.getMessage())); }
        catch(JsonParseException e) { json(x,400,Map.of("error","Solicitud inválida.")); }
        catch(Exception e) { e.printStackTrace(); json(x,500,Map.of("error","Error interno de la tienda.")); }
        finally { x.close(); }
    }
}
