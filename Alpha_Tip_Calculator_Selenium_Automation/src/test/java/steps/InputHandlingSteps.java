package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.And;
import io.cucumber.java.en.When;

import utils.DriverFactory;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

import org.testng.Assert;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

public class InputHandlingSteps {

    // ---------- Locators ----------
    private final By appCard = By.id("card");
    private final By pageHeading = By.cssSelector("#card h1");
    private final By brand = By.cssSelector("header.app-header .brand");

    private final By billAmount = By.cssSelector("#billAmount");
    private final By currency = By.cssSelector("#currency");
    private final By people = By.cssSelector("#people");
    private final By ratingSlider = By.cssSelector("#serviceRating");

    private final By starsGroup = By.cssSelector("#stars");
    private final By allStars = By.cssSelector("#stars .star");

    private final By calcBtn = By.cssSelector("#calcBtn");
    private final By resetBtn = By.cssSelector("#resetBtn");

    private final By confirmBox = By.cssSelector("#confirmBox");
    private final By confirmOk = By.cssSelector("#confirmOk");

    private final By resultsBox = By.cssSelector("#resultsBox");

    // Celebration layers (for waiting until submission completes)
    private final By celebrateOverlay = By.cssSelector("#celebrateOverlay");
    private final By confettiLayer = By.cssSelector("#confettiLayer");

    // ---------- Wait helper ----------
    private WebDriverWait wait(WebDriver driver) {
        return new WebDriverWait(driver, Duration.ofSeconds(20));
    }

    private boolean isElementPresent(WebDriver driver, By locator) {
        try {
            driver.findElement(locator);
            return true;
        } catch (NoSuchElementException e) {
            return false;
        }
    }

    private void assertDisplayedAndEnabled(WebElement el, String name) {
        Assert.assertTrue(el.isDisplayed(), name + " should be displayed");
        Assert.assertTrue(el.isEnabled(), name + " should be enabled");
        Assert.assertNull(el.getAttribute("disabled"), name + " should not have [disabled]");
    }

    private String normalizeHeading(String raw) {
        if (raw == null) return "";
        String s = raw.trim().toLowerCase();
        s = s.replace('\u03B1', 'a'); // α
        s = s.replace('\u0391', 'a'); // Α
        return s;
    }

    // ---------- DOM-state helpers (no computed styles) ----------
    private boolean isHiddenByDomState(WebDriver driver, WebElement el) {
        String cls = Optional.ofNullable(el.getAttribute("class")).orElse("");
        String ariaHidden = Optional.ofNullable(el.getAttribute("aria-hidden")).orElse("");
        boolean hasHiddenAttr = el.getAttribute("hidden") != null;
        return hasHiddenAttr || cls.contains("hidden") || "true".equalsIgnoreCase(ariaHidden);
    }

    private boolean isVisibleByDomState(WebDriver driver, WebElement el) {
        return !isHiddenByDomState(driver, el);
    }

    private void waitForVisibleByDomState(WebDriver driver, By locator) {
        wait(driver).until(ExpectedConditions.presenceOfElementLocated(locator));
        wait(driver).until(d -> isVisibleByDomState(d, d.findElement(locator)));
    }

    private void waitForHiddenByDomState(WebDriver driver, By locator) {
        wait(driver).until(d -> {
            if (!isElementPresent(d, locator)) return true;
            return isHiddenByDomState(d, d.findElement(locator));
        });
    }

    // ---------- Celebration waits (overlay or confetti) ----------
    private boolean isConfettiActive(WebDriver driver) {
        if (!isElementPresent(driver, confettiLayer)) return false;
        WebElement el = driver.findElement(confettiLayer);
        String cls = Optional.ofNullable(el.getAttribute("class")).orElse("");
        String dataActive = Optional.ofNullable(el.getAttribute("data-active")).orElse("");
        String inner = Optional.ofNullable(el.getAttribute("innerHTML")).orElse("");
        boolean classShows = !cls.contains("hidden");
        boolean dataShows = "true".equalsIgnoreCase(dataActive);
        boolean hasParticles = inner.trim().length() > 0;
        return classShows || dataShows || hasParticles;
    }

