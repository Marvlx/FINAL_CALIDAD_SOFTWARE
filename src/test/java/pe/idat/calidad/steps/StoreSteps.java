package pe.idat.calidad.steps;

import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import org.openqa.selenium.WebDriver;
import pe.idat.calidad.pages.login.AccessPage;
import pe.idat.calidad.pages.compra.ShoppingPage;
import pe.idat.calidad.utilities.BrowserFactory;

public final class StoreSteps {
    private static final String PASSWORD = "HiloUrbano42!";
    private WebDriver driver;
    private AccessPage access;
    private final String email = "qa-" + UUID.randomUUID() + "@example.test";


    public void start(String browser) {
        driver = BrowserFactory.open(browser);
        access = new AccessPage(driver);
        access.start();
    }

    public void createAccount() {
        access.register(email, PASSWORD);
        assertEquals("Cuenta creada. Ya puedes iniciar sesión.", access.notice());
    }

    public void closeBrowser() {
        if (driver != null) driver.quit();
    }

    public void login() { access.submit(email, PASSWORD); }
    public void wrongPassword() { access.submit(email, "ClaveErronea42!"); }
    public void unknownEmail() { access.openLogin(); login(); }
    public void registerAgain() { access.register(email, PASSWORD); }

    public void purchase() {
        assertTrue(access.account().contains(email));
        ShoppingPage shop = new ShoppingPage(driver);
        shop.add("polo", 1);
        shop.add("polo", 2);
        shop.add("jogger", 3);
        shop.openCart();
        assertEquals("2", shop.quantity("polo"));
        assertEquals("1", shop.quantity("jogger"));
        assertEquals("S/ 149.70", shop.total());
        shop.checkout("Avenida de Pruebas 125, Lima");
        assertTrue(shop.orderNumber().matches("HU-[0-9A-F]{16}"));
        assertEquals("S/ 149.70", shop.orderTotal());
        assertEquals("0", shop.cartCount());
    }

    public void assertDenied(String expectedMessage) {
        String actual = access.error();
        System.out.println("Mensaje mostrado por la tienda: " + actual);
        assertEquals(expectedMessage, actual);
        assertTrue(access.staysUnauthenticated(), "El sitio debe mantener el formulario y bloquear la sesión");
    }
}

