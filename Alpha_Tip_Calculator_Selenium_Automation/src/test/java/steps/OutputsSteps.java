package steps;

import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import utils.DriverFactory; // Adjust if your DriverFactory package differs

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

import org.testng.Assert;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class OutputsSteps {

    // --------- Locators ----------
    private final By billAmount = By.cssSelector("#billAmount");
    private final By currency = By.cssSelector("#currency");
    private final By people = By.cssSelector("#people");
    private final By calcBtn = By.cssSelector("#calcBtn");

    private final By confirmBox = By.cssSelector("#confirmBox");
    private final By confirmOk = By.cssSelector("#confirmOk");
    private final By confirmCancel = By.cssSelector("#confirmCancel");

    private final By resultsBox = By.cssSelector("#resultsBox");

    // Celebration layers (both paths)
    private final By celebrateOverlay = By.cssSelector("#celebrateOverlay");
    private final By confettiLayer = By.cssSelector("#confettiLayer");

    // Stars / rating
    private final By starsGroup = By.cssSelector("#stars");
    private By starByValue(String value) {
        return By.cssSelector("#stars .star[data-value='" + value + "']");
    }

    // Feedback modal (for 1–2 stars)
    private final By feedbackModal = By.cssSelector("#feedbackModal");
    private final By feedbackClose = By.cssSelector("#feedbackClose");
    private final By feedbackCancel = By.cssSelector("#feedbackCancel");

    // Rating slider (for baseline/grab value)
    private final By ratingSlider = By.cssSelector("#serviceRating");

    // --------- Baseline capture for TC028/TC035 ----------
    private String baseBill = null;
    private String baseCurrencyValue = null;
    private String basePeople = null;
    private String baseRating = null; // slider value as string

    // --------- Waits & DOM helpers ----------
    private WebDriverWait wait(WebDriver driver) {
        // 20s to tolerate first render + animations + network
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

    /**
     * Hidden iff ANY hidden signal is set:
     *  - boolean [hidden] attribute present
     *  - class contains "hidden"
     *  - aria-hidden="true"
     */
    private boolean isHiddenByDomState(WebDriver driver, WebElement el) {
        String cls = Optional.ofNullable(el.getAttribute("class")).orElse("");
        String ariaHidden = Optional.ofNullable(el.getAttribute("aria-hidden")).orElse("");
        boolean hasHiddenAttr = el.getAttribute("hidden") != null;
        return hasHiddenAttr || cls.contains("hidden") || "true".equalsIgnoreCase(ariaHidden);
    }

    /** Visible iff NONE of the hidden signals are set. */
    private boolean isVisibleByDomState(WebDriver driver, WebElement el) {
        return !isHiddenByDomState(driver, el);
    }

    private void waitForVisibleByDomState(WebDriver driver, By locator) {
        // Ensure the node exists
        wait(driver).until(ExpectedConditions.presenceOfElementLocated(locator));
        // Then poll DOM-driven visibility
        wait(driver).until(d -> {
            WebElement el = d.findElement(locator);
            return isVisibleByDomState(d, el);
        });
    }

    private void waitForHiddenByDomState(WebDriver driver, By locator) {
        wait(driver).until(d -> {
            if (!isElementPresent(d, locator)) return true; // removed counts as hidden
            WebElement el = d.findElement(locator);
            return isHiddenByDomState(d, el);
        });
    }

    private void waitForConfirmDialogAppears(WebDriver driver) {
        wait(driver).until(ExpectedConditions.presenceOfElementLocated(confirmBox));
        wait(driver).until(d -> {
            WebElement box = d.findElement(confirmBox);
            return isVisibleByDomState(d, box);
        });
    }

    /** Ensure a rating is selected before submitting; if none, pick a safe non-feedback value (5). */
    private void ensureRatingSelected(WebDriver driver) {
        wait(driver).until(ExpectedConditions.presenceOfElementLocated(starsGroup));
        List<WebElement> selected = driver.findElements(By.cssSelector("#stars .star[aria-checked='true']"));
        if (!selected.isEmpty()) return;

        By star = starByValue("5");
        WebElement starEl = wait(driver).until(ExpectedConditions.elementToBeClickable(star));
        starEl.click();
        wait(driver).until(d -> {
            try {
                return "true".equalsIgnoreCase(d.findElement(star).getAttribute("aria-checked"));
            } catch (NoSuchElementException e) {
                return false;
            }
        });
    }

    /** Feedback modal (low ratings) defensive handling. */
    private void waitForAndDismissFeedbackModalIfPresent(WebDriver driver) {
        if (!isElementPresent(driver, feedbackModal)) return;

        try {
            new WebDriverWait(driver, Duration.ofSeconds(3)).until(d -> {
                WebElement modal = d.findElement(feedbackModal);
                return isVisibleByDomState(d, modal);
            });

            try {
                if (isElementPresent(driver, feedbackCancel)) {
                    WebElement cancel = driver.findElement(feedbackCancel);
                    if (cancel.isDisplayed() && cancel.isEnabled()) cancel.click();
                } else if (isElementPresent(driver, feedbackClose)) {
                    WebElement close = driver.findElement(feedbackClose);
                    if (close.isDisplayed() && close.isEnabled()) close.click();
                }
            } catch (ElementClickInterceptedException ignored) {
                try { Thread.sleep(100); } catch (InterruptedException ignored2) {}
                if (isElementPresent(driver, feedbackClose)) {
                    WebElement close = driver.findElement(feedbackClose);
                    if (close.isDisplayed() && close.isEnabled()) close.click();
                }
            }

            waitForHiddenByDomState(driver, feedbackModal);

        } catch (TimeoutException ignored) {
            // Modal never appeared within 3s; proceed
        }
    }

    // ---------- Celebration Layer (broadened to support both overlay & confetti) ----------

    /** Confetti-layer 'active' heuristics using DOM-only signals (no computed styles). */
    private boolean isConfettiActive(WebDriver driver) {
        if (!isElementPresent(driver, confettiLayer)) return false;

        WebElement el = driver.findElement(confettiLayer);
        String cls = Optional.ofNullable(el.getAttribute("class")).orElse("");
        String dataActive = Optional.ofNullable(el.getAttribute("data-active")).orElse("");
        String inner = Optional.ofNullable(el.getAttribute("innerHTML")).orElse("");

        // Consider it active if:
        //  - class does NOT contain 'hidden'  OR
        //  - data-active="true"               OR
        //  - innerHTML is not empty (particles injected)
        boolean classShows = !cls.contains("hidden");
        boolean dataShows = "true".equalsIgnoreCase(dataActive);
        boolean hasParticles = inner.trim().length() > 0;

        return classShows || dataShows || hasParticles;
    }

    /** Any celebration (overlay OR confetti) appears, with fast polling to catch short bursts. */
    private void waitForAnyCelebrationToAppear(WebDriver driver) {
        // Fail early if neither element exists in DOM
        if (!isElementPresent(driver, celebrateOverlay) && !isElementPresent(driver, confettiLayer)) {
            Assert.fail("No celebration elements present in DOM: #celebrateOverlay or #confettiLayer");
        }

        Wait<WebDriver> fastWait = new FluentWait<>(driver)
                .withTimeout(Duration.ofSeconds(10))
                .pollingEvery(Duration.ofMillis(100))
                .ignoring(NoSuchElementException.class);

        fastWait.until(d -> {
            // Path A: full overlay becomes visible by DOM
            if (isElementPresent(d, celebrateOverlay)) {
                WebElement ov = d.findElement(celebrateOverlay);
                if (isVisibleByDomState(d, ov)) return true;
            }
            // Path B: confetti layer is considered active
            return isConfettiActive(d);
        });
    }

    /** Wait until celebrations are finished (overlay hidden AND confetti inactive). */
    private void waitForCelebrationsToFinish(WebDriver driver) {
        // Overlay path: wait hidden/removed if present
        if (isElementPresent(driver, celebrateOverlay)) {
            waitForHiddenByDomState(driver, celebrateOverlay);
        }

        // Confetti path: wait until inactive (innerHTML empty AND class contains 'hidden' OR data-active != true)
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

                // Consider finished when no particles AND either hidden or not flagged active
                return noParticles && (hiddenByClass || inactiveFlag);
            });
        }
    }

    // ---------------- Steps: Inputs ----------------

    @When("I enter a valid bill amount {string}")
    public void i_enter_a_valid_bill_amount(String amount) {
        WebDriver driver = DriverFactory.getDriver();
        WebElement el = wait(driver).until(ExpectedConditions.presenceOfElementLocated(billAmount));
        el.clear();
        el.sendKeys(amount);
    }

    @And("I select a valid non-default currency option")
    public void i_select_a_valid_non_default_currency_option() {
        WebDriver driver = DriverFactory.getDriver();
        WebElement selectEl = wait(driver).until(ExpectedConditions.presenceOfElementLocated(currency));
        Select sel = new Select(selectEl);
        List<WebElement> options = sel.getOptions();
        WebElement candidate = options.stream()
                .filter(o -> {
                    String v = Optional.ofNullable(o.getAttribute("value")).orElse("");
                    return !v.trim().isEmpty();
                })
                .findFirst()
                .orElseThrow(() -> new AssertionError("No non-default currency option found"));
        sel.selectByValue(candidate.getAttribute("value"));
    }

    @And("I enter a valid people count {string}")
    public void i_enter_a_valid_people_count(String count) {
        WebDriver driver = DriverFactory.getDriver();
        WebElement el = wait(driver).until(ExpectedConditions.presenceOfElementLocated(people));
        el.clear();
        el.sendKeys(count);
    }

    // Explicitly set rating via star (prevents feedback modal for low ratings)
    @And("I set the service rating to {string}")
    public void i_set_the_service_rating_to(String ratingValue) {
        WebDriver driver = DriverFactory.getDriver();
        wait(driver).until(ExpectedConditions.presenceOfElementLocated(starsGroup));
        By star = starByValue(ratingValue);
        WebElement starEl = wait(driver).until(ExpectedConditions.elementToBeClickable(star));
        starEl.click();
        wait(driver).until(d -> {
            try {
                return "true".equalsIgnoreCase(d.findElement(star).getAttribute("aria-checked"));
            } catch (NoSuchElementException e) {
                return false;
            }
        });
    }

    // ---------------- Steps: Submissions & Dialogs ----------------

    @And("I click Submit")
    public void i_click_submit() {
        WebDriver driver = DriverFactory.getDriver();
        ensureRatingSelected(driver);
        wait(driver).until(ExpectedConditions.elementToBeClickable(calcBtn)).click();
    }

    @Then("the confirm dialog appears")
    public void the_confirm_dialog_appears() {
        WebDriver driver = DriverFactory.getDriver();
        waitForConfirmDialogAppears(driver);
        WebElement box = driver.findElement(confirmBox);
        Assert.assertTrue(
                isVisibleByDomState(driver, box),
                "#confirmBox should be visible before confirmation"
        );
    }

    @When("I confirm the calculation")
    public void i_confirm_the_calculation() {
        WebDriver driver = DriverFactory.getDriver();
        waitForConfirmDialogAppears(driver);
        driver.findElement(confirmOk).click();
        try { Thread.sleep(150); } catch (InterruptedException ignored) {}
        waitForHiddenByDomState(driver, confirmBox);
        waitForAndDismissFeedbackModalIfPresent(driver);
        // NOTE: We DO NOT wait for overlay to finish here anymore.
    }

    @When("I click Cancel on the confirmation dialog")
    public void i_click_cancel_on_the_confirmation_dialog() {
        WebDriver driver = DriverFactory.getDriver();
        waitForConfirmDialogAppears(driver);
        driver.findElement(confirmCancel).click();
        waitForHiddenByDomState(driver, confirmBox);
    }

    @Then("the confirm dialog should be closed")
    public void the_confirm_dialog_should_be_closed() {
        WebDriver driver = DriverFactory.getDriver();
        if (!isElementPresent(driver, confirmBox)) {
            Assert.assertTrue(true, "#confirmBox absent implies closed");
            return;
        }
        WebElement box = driver.findElement(confirmBox);
        Assert.assertTrue(
                isHiddenByDomState(driver, box),
                "#confirmBox should be hidden/closed"
        );
    }

    @And("I submit the calculation and confirm if prompted")
    public void i_submit_the_calculation_and_confirm_if_prompted() {
        WebDriver driver = DriverFactory.getDriver();
        ensureRatingSelected(driver);
        wait(driver).until(ExpectedConditions.elementToBeClickable(calcBtn)).click();
        try {
            new WebDriverWait(driver, Duration.ofSeconds(5))
                    .until(d -> isElementPresent(d, confirmBox) && isVisibleByDomState(d, d.findElement(confirmBox)));
            driver.findElement(confirmOk).click();
            try { Thread.sleep(150); } catch (InterruptedException ignored) {}
            waitForHiddenByDomState(driver, confirmBox);
        } catch (TimeoutException te) {
            // Confirm didn't appear; continue
        }
        waitForAndDismissFeedbackModalIfPresent(driver);
        // Leave overlay waits/assertions to scenario steps
    }

    // ---------------- Steps: Overlays & Results ----------------

    @Then("the celebration overlay should appear")
    public void the_celebration_overlay_should_appear() {
        WebDriver driver = DriverFactory.getDriver();
        waitForAnyCelebrationToAppear(driver);

        // Assert at least one path is truly 'visible/active'
        boolean overlayVisible = false;
        if (isElementPresent(driver, celebrateOverlay)) {
            overlayVisible = isVisibleByDomState(driver, driver.findElement(celebrateOverlay));
        }
        boolean confettiActive = isConfettiActive(driver);

        Assert.assertTrue(
                overlayVisible || confettiActive,
                "A celebration layer should appear (either #celebrateOverlay visible or #confettiLayer active)"
        );
    }

    @And("I wait for the celebration overlay to finish")
    public void i_wait_for_the_celebration_overlay_to_finish() {
        WebDriver driver = DriverFactory.getDriver();
        waitForCelebrationsToFinish(driver);
    }

    @Then("the results panel becomes visible")
    public void the_results_panel_becomes_visible() {
        WebDriver driver = DriverFactory.getDriver();
        waitForVisibleByDomState(driver, resultsBox);
        WebElement box = driver.findElement(resultsBox);
        Assert.assertTrue(
                isVisibleByDomState(driver, box),
                "#resultsBox should be visible"
        );
    }

    @Then("the results panel is hidden")
    public void the_results_panel_is_hidden() {
        WebDriver driver = DriverFactory.getDriver();
        if (!isElementPresent(driver, resultsBox)) {
            Assert.assertTrue(true, "#resultsBox absent implies hidden");
            return;
        }
        WebElement box = driver.findElement(resultsBox);
        Assert.assertTrue(
                isHiddenByDomState(driver, box),
                "#resultsBox should be hidden"
        );
    }

    // ---------------- Steps: Baseline capture & verification ----------------

    @And("I capture the current input values as baseline")
    public void i_capture_the_current_input_values_as_baseline() {
        WebDriver driver = DriverFactory.getDriver();

        String bill = Optional.ofNullable(driver.findElement(billAmount).getAttribute("value")).orElse("");
        String peopleVal = Optional.ofNullable(driver.findElement(people).getAttribute("value")).orElse("");
        String currencyVal = getSelectedCurrencyValue(driver);
        String ratingVal = Optional.ofNullable(driver.findElement(ratingSlider).getAttribute("value")).orElse("");

        this.baseBill = bill;
        this.basePeople = peopleVal;
        this.baseCurrencyValue = currencyVal;
        this.baseRating = ratingVal;
    }

    @Then("the page inputs remain unchanged from baseline")
    public void the_page_inputs_remain_unchanged_from_baseline() {
        WebDriver driver = DriverFactory.getDriver();

        String bill = Optional.ofNullable(driver.findElement(billAmount).getAttribute("value")).orElse("");
        String peopleVal = Optional.ofNullable(driver.findElement(people).getAttribute("value")).orElse("");
        String currencyVal = getSelectedCurrencyValue(driver);
        String ratingVal = Optional.ofNullable(driver.findElement(ratingSlider).getAttribute("value")).orElse("");

        Assert.assertEquals(bill, Optional.ofNullable(baseBill).orElse(""), "Bill amount should remain unchanged");
        Assert.assertEquals(peopleVal, Optional.ofNullable(basePeople).orElse(""), "People count should remain unchanged");
        Assert.assertEquals(currencyVal, Optional.ofNullable(baseCurrencyValue).orElse(""), "Currency should remain unchanged");
        Assert.assertEquals(ratingVal, Optional.ofNullable(baseRating).orElse(""), "Rating slider value should remain unchanged");
    }

    private String getSelectedCurrencyText(WebDriver driver) {
        WebElement selectEl = driver.findElement(currency);
        Select sel = new Select(selectEl);
        return sel.getFirstSelectedOption().getText();
    }

    private String getSelectedCurrencyValue(WebDriver driver) {
        WebElement selectEl = driver.findElement(currency);
        Select sel = new Select(selectEl);
        return Optional.ofNullable(sel.getFirstSelectedOption().getAttribute("value")).orElse("");
    }

    // ---------------- Steps: Currency symbol consistency (support for TC038) ----------------

    @Then("the currency symbol in results is consistent with the selected currency")
    public void the_currency_symbol_in_results_is_consistent_with_the_selected_currency() {
        WebDriver driver = DriverFactory.getDriver();

        String optionText = getSelectedCurrencyText(driver);
        String expectedSymbol = extractCurrencySymbolFromText(optionText);

        waitForVisibleByDomState(driver, resultsBox);

        String resultsText = driver.findElement(resultsBox).getText();
        List<String> foundSymbols = extractCurrencySymbolsFromResultsText(resultsText);
        List<String> unique = foundSymbols.stream().distinct().collect(Collectors.toList());

        Assert.assertTrue(
                !foundSymbols.isEmpty(),
                "At least one currency symbol should be present in results adjacent to amounts"
        );

        Assert.assertEquals(
                unique.size(), 1,
                "All monetary outputs should use a single consistent symbol"
        );

        Assert.assertEquals(
                unique.get(0), expectedSymbol,
                "The results symbol should match the selected currency symbol. Option text: '" + optionText + "'"
        );
    }

    private String extractCurrencySymbolFromText(String optionText) {
        final String symbolClass = "[$€£₹¥₩₽₨₺₫₪₴฿₦₱₲₡₸₭₵؋៛₮₳]";
        Pattern p = Pattern.compile(symbolClass + "+");
        Matcher m = p.matcher(optionText);
        String last = null;
        while (m.find()) last = m.group();
        if (last != null) return last;

        Pattern bracketed = Pattern.compile("\\((.*?)\\)");
        Matcher mb = bracketed.matcher(optionText);
        if (mb.find()) {
            String inside = mb.group(1);
            Matcher ms = p.matcher(inside);
            if (ms.find()) return ms.group();
        }
        return optionText.trim();
    }

    private List<String> extractCurrencySymbolsFromResultsText(String resultsText) {
        final String symbolChars = "[$€£₹¥₩₽₨₺₫₪₴฿₦₱₲₡₸₭₵؋៛₮₳]";
        Pattern symbolBefore = Pattern.compile("(" + symbolChars + "+)\\s*\\d");
        Pattern symbolAfter = Pattern.compile("\\d\\s*(" + symbolChars + "+)");

        java.util.ArrayList<String> found = new java.util.ArrayList<>();
        Matcher mb = symbolBefore.matcher(resultsText);
        while (mb.find()) found.add(mb.group(1));
        Matcher ma = symbolAfter.matcher(resultsText);
        while (ma.find()) found.add(ma.group(1));
        return found;
    }

    // ---------- Optional: debug helper ----------
    @SuppressWarnings("unused")
    private void logCelebrationState(WebDriver driver, String tag) {
        try {
            if (isElementPresent(driver, celebrateOverlay)) {
                WebElement el = driver.findElement(celebrateOverlay);
                System.out.printf(
                        "%s #celebrateOverlay -> class='%s', aria-hidden='%s', hasHidden=%s%n",
                        tag,
                        String.valueOf(el.getAttribute("class")),
                        String.valueOf(el.getAttribute("aria-hidden")),
                        String.valueOf(el.getAttribute("hidden") != null)
                );
            } else {
                System.out.println(tag + " #celebrateOverlay -> absent");
            }
            if (isElementPresent(driver, confettiLayer)) {
                WebElement el = driver.findElement(confettiLayer);
                System.out.printf(
                        "%s #confettiLayer -> class='%s', data-active='%s', innerHTML.length=%d%n",
                        tag,
                        String.valueOf(el.getAttribute("class")),
                        String.valueOf(el.getAttribute("data-active")),
                        Optional.ofNullable(el.getAttribute("innerHTML")).orElse("").length()
                );
            } else {
                System.out.println(tag + " #confettiLayer -> absent");
            }
        } catch (Exception e) {
            System.out.println(tag + " celebration state logging error: " + e.getMessage());
        }
    }
}