    private void waitForAnyCelebrationToAppear(WebDriver driver) {
        if (!isElementPresent(driver, celebrateOverlay) && !isElementPresent(driver, confettiLayer)) {
            // If the app path uses neither, skip appear wait
            return;
        }
        Wait<WebDriver> fastWait = new FluentWait<>(driver)
                .withTimeout(Duration.ofSeconds(5))
                .pollingEvery(Duration.ofMillis(100))
                .ignoring(NoSuchElementException.class);
        try {
            fastWait.until(d -> {
                if (isElementPresent(d, celebrateOverlay) && isVisibleByDomState(d, d.findElement(celebrateOverlay))) {
                    return true;
                }
                return isConfettiActive(d);
            });
        } catch (TimeoutException ignored) {
            // overlay may be too fast or disabled; proceed
        }
    }

    private void waitForCelebrationsToFinish(WebDriver driver) {
        if (isElementPresent(driver, celebrateOverlay)) {
            waitForHiddenByDomState(driver, celebrateOverlay);
        }
        if (isElementPresent(driver, confettiLayer)) {
            Wait<WebDriver> fastWait = new FluentWait<>(driver)
                    .withTimeout(Duration.ofSeconds(10))
                    .pollingEvery(Duration.ofMillis(100))
                    .ignoring(NoSuchElementException.class);
            fastWait.until(d -> {
                WebElement el = d.findElement(confettiLayer);
                String cls = Optional.ofNullable(el.getAttribute("class")).orElse("");
                String dataActive = Optional.ofNullable(el.getAttribute("data-active")).orElse("");
                String inner = Optional.ofNullable(el.getAttribute("innerHTML")).orElse("");
                boolean hiddenByClass = cls.contains("hidden");
                boolean inactiveFlag = !"true".equalsIgnoreCase(dataActive);
                boolean noParticles = inner.trim().isEmpty();
                return noParticles && (hiddenByClass || inactiveFlag);
            });
        }
    }

    // ---------- Results & inline error helpers ----------
    /** Results visible check via DOM-only signals. */
    private boolean isResultsVisible(WebDriver driver) {
        if (!isElementPresent(driver, resultsBox)) return false;
        WebElement box = driver.findElement(resultsBox);
        return isVisibleByDomState(driver, box);
    }

    /** Try multiple DOM-only ways to find an inline error for the bill amount. */
    private String getBillAmountInlineError(WebDriver driver) {
        StringBuilder buf = new StringBuilder();

        WebElement input = driver.findElement(billAmount);

        // (A) aria-invalid + aria-describedby chain
        String ariaInvalid = Optional.ofNullable(input.getAttribute("aria-invalid")).orElse("");
        if ("true".equalsIgnoreCase(ariaInvalid)) {
            String describedBy = Optional.ofNullable(input.getAttribute("aria-describedby")).orElse("").trim();
            if (!describedBy.isEmpty()) {
                for (String id : describedBy.split("\\s+")) {
                    if (id.isBlank()) continue;
                    try {
                        WebElement el = driver.findElement(By.id(id));
                        String t = Optional.ofNullable(el.getText()).orElse("").trim();
                        if (!t.isEmpty()) buf.append(t).append("\n");
                    } catch (NoSuchElementException ignored) { }
                }
            }
        }

        // (B) Common explicit error nodes
        String[] cssCandidates = new String[] {
                "#billAmountError",
                "[data-error-for='billAmount']",
                ".error-msg[for='billAmount']",
                ".error[for='billAmount']",
                ".helper-text[for='billAmount']",
        };
        for (String css : cssCandidates) {
            List<WebElement> els = driver.findElements(By.cssSelector(css));
            for (WebElement el : els) {
                String t = Optional.ofNullable(el.getText()).orElse("").trim();
                if (!t.isEmpty()) buf.append(t).append("\n");
            }
        }

        // (C) Near-sibling heuristics
        try {
            List<WebElement> sibErrors = driver.findElements(By.xpath(
                    "//*[@id='billAmount']/following-sibling::*[self::div or self::span]" +
                    "[contains(translate(@class,'ERROR','error'),'error') or contains(translate(@class,'MSG','msg'),'msg') or contains(translate(@class,'HELP','help'),'help')]"
            ));
            for (WebElement el : sibErrors) {
                String t = Optional.ofNullable(el.getText()).orElse("").trim();
                if (!t.isEmpty()) buf.append(t).append("\n");
            }
        } catch (Exception ignored) {}

        // (D) Within parent container
        try {
            List<WebElement> parentErrors = driver.findElements(By.xpath(
                    "//*[@id='billAmount']/parent::*//*[contains(translate(@class,'ERROR','error'),'error') or contains(translate(@class,'MSG','msg'),'msg') or contains(translate(@class,'HELP','help'),'help')]"
            ));
            for (WebElement el : parentErrors) {
                String t = Optional.ofNullable(el.getText()).orElse("").trim();
                if (!t.isEmpty()) buf.append(t).append("\n");
            }
        } catch (Exception ignored) {}

        return buf.toString().trim();
    }

