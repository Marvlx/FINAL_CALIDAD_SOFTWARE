package pe.idat.calidad.pages.compra;

import pe.idat.calidad.pages.Page;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

public final class ShoppingPage extends Page {
    public ShoppingPage(WebDriver driver) { super(driver); }

    public void add(String product, int expectedCount) {
        click("add-" + product);
        wait.until(ExpectedConditions.textToBe(By.id("cart-count"), Integer.toString(expectedCount)));
    }

    public void openCart() { click("open-cart"); }
    public String quantity(String product) { return text("qty-" + product); }
    public String total() { return text("cart-total"); }

    public void checkout(String address) {
        click("open-checkout");
        fill("address", address);
        click("place-order");
    }

    public String orderNumber() { return text("order-code"); }
    public String orderTotal() { return text("order-total"); }
    public String cartCount() { return text("cart-count"); }
}
