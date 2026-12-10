package pe.idat.calidad.utilities;

import java.util.stream.Stream;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

public final class BrowserFactory {
    public static Stream<String> browsers() {
        String selection = System.getProperty("browser", "both");
        switch (selection) {
            case "both": return Stream.of("chrome", "edge");
            case "chrome": case "edge": return Stream.of(selection);
            default: throw new IllegalArgumentException("browser debe ser chrome, edge o both");
        }
    }

    public static WebDriver open(String browser) {
        boolean headless = Boolean.getBoolean("headless");
        if (browser.equals("chrome")) {
            ChromeOptions options = new ChromeOptions();
            if (headless) options.addArguments("--headless=new");
            return new ChromeDriver(options);
        }
        EdgeOptions options = new EdgeOptions();
        if (headless) options.addArguments("--headless=new");
        return new EdgeDriver(options);
    }
}
