package steps;

import io.cucumber.java.en.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import utils.DriverFactory;

import java.time.Duration;
import java.util.List;

public class ResetSteps {

    private static final Logger log = LoggerFactory.getLogger(ResetSteps.class);
    
    private void waitForCelebrateOverlayToDisappear() {
        try {
            // If overlay exists, wait until it is hidden
            wait(Duration.ofSeconds(6)).until(driver -> {
                WebElement overlay = driver.findElement(CELEBRATE_OVERLAY);
                String cls = overlay.getAttribute("class");
                String aria = overlay.getAttribute("aria-hidden");

                return (cls != null && cls.contains("hidden"))
                        || "true".equalsIgnoreCase(aria);
            });
            log.info("Celebrate overlay is hidden. Proceeding with Reset click.");
        } catch (NoSuchElementException e) {
            // Overlay not present at all — safe to continue
            log.info("No celebrate overlay present. Proceeding with Reset click.");
        }
    }

    // ========= Locators: Inputs =========
    private final By BILL = By.id("billAmount");         // <input type="number" id="billAmount">
    private final By CURRENCY = By.id("currency");       // <select id="currency">
    private final By PEOPLE = By.id("people");           // <input type="number" id="people">
    private final By SLIDER = By.id("serviceRating");    // <input type="range" id="serviceRating">

    // Stars (optional)
    private final By STARS_GROUP = By.id("stars");
    private final By STARS_SELECTED = By.cssSelector("#stars .star[aria-checked='true']");

    // ========= Locators: Actions =========
    private final By SUBMIT = By.id("calcBtn");          // Submit button
    private final By CELEBRATE_OVERLAY = By.id("celebrateOverlay");
    private final By RESET = By.id("resetBtn");          // Reset button

    // ========= Locators: Outputs / UX =========
    private final By RESULTS_BOX = By.id("resultsBox");  // results container, hidden by default via class/aria
    private final By BILL_ERR = By.id("billAmountError");
    private final By CURR_ERR = By.id("currencyError");
    private final By PEOPLE_ERR = By.id("peopleError");
    private final By RATING_ERR = By.id("ratingError");
    private final By FORM_ALERT = By.id("errorMessage"); // form-level alert (optional; use if needed)

    // ========= Locators: Confirm dialog triggered by Submit =========
    private final By CONFIRM_BOX = By.id("confirmBox");  // wrapper with class 'simple-confirm' (+ 'hidden' when closed)
    private final By CONFIRM_OK  = By.id("confirmOk");   // OK button inside confirm

    // ========= Defaults (adjust if your app differs) =========
    private static final String SLIDER_DEFAULT = "1";
    // If your app resets People to 1 instead of empty, change this to "1"
    private static final String PEOPLE_DEFAULT_AFTER_RESET = "";

    // -------------------------------------------------------
    // TC041 — Enter non-default values, click Reset, assert defaults
    // -------------------------------------------------------
    @When("I enter non-default values in the form")
    public void i_enter_non_default_values_in_the_form() {
        type(BILL, "1234.56");
        selectCurrencyValue("INR");
        type(PEOPLE, "3");
        setSliderValue("7");

        // Optional: mark a star selected to verify reset clears stars too
        clickStarByValue("7");

        log.info("Entered non-default values.");
    }

    @When("I click Reset")
    public void i_click_reset() {
    	waitForCelebrateOverlayToDisappear();
        click(RESET);
        // Let app's JS reset handlers finish
        sleep(200);
    }

    @Then("all input fields should be at their defaults")
    public void all_input_fields_should_be_at_their_defaults() {
        // Bill -> empty
        Assert.assertEquals(valueOf(BILL), "", "Bill should reset to empty");

        // Currency -> empty (placeholder option selected)
        Assert.assertEquals(valueOf(CURRENCY), "", "Currency should reset to empty (placeholder option)");

        // People -> default (empty or "1" depending on app)
        Assert.assertEquals(valueOf(PEOPLE), PEOPLE_DEFAULT_AFTER_RESET, "People should reset to default");

        // Slider -> "1"
        Assert.assertEquals(valueOf(SLIDER), SLIDER_DEFAULT, "Slider should reset to value " + SLIDER_DEFAULT);

        // Stars -> no selection remains
        List<WebElement> selected = driver().findElements(STARS_SELECTED);
        Assert.assertTrue(selected.isEmpty(), "No star should remain selected after reset");

        log.info("Verified all inputs at defaults.");
    }

    // -------------------------------------------------------
    // TC042 — Generate valid output, Reset, then assert: results hidden + inline errors cleared
    // -------------------------------------------------------
    @Given("I generate a valid output")
    public void i_generate_a_valid_output() {
        type(BILL, "1000");
        selectCurrencyValue("INR");
        type(PEOPLE, "2");
        setSliderValue("5");

        click(SUBMIT);

        // Handle confirm dialog if shown
        handleConfirmIfShown();

        // Wait until results box becomes visible (i.e., not hidden)
        wait(Duration.ofSeconds(8)).until(d -> {
            WebElement box = d.findElement(RESULTS_BOX);
            boolean visible = !hasHiddenClass(box) && !"true".equals(attr(box, "aria-hidden"));
            return visible;
        });

        log.info("Generated valid output.");
    }

    @Then("the result panel should be hidden")
    public void the_result_panel_should_be_hidden() {
        WebElement box = wait(Duration.ofSeconds(5)).until(ExpectedConditions.presenceOfElementLocated(RESULTS_BOX));
        boolean hidden = hasHiddenClass(box) || "true".equals(attr(box, "aria-hidden"));
        Assert.assertTrue(hidden, "Result panel should be hidden after Reset");
        log.info("Result panel is hidden.");
    }

