package steps;

import io.cucumber.java.en.Given;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import utils.DriverFactory;

import java.time.Duration;

public class CommonSteps {

    private static final Logger log = LoggerFactory.getLogger(CommonSteps.class);

    private WebDriver driver;
    private WebDriverWait wait;

    private final String baseUrl = System.getProperty("baseUrl", "https://tipcal-navy.vercel.app/");
    private final By BODY = By.tagName("body");

    @Given("I open the ALPHA Tip Calculator page")
    public void i_open_the_alpha_tip_calculator_page() {
        driver = DriverFactory.getDriver();
        wait  = new WebDriverWait(driver, Duration.ofSeconds(12));

        safeNavigateTo(baseUrl, 1);
        sweepAlert(Duration.ofSeconds(2));

        // Ensure <body> exists before proceeding
        wait.until(ExpectedConditions.presenceOfElementLocated(BODY));
        log.info("Opened {}", baseUrl);
    }

    // ---------- local helpers (kept private to avoid collisions) ----------

    private void safeNavigateTo(String url, int retries) {
        int attempts = 0;
        while (true) {
            try {
                driver.get(url);
                return;
            } catch (UnhandledAlertException uae) {
                attempts++;
                try {
                    Alert a = driver.switchTo().alert();
                    log.warn("Unexpected alert during navigation: {}", a.getText());
                    a.accept();
                } catch (NoAlertPresentException ignored) { }
                if (attempts > retries) {
                    throw uae;
                }
                sleep(300);
            }
        }
    }

    private void sweepAlert(Duration timeout) {
        long end = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < end) {
            try {
                Alert a = DriverFactory.getDriver().switchTo().alert();
                log.warn("Dismissing alert: {}", a.getText());
                a.accept();
                sleep(120);
            } catch (NoAlertPresentException ignored) {
                break;
            }
        }
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
}