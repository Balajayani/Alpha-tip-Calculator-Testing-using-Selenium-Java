package hooks;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import org.openqa.selenium.WebDriver;
import utils.DriverFactory;

public class Hooks {

    @Before(order = 0)
    public void beforeScenario() {
        // Read -Dbrowser, -Dheadless, -DbrowserVersion from VM args
        DriverFactory.initDriver();
        WebDriver driver = DriverFactory.getDriver();

        // Maximize (optional)
        try {
            driver.manage().window().maximize();
        } catch (Exception ignored) { }
    }

    @After(order = 999)
    public void afterScenario() {
        DriverFactory.quitDriver();
    }
}