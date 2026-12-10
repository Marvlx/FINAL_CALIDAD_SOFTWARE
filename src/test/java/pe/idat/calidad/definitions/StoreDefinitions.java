package pe.idat.calidad.definitions;

import io.cucumber.java.After;
import io.cucumber.java.es.*;
import pe.idat.calidad.steps.StoreSteps;

public final class StoreDefinitions {
    private final StoreSteps steps = new StoreSteps();

    @Dado("que abro Urbano en {string}")
    public void open(String browser) { steps.start(browser); }

    @Dado("que tengo una cuenta nueva")
    public void register() { steps.createAccount(); }

    @Cuando("ingreso con mis credenciales")
    public void login() { steps.login(); }

    @Cuando("ingreso con una contraseña incorrecta")
    public void wrongPassword() { steps.wrongPassword(); }

    @Cuando("ingreso con un correo desconocido")
    public void unknownEmail() { steps.unknownEmail(); }

    @Cuando("registro el mismo correo otra vez")
    public void duplicate() { steps.registerAgain(); }

    @Entonces("puedo comprar dos polos y un jogger por S\\/ 149.70")
    public void purchase() { steps.purchase(); }

    @Entonces("se rechaza el acceso con {string}")
    public void denied(String message) { steps.assertDenied(message); }

    @After
    public void close() { steps.closeBrowser(); }
}