    @Then("all inline errors should be cleared")
    public void all_inline_errors_should_be_cleared() {
        Assert.assertEquals(textOf(BILL_ERR), "", "Bill error should be cleared");
        Assert.assertEquals(textOf(CURR_ERR), "", "Currency error should be cleared");
        Assert.assertEquals(textOf(PEOPLE_ERR), "", "People error should be cleared");
        Assert.assertEquals(textOf(RATING_ERR), "", "Rating error should be cleared");
        // If your form-level alert is used, enable this assertion too:
        // Assert.assertEquals(textOf(FORM_ALERT), "", "Form-level alert should be cleared");
        log.info("All inline errors are cleared.");
    }

    // -------------------------------------------------------
    // TC043 — Reset button enablement (expected to FAIL today; known bug)
    // -------------------------------------------------------
    @Then("the Reset button should be disabled on initial load")
    public void the_reset_button_should_be_disabled_on_initial_load() {
        WebElement btn = wait(Duration.ofSeconds(5)).until(ExpectedConditions.presenceOfElementLocated(RESET));
        Assert.assertTrue(isDisabled(btn),
                "Reset should be disabled on initial load (known bug — expected to fail today)");
        log.info("Reset button is disabled (initial).");
    }

    @When("I change any input")
    public void i_change_any_input() {
        type(BILL, "50"); // simplest change to trigger dirty-state
        sleep(150);       // allow debounce/dirty-state propagation
        log.info("Changed an input (bill=50).");
    }

    @Then("the Reset button should be enabled")
    public void the_reset_button_should_be_enabled() {
        WebElement btn = driver().findElement(RESET);
        Assert.assertFalse(isDisabled(btn), "Reset should be enabled after a change");
        log.info("Reset button is enabled.");
    }

    // -------------------------------------------------------
    // Internals / Utilities (DOM/attribute-based; no visual checks)
    // -------------------------------------------------------
    private WebDriver driver() {
        return DriverFactory.getDriver();
    }

    private WebDriverWait wait(Duration timeout) {
        return new WebDriverWait(driver(), timeout);
    }

    private void click(By by) {
        wait(Duration.ofSeconds(8)).until(ExpectedConditions.elementToBeClickable(by)).click();
    }

    private void type(By by, String text) {
        WebElement el = wait(Duration.ofSeconds(8)).until(ExpectedConditions.visibilityOfElementLocated(by));
        el.clear();
        el.sendKeys(text);
    }

    /** Sets <select> value and dispatches 'change' to mimic user selection. */
    private void selectCurrencyValue(String value) {
        WebElement sel = wait(Duration.ofSeconds(8)).until(ExpectedConditions.presenceOfElementLocated(CURRENCY));
        ((JavascriptExecutor) driver()).executeScript(
                "var s=arguments[0],v=arguments[1]; s.value=v; s.dispatchEvent(new Event('change',{bubbles:true}));",
                sel, value);
        sleep(100);
    }

    /** Sets slider value and dispatches input/change events. */
    private void setSliderValue(String value) {
        WebElement slider = wait(Duration.ofSeconds(8)).until(ExpectedConditions.presenceOfElementLocated(SLIDER));
        ((JavascriptExecutor) driver()).executeScript(
                "var el=arguments[0],v=arguments[1]; el.value=v; " +
                "el.dispatchEvent(new Event('input',{bubbles:true})); " +
                "el.dispatchEvent(new Event('change',{bubbles:true}));",
                slider, value);
        sleep(100);
    }

    /** Clicks a star by data-value (if stars are used). */
    private void clickStarByValue(String value) {
        try {
            By star = By.cssSelector("#stars .star[data-value='" + value + "']");
            WebElement el = wait(Duration.ofSeconds(4)).until(ExpectedConditions.elementToBeClickable(star));
            el.click();
            sleep(80);
        } catch (TimeoutException ignored) {
            // Stars not essential for reset: skip if not interactable
        }
    }

    private String valueOf(By by) {
        return driver().findElement(by).getAttribute("value");
    }

    private String textOf(By by) {
        try {
            return driver().findElement(by).getText().trim();
        } catch (NoSuchElementException e) {
            return "";
        }
    }

    private String attr(WebElement el, String name) {
        return el.getAttribute(name);
    }

    private boolean hasHiddenClass(WebElement el) {
        String cls = el.getAttribute("class");
        return cls != null && cls.contains("hidden");
    }

    /** Treats a button as disabled if any common mechanism indicates it. */
    private boolean isDisabled(WebElement btn) {
        if (btn.getAttribute("disabled") != null) return true;
        String aria = btn.getAttribute("aria-disabled");
        if ("true".equalsIgnoreCase(aria)) return true;
        String cls = btn.getAttribute("class");
        return cls != null && cls.contains("disabled");
    }

    /** Handles the confirm dialog that appears on Submit (if visible). */
    private void handleConfirmIfShown() {
        try {
            WebElement dialog = driver().findElement(CONFIRM_BOX);
            boolean isHidden = hasHiddenClass(dialog) || "true".equals(attr(dialog, "aria-hidden"));
            if (!isHidden) {
                wait(Duration.ofSeconds(4)).until(ExpectedConditions.elementToBeClickable(CONFIRM_OK)).click();
                sleep(150);
                log.info("Confirm dialog accepted.");
            }
        } catch (NoSuchElementException ignored) {
            // Confirm not present in this build; proceed
        }
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
}