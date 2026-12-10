package pe.idat.calidad.pages.login;

import pe.idat.calidad.pages.Page;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public final class AccessPage extends Page {
    public AccessPage(WebDriver driver) { super(driver); }

    public void start() {
        driver.get(System.getProperty("baseUrl", "http://127.0.0.1:18876"));
    }

    public void register(String email, String password) {
        click("open-register");
        submit(email, password);
    }

    public void openLogin() { click("open-login"); }

    public void submit(String email, String password) {
        fill("email", email);
        fill("password", password);
        click("submit-auth");
    }

    public String notice() { return text("notice"); }
    public String error() { return text("error"); }
    public String account() { return text("account"); }
    public boolean staysUnauthenticated() {
        return driver.findElement(By.id("submit-auth")).isDisplayed()
            && driver.findElements(By.id("account")).stream().noneMatch(e -> e.isDisplayed());
    }
}

