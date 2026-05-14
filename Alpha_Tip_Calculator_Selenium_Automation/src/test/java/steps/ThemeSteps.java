package steps;

import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.interactions.MoveTargetOutOfBoundsException;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import utils.DriverFactory;

import java.time.Duration;

public class ThemeSteps {

    private static final Logger log = LoggerFactory.getLogger(ThemeSteps.class);

    private final By BODY = By.tagName("body");
    private final By THEME_SWITCH_INPUT = By.id("themeSwitch");
    private final By THEME_SWITCH_LABEL = By.cssSelector("label[for='themeSwitch']");

    // ----------------- Assertions: ONLY body.class -----------------

    @And("the body class should be empty \\(light mode)")
    public void the_body_class_should_be_empty_light_mode() {
        String cls = getBodyClass();
        Assert.assertTrue(cls == null || cls.isBlank(),
                "Expected body.class to be empty for light mode but was: '" + cls + "'");
        log.info("Verified light mode: body.class is empty ('{}')", cls);
    }

    @Then("the body class should be {string}")
    public void the_body_class_should_be(String expected) {
        boolean ok = waitUntilBodyClassEquals(expected, Duration.ofSeconds(3));
        String actual = getBodyClass();
        Assert.assertTrue(ok, "Expected body.class='" + expected + "' but was '" + actual + "'");
        log.info("Verified body.class == '{}'", expected);
    }

    // ----------------- Actions -----------------

    @When("I toggle the theme")
    public void i_toggle_the_theme() {
        // Read current class to know expected target
        String before = getBodyClass();
        String expectedAfter = (before == null || before.isBlank()) ? "dark" : "";

        // Prefer clicking the label (styled, visible)
        boolean clicked = clickLabelOrFallback();
        if (!clicked) {
            throw new RuntimeException("Unable to toggle theme via label or JS");
        }

        boolean ok = waitUntilBodyClassEquals(expectedAfter, Duration.ofSeconds(4));
        String after = getBodyClass();
        Assert.assertTrue(ok, "Theme did not change. Expected body.class='" + expectedAfter + "', but was '" + after + "'");
        log.info("Theme toggled. body.class changed from '{}' to '{}'", before, after);
    }

    @When("I reload the page")
    public void i_reload_the_page() {
        driver().navigate().refresh();
        sweepAlert(Duration.ofSeconds(2));
        wait(Duration.ofSeconds(12)).until(ExpectedConditions.presenceOfElementLocated(BODY));
        log.info("Page reloaded.");
    }

    // ----------------- Internals -----------------

    /** Try to click the label; if not clickable, do a JS-click on the input. */
    private boolean clickLabelOrFallback() {
        sweepAlert(Duration.ofSeconds(1));
        try {
            WebElement label = wait(Duration.ofSeconds(4))
                    .until(ExpectedConditions.elementToBeClickable(THEME_SWITCH_LABEL));
            new Actions(driver()).moveToElement(label).pause(Duration.ofMillis(60)).click().perform();
            log.info("Clicked theme label: {}", THEME_SWITCH_LABEL);
            sleep(120);
            return true;
        } catch (TimeoutException | ElementClickInterceptedException | MoveTargetOutOfBoundsException e) {
            log.warn("Label click failed ({}). Trying JS click on input…", e.getClass().getSimpleName());
        }

        try {
            // JS click on the hidden/covered input
            ((JavascriptExecutor) driver()).executeScript(
                    "var el = document.getElementById('themeSwitch'); if (el) el.click();");
            log.info("JS-clicked #themeSwitch");
            sleep(120);
            return true;
        } catch (JavascriptException je) {
            log.error("JS click failed: {}", je.getMessage());
            return false;
        }
    }

    // ----------------- Small utilities -----------------

    private WebDriver driver() {
        return DriverFactory.getDriver();
    }

    private WebDriverWait wait(Duration timeout) {
        return new WebDriverWait(driver(), timeout);
    }

    private String getBodyClass() {
        try {
            WebElement body = driver().findElement(BODY);
            String cls = body.getAttribute("class");
            return cls == null ? "" : cls.trim();
        } catch (NoSuchElementException e) {
            return "";
        }
    }

    private boolean waitUntilBodyClassEquals(String expected, Duration timeout) {
        long end = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < end) {
            String current = getBodyClass();
            if (expected.equals(current)) return true;
            sleep(100);
        }
        return expected.equals(getBodyClass());
    }

    private void sweepAlert(Duration timeout) {
        long end = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < end) {
            try {
                Alert a = driver().switchTo().alert();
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