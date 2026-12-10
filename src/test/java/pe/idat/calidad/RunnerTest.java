package pe.idat.calidad;

import io.cucumber.core.cli.Main;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import pe.idat.calidad.utilities.BrowserFactory;

class RunnerTest {
    static Stream<String> browsers() { return BrowserFactory.browsers(); }

    @ParameterizedTest(name = "Escenarios Urbano en {0}")
    @MethodSource("browsers")
    void runFeatures(String browser) {
        String[] args = {"--glue", "pe.idat.calidad.definitions", "--tags", "@" + browser,
            "--plugin", "pretty", "--plugin", "html:target/cucumber-" + browser + ".html",
            "classpath:features"};
        assertEquals(0, Main.run(args, getClass().getClassLoader()));
    }
}
