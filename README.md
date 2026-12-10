# Urbano · Proyecto final de Calidad de Software

Proyecto académico de Tienda de ropa y suite funcional Java/Selenium para Google Chrome y Microsoft Edge. Las compras son simuladas. Los precios están expresados en soles.

## Ejecutar desde IntelliJ IDEA en Windows

1. En **File > Open**, abre la carpeta que contiene `pom.xml` y `.run/`. Si IntelliJ pregunta cómo importar el proyecto, elige **Maven**. Espera a que termine la sincronización.
2. En **File > Project Structure > Project**, selecciona un JDK 17 o 21. Puedes utilizar el Maven incluido con IntelliJ.
3. En el selector de configuraciones de ejecución, elige **Iniciar tienda** y pulsa **Run**. Espera a que la consola muestre `Urbano: http://127.0.0.1:18876`. Mantén esa ejecución abierta.
4. Elige **Pruebas Cucumber** y pulsa **Run**. La suite ejecuta cuatro escenarios en Chrome y otros cuatro en Edge. En cada navegador debes ver `4 Scenarios (4 passed)`. Los informes se guardan en `target/cucumber-chrome.html` y `target/cucumber-edge.html`.
5. Al terminar, selecciona la consola **Iniciar tienda** y pulsa **Stop**.

## Arquitectura y comandos

Servidor.java atiende HTTP y Tienda.java gestiona cuentas, sesiones, carrito y pedidos. Ambas clases están en src/main/java/pe/idat/urbano. Gson y SQLite JDBC se resuelven con Maven. La base habitual es tienda/datos/tienda.sqlite3 y las tablas se crean desde src/main/resources/esquema.sql.

En la raíz, inicia la tienda con mvn compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java. En otra terminal ejecuta mvn test. Para un solo navegador añade "-Dbrowser=edge" o "-Dbrowser=chrome". Para ejecutar sin ventanas añade "-Dheadless=true". Para usar otro puerto y otra base añade "-Dpuerto=18877" y "-Dbd=target/ensayo.sqlite3" al arranque y "-DbaseUrl=http://127.0.0.1:18877" a las pruebas.

RunnerTest ejecuta los escenarios de src/test/resources/features. TiendaTest contiene tres pruebas JUnit sobre bases temporales. Para probar solo estas reglas ejecuta mvn "-Dtest=TiendaTest" test. Surefire informa cinco pruebas con ambos navegadores y Cucumber detalla ocho ejecuciones. Consulta target/surefire-reports/ y los HTML de Cucumber en target/.

Documentación vigente: docs/Urbano_desde_cero_Java.docx y docs/Manual_de_instalacion_y_ejecucion.pdf. La colección de Postman está en evidencias/. Los manuales anteriores de la carpeta de trabajo corresponden a versiones históricas.