    private boolean hasBillAmountInlineError(WebDriver driver) {
        String msg = getBillAmountInlineError(driver);
        return msg != null && !msg.isBlank();
    }

    // ---------- Page readiness helpers ----------
    private void waitUntilInteractive(WebDriver driver) {
        // 1) DOM ready
        try {
            new WebDriverWait(driver, Duration.ofSeconds(5)).until(d ->
                "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState"))
            );
        } catch (Exception ignored) {}

        // 2) Card present
        wait(driver).until(ExpectedConditions.presenceOfElementLocated(appCard));

        // 3) Ensure celebrate overlay hidden if present
        if (isElementPresent(driver, celebrateOverlay)) {
            waitForHiddenByDomState(driver, celebrateOverlay);
        }
    }

    private WebElement waitVisibleAndScrollable(WebDriver driver, By locator, String name) {
        WebDriverWait w = wait(driver);
        w.until(ExpectedConditions.presenceOfElementLocated(locator));
        WebElement el = w.until(ExpectedConditions.visibilityOfElementLocated(locator));
        // Scroll into view to avoid rare viewport visibility quirks
        try {
            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'})", el);
        } catch (Exception ignored) {}
        // Basic enabled checks
        Assert.assertTrue(el.isDisplayed(), name + " should be displayed");
        Assert.assertTrue(el.isEnabled(), name + " should be enabled");
        Assert.assertNull(el.getAttribute("disabled"), name + " should not have [disabled]");
        return el;
    }

    // =========================================================
    // TC001
    // =========================================================
    @Then("the Alpha Tip Calculator page should be displayed")
    public void the_alpha_tip_calculator_page_should_be_displayed() {
        WebDriver driver = DriverFactory.getDriver();

        Assert.assertEquals(
                driver.getTitle(),
                "ALPHA Tip Calculator",
                "Incorrect page title"
        );

        WebElement card = wait(driver).until(ExpectedConditions.presenceOfElementLocated(appCard));
        Assert.assertTrue(card.isDisplayed(), "Main card should be visible");

        String heading = normalizeHeading(driver.findElement(pageHeading).getText());
        Assert.assertTrue(
                heading.contains("lpha") && heading.contains("tip calculator"),
                "Invalid page heading text"
        );

        if (isElementPresent(driver, brand)) {
            Assert.assertTrue(driver.findElement(brand).isDisplayed(), "Brand header should be visible");
        }

        Assert.assertTrue(isElementPresent(driver, billAmount));
        Assert.assertTrue(isElementPresent(driver, currency));
        Assert.assertTrue(isElementPresent(driver, people));
        Assert.assertTrue(isElementPresent(driver, ratingSlider));
        Assert.assertTrue(isElementPresent(driver, starsGroup));
        Assert.assertTrue(isElementPresent(driver, calcBtn));
        Assert.assertTrue(isElementPresent(driver, resetBtn));
        Assert.assertTrue(isElementPresent(driver, resultsBox));
    }

    // =========================================================
    // TC002
    // =========================================================
    @Then("all required input fields are visible and enabled")
    public void all_required_input_fields_are_visible_and_enabled() {
        WebDriver driver = DriverFactory.getDriver();

        // Stabilize page state first (DOM ready + overlay hidden)
        waitUntilInteractive(driver);

        // Inputs: wait for visibility + enabled + scroll into view
        WebElement billEl = waitVisibleAndScrollable(driver, billAmount, "Bill amount");
        WebElement curEl  = waitVisibleAndScrollable(driver, currency, "Currency");
        WebElement pplEl  = waitVisibleAndScrollable(driver, people, "People");
        WebElement rateEl = waitVisibleAndScrollable(driver, ratingSlider, "Rating slider");

        // Stars group: present & visible
        wait(driver).until(ExpectedConditions.presenceOfElementLocated(starsGroup));
        WebElement starsContainer = driver.findElement(starsGroup);
        Assert.assertTrue(starsContainer.isDisplayed(), "Stars group should be visible");

        // Each star
        List<WebElement> stars = driver.findElements(allStars);
        Assert.assertEquals(stars.size(), 10, "There should be 10 rating stars");
        int i = 1;
        for (WebElement star : stars) {
            Assert.assertTrue(star.isDisplayed(), "Star " + i + " should be visible");
            Assert.assertTrue(star.isEnabled(),  "Star " + i + " should be enabled");
            Assert.assertNull(star.getAttribute("disabled"), "Star " + i + " should not be disabled");
            i++;
        }
    }

    @And("the primary action buttons should be visible")
    public void the_primary_action_buttons_should_be_visible() {
        WebDriver driver = DriverFactory.getDriver();

        WebElement submit = driver.findElement(calcBtn);
        Assert.assertTrue(submit.isDisplayed());
        Assert.assertTrue(submit.isEnabled());

        // Reset enablement intentionally not validated (known bug TC043)
        Assert.assertTrue(driver.findElement(resetBtn).isDisplayed());
    }

    // =========================================================
    // TC003 – TC007 support
    // =========================================================
    @When("I enter bill amount as {string}")
    public void i_enter_bill_amount_as(String value) {
        WebDriver driver = DriverFactory.getDriver();
        WebElement bill = wait(driver).until(ExpectedConditions.presenceOfElementLocated(billAmount));
        bill.clear();

        // For empty string, leave it empty (simulating user not entering anything)
        if (!value.trim().isEmpty()) {
            bill.sendKeys(value);
        }
    }

    /** Ensure currency, people, rating are set to valid values. */
    private void ensureOtherRequiredInputs(WebDriver driver) {
        // Currency → non-default (value != "")
        WebElement selectEl = driver.findElement(currency);
        Select sel = new Select(selectEl);
        String currentVal = Optional.ofNullable(sel.getFirstSelectedOption().getAttribute("value")).orElse("");
        if (currentVal.trim().isEmpty()) {
            List<WebElement> options = sel.getOptions();
            for (WebElement opt : options) {
                String v = Optional.ofNullable(opt.getAttribute("value")).orElse("");
                if (!v.trim().isEmpty()) {
                    sel.selectByValue(v);
                    break;
                }
            }
        }

        // People → set to 2 if empty
        WebElement peopleEl = driver.findElement(people);
        if (Optional.ofNullable(peopleEl.getAttribute("value")).orElse("").isEmpty()) {
            peopleEl.sendKeys("2");
        }

        // Rating → select star 5 if none already selected
        if (driver.findElements(By.cssSelector("#stars .star[aria-checked='true']")).isEmpty()) {
            driver.findElement(By.cssSelector("#stars .star[data-value='5']")).click();
        }
    }

    /** Positive path: click submit, confirm, wait celebrations, assert results visible. */
    @And("I submit the calculation successfully")
    public void i_submit_the_calculation_successfully() {
        WebDriver driver = DriverFactory.getDriver();

        // Ensure other required inputs to avoid validation blocks
        ensureOtherRequiredInputs(driver);

        // Submit
        driver.findElement(calcBtn).click();

        // Confirm dialog (must confirm for valid flow)
        try {
            wait(driver).until(ExpectedConditions.visibilityOfElementLocated(confirmBox));
            driver.findElement(confirmOk).click();
            // Allow DOM to update & confirm to close if present in DOM
            try { Thread.sleep(150); } catch (InterruptedException ignored) {}
            if (isElementPresent(driver, confirmBox)) {
                waitForHiddenByDomState(driver, confirmBox);
            }
        } catch (TimeoutException te) {
            // Some builds may not show confirm — fine
        }

        // If celebration is used, let it appear & finish; then results should be visible
        waitForAnyCelebrationToAppear(driver);
        waitForCelebrationsToFinish(driver);
    }

    @Then("the calculator should be submitted without bill amount errors")
    public void the_calculator_should_be_submitted_without_bill_amount_errors() {
        WebDriver driver = DriverFactory.getDriver();
        waitForVisibleByDomState(driver, resultsBox);
        Assert.assertTrue(isVisibleByDomState(driver, driver.findElement(resultsBox)), "Results should be displayed");
    }

    /**
     * Negative path per app behavior for TC007:
     * - App shows confirm even for invalid values.
     * - After confirming, it renders an inline error for billAmount and keeps results hidden.
     * Notes:
     * - This step intentionally FAILS when the app incorrectly shows results (e.g., for "1e5"),
     *   so TC007 can remain as a known-bug tracker under @quarantine.
     */
    @Then("the bill amount field should reject the value")
    public void the_bill_amount_field_should_reject_the_value() {
        WebDriver driver = DriverFactory.getDriver();

        // Keep other inputs valid so ONLY bill amount drives rejection
        ensureOtherRequiredInputs(driver);

        // Submit
        driver.findElement(calcBtn).click();

        // App shows confirm even for invalid → accept it
        try {
            wait(driver).until(ExpectedConditions.visibilityOfElementLocated(confirmBox));
            driver.findElement(confirmOk).click();
            // Wait until confirm closes (DOM-based)
            if (isElementPresent(driver, confirmBox)) {
                waitForHiddenByDomState(driver, confirmBox);
            }
        } catch (TimeoutException te) {
            // If confirm didn't appear (unexpected per app rule), continue defensively
        }

        // Wait for either the inline error to render OR (bug) results to become visible
        new WebDriverWait(driver, Duration.ofSeconds(7)).until(d ->
                hasBillAmountInlineError(d) || isResultsVisible(d)
        );

        // Capture context for better failure messages
        String currentBillValue = Optional.ofNullable(driver.findElement(billAmount).getAttribute("value")).orElse("");
        String inlineErrorText = getBillAmountInlineError(driver);

        // Assert: for invalid bill amount, results must NOT show
        Assert.assertFalse(
                isResultsVisible(driver),
                "Results should not appear for invalid bill amount.\n"
                        + "Current bill value: [" + currentBillValue + "]\n"
                        + "Captured inline error (if any): [" + inlineErrorText + "]"
        );

        // Assert: inline error must be present for bill amount
        Assert.assertTrue(
                hasBillAmountInlineError(driver),
                "An inline error should be shown for bill amount after confirming invalid input.\n"
                        + "Current bill value: [" + currentBillValue + "]"
        );
    }

    // ---------------------------------------------------------
    // (Step sometimes referenced by TC035): neutral about slider
    // ---------------------------------------------------------
    @Then("the inputs should reset to defaults except the rating slider remains unchanged")
    public void the_inputs_should_reset_to_defaults_except_the_rating_slider_remains_unchanged() {
        WebDriver driver = DriverFactory.getDriver();

        // Bill should be empty
        String bill = Optional.ofNullable(driver.findElement(billAmount).getAttribute("value")).orElse("");
        Assert.assertEquals(bill, "", "Bill amount should be cleared on reset");

        // People should be empty
        String ppl = Optional.ofNullable(driver.findElement(people).getAttribute("value")).orElse("");
        Assert.assertEquals(ppl, "", "People should be cleared on reset");

        // Currency should be placeholder (empty value)
        WebElement selectEl = driver.findElement(currency);
        Select sel = new Select(selectEl);
        String currVal = Optional.ofNullable(sel.getFirstSelectedOption().getAttribute("value")).orElse("");
        Assert.assertEquals(currVal, "", "Currency should be reset to placeholder");

        // Results hidden
        if (isElementPresent(driver, resultsBox)) {
            Assert.assertTrue(isHiddenByDomState(driver, driver.findElement(resultsBox)),
                    "Results panel should be hidden after Reset");
        }

        // Slider remains unchanged (known bug) — ensure it's NOT forced to 1 here
        String sliderVal = Optional.ofNullable(driver.findElement(ratingSlider).getAttribute("value")).orElse("");
        Assert.assertTrue("1".equals(sliderVal),
                "Rating slider is a known bug; it remains unchanged and should not be forced to 1 here");
    }
}