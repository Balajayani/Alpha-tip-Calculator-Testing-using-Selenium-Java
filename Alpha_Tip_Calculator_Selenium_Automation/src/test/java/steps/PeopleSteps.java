package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;
import org.testng.Assert;
import utils.DriverFactory;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

public class PeopleSteps {

    // -------- Locators (aligned with app) --------
    private final By billAmount    = By.cssSelector("#billAmount");
    private final By currency      = By.cssSelector("#currency");
    private final By people        = By.cssSelector("#people");
    private final By calcBtn       = By.cssSelector("#calcBtn");
    private final By confirmBox    = By.cssSelector("#confirmBox");
    private final By confirmOk     = By.cssSelector("#confirmOk");
    private final By resultsBox    = By.cssSelector("#resultsBox");

    // Rating controls (TC018–TC020)
    private final By ratingSlider  = By.cssSelector("#serviceRating");
    private final By starsGroup    = By.cssSelector("#stars");
    private final By allStars      = By.cssSelector("#stars .star");

    private WebDriverWait wait(WebDriver driver) {
        return new WebDriverWait(driver, Duration.ofSeconds(20));
    }

    private boolean isElementPresent(WebDriver driver, By locator) {
        try { driver.findElement(locator); return true; }
        catch (NoSuchElementException e) { return false; }
    }

    /** DOM-only visibility (same as other classes). */
    private boolean isHiddenByDomState(WebElement el) {
        String cls = Optional.ofNullable(el.getAttribute("class")).orElse("");
        String ariaHidden = Optional.ofNullable(el.getAttribute("aria-hidden")).orElse("");
        boolean hasHiddenAttr = el.getAttribute("hidden") != null;
        return hasHiddenAttr || cls.contains("hidden") || "true".equalsIgnoreCase(ariaHidden);
    }

    private boolean isResultsVisible(WebDriver driver) {
        if (!isElementPresent(driver, resultsBox)) return false;
        WebElement box = driver.findElement(resultsBox);
        return !isHiddenByDomState(box);
    }

    // -------- People helpers --------
    private void setPeopleValue(WebDriver driver, String value) {
        WebElement ppl = wait(driver).until(ExpectedConditions.presenceOfElementLocated(people));
        ppl.clear();
        if (!value.trim().isEmpty()) {
            ppl.sendKeys(value);
        }
        // Force blur so native validation triggers if applicable
        try {
            ppl.sendKeys(Keys.TAB);
        } catch (Exception ignored) {
            try { ((JavascriptExecutor) driver).executeScript("arguments[0].blur()", ppl); } catch (Exception ignored2) {}
        }
    }

    /** Keep currency & bill valid to isolate people validation; DO NOT overwrite 'people'. */
    private void ensureOtherRequiredInputs(WebDriver driver) {
        // Currency → select first non-placeholder
        WebElement selectEl = driver.findElement(currency);
        Select sel = new Select(selectEl);
        String currentVal = Optional.ofNullable(sel.getFirstSelectedOption().getAttribute("value")).orElse("");
        if (currentVal.trim().isEmpty()) {
            List<WebElement> options = sel.getOptions();
            for (WebElement opt : options) {
                String v = Optional.ofNullable(opt.getAttribute("value")).orElse("");
                if (!v.trim().isEmpty()) { sel.selectByValue(v); break; }
            }
        }
        // Bill → set to 100 if empty
        WebElement billEl = driver.findElement(billAmount);
        if (Optional.ofNullable(billEl.getAttribute("value")).orElse("").isEmpty()) {
            billEl.sendKeys("100");
        }
        // People — scenario controls it
    }

    /** DOM-only ways to extract inline error for #people. */
    private String getPeopleInlineError(WebDriver driver) {
        StringBuilder buf = new StringBuilder();
        WebElement input = driver.findElement(people);

        // (A) aria-invalid + aria-describedby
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
                    } catch (NoSuchElementException ignored) {}
                }
            }
        }

        // (B) Common explicit error nodes
        String[] cssCandidates = new String[] {
            "#peopleError",
            "[data-error-for='people']",
            ".error-msg[for='people']",
            ".error[for='people']",
            ".helper-text[for='people']",
        };
        for (String css : cssCandidates) {
            for (WebElement el : driver.findElements(By.cssSelector(css))) {
                String t = Optional.ofNullable(el.getText()).orElse("").trim();
                if (!t.isEmpty()) buf.append(t).append("\n");
            }
        }

        // (C) Near-sibling heuristics
        try {
            for (WebElement el : driver.findElements(By.xpath(
                "//*[@id='people']/following-sibling::*[self::div or self::span]" +
                "[contains(translate(@class,'ERROR','error'),'error') or " +
                " contains(translate(@class,'MSG','msg'),'msg') or " +
                " contains(translate(@class,'HELP','help'),'help')]"
            ))) {
                String t = Optional.ofNullable(el.getText()).orElse("").trim();
                if (!t.isEmpty()) buf.append(t).append("\n");
            }
        } catch (Exception ignored) {}

        // (D) Within parent container
        try {
            for (WebElement el : driver.findElements(By.xpath(
                "//*[@id='people']/parent::*//*[contains(translate(@class,'ERROR','error'),'error') or " +
                "contains(translate(@class,'MSG','msg'),'msg') or " +
                "contains(translate(@class,'HELP','help'),'help')]"
            ))) {
                String t = Optional.ofNullable(el.getText()).orElse("").trim();
                if (!t.isEmpty()) buf.append(t).append("\n");
            }
        } catch (Exception ignored) {}

        return buf.toString().trim();
    }

    private boolean hasPeopleInlineError(WebDriver driver) {
        String msg = getPeopleInlineError(driver);
        if (msg != null && !msg.isBlank()) return true;

        // Extra signals: aria-invalid + HTML5 validity + validationMessage
        try {
            WebElement input = driver.findElement(people);
            String ariaInvalid = Optional.ofNullable(input.getAttribute("aria-invalid")).orElse("");
            if ("true".equalsIgnoreCase(ariaInvalid)) return true;

            Object valid = ((JavascriptExecutor) driver)
                .executeScript("return (arguments[0].validity && arguments[0].validity.valid===false)", input);
            if (Boolean.TRUE.equals(valid)) return true;

            Object vMsg = ((JavascriptExecutor) driver)
                .executeScript("return (arguments[0].validationMessage || '')", input);
            if (vMsg != null && !String.valueOf(vMsg).trim().isEmpty()) return true;
        } catch (Exception ignored) {}

        return false;
    }

    // Quick helper just for waits
    private boolean isPeopleInvalid(WebDriver driver) {
        try {
            WebElement input = driver.findElement(people);
            String ariaInvalid = Optional.ofNullable(input.getAttribute("aria-invalid")).orElse("");
            if ("true".equalsIgnoreCase(ariaInvalid)) return true;

            Object valid = ((JavascriptExecutor) driver)
                .executeScript("return (arguments[0].validity && arguments[0].validity.valid===false)", input);
            if (Boolean.TRUE.equals(valid)) return true;

            Object vMsg = ((JavascriptExecutor) driver)
                .executeScript("return (arguments[0].validationMessage || '')", input);
            return vMsg != null && !String.valueOf(vMsg).trim().isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    // =================================================================
    // PEOPLE STEPS — required for TC012–TC017 (no duplicates with others)
    // =================================================================

    /** Can pass "", symbols, 1e2, negatives, etc. */
    @When("I enter people count as {string}")
    public void i_enter_people_count_as(String value) {
        WebDriver driver = DriverFactory.getDriver();
        setPeopleValue(driver, value);
    }

    /** Positive assertion after submission handled elsewhere. */
    @Then("the calculator should be submitted without people count errors")
    public void the_calculator_should_be_submitted_without_people_count_errors() {
        WebDriver driver = DriverFactory.getDriver();
        wait(driver).until(ExpectedConditions.presenceOfElementLocated(resultsBox));
        Assert.assertTrue(isResultsVisible(driver), "Results should be displayed");
        Assert.assertFalse(hasPeopleInlineError(driver), "No inline error should be present for people");
    }

    /** Negative assertion: results must be blocked, inline/invalid state must appear. */
    @Then("the people count field should reject the value")
    public void the_people_count_field_should_reject_the_value() {
        WebDriver driver = DriverFactory.getDriver();

        ensureOtherRequiredInputs(driver);

        // Submit to trigger validation
        driver.findElement(calcBtn).click();

        // Confirm (if popup is shown)
        try {
            wait(driver).until(ExpectedConditions.visibilityOfElementLocated(confirmBox));
            driver.findElement(confirmOk).click();
            new WebDriverWait(driver, Duration.ofSeconds(5))
                .until(ExpectedConditions.invisibilityOfElementLocated(confirmBox));
        } catch (TimeoutException ignored) {}

        // Wait for ANY of: inline error, HTML5 invalid, or (bug) results visible
        new WebDriverWait(driver, Duration.ofSeconds(9)).until(d ->
            hasPeopleInlineError(d) || isPeopleInvalid(d) || isResultsVisible(d)
        );

        String currentPeopleValue = Optional.ofNullable(driver.findElement(people).getAttribute("value")).orElse("");
        String inlineErrorText    = getPeopleInlineError(driver);

        // Assert: invalid people should block results
        Assert.assertFalse(
            isResultsVisible(driver),
            "Results should not appear for invalid number of people.\n"
                + "Current people value: [" + currentPeopleValue + "]\n"
                + "Captured inline error (if any): [" + inlineErrorText + "]\n"
                + "HTML5 invalid=" + isPeopleInvalid(driver)
        );

        // Assert: inline or invalid state must exist
        Assert.assertTrue(
            hasPeopleInlineError(driver) || isPeopleInvalid(driver),
            "An inline error or invalid state should be shown for people after confirming invalid input.\n"
                + "Current people value: [" + currentPeopleValue + "]"
        );
    }

    /** Check that an inline error (or invalid state) appears (TC017). */
    @Then("the people count field should show an inline error")
    public void the_people_count_field_should_show_an_inline_error() {
        WebDriver driver = DriverFactory.getDriver();

        ensureOtherRequiredInputs(driver);

        // Submit to trigger validation
        driver.findElement(calcBtn).click();

        // Confirm (if popup is shown)
        try {
            wait(driver).until(ExpectedConditions.visibilityOfElementLocated(confirmBox));
            driver.findElement(confirmOk).click();
            new WebDriverWait(driver, Duration.ofSeconds(5))
                .until(ExpectedConditions.invisibilityOfElementLocated(confirmBox));
        } catch (TimeoutException ignored) {}

        // Wait for inline error OR invalid state OR (bug) results appear
        boolean gotSignal = false;
        try {
            new WebDriverWait(driver, Duration.ofSeconds(7))
                .until(d -> hasPeopleInlineError(d) || isPeopleInvalid(d) || isResultsVisible(d));
            gotSignal = true;
        } catch (TimeoutException te) {
            // Fallthrough to hard assert below (gives clearer failure)
        }

        if (!gotSignal) {
            Assert.fail("No inline/invalid state rendered for people within timeout.");
        }

        if (isResultsVisible(driver)) {
            // Fail fast with a clear bug message (instead of letting a wait timeout)
            Assert.fail("BUG: Results became visible for invalid people input; expected an inline error instead.");
        }

        Assert.assertTrue(hasPeopleInlineError(driver) || isPeopleInvalid(driver),
            "Inline error or HTML5 invalid state should be displayed for invalid people count");
    }

    // =================================================================
    // RATING STEPS — TC018–TC020
    // =================================================================

    @When("I click on rating star {string}")
    public void i_click_on_rating_star(String value) {
        WebDriver driver = DriverFactory.getDriver();
        wait(driver).until(ExpectedConditions.presenceOfElementLocated(starsGroup));
        WebElement star = wait(driver).until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("#stars .star[data-value='" + value.trim() + "']")));
        try { ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'})", star); } catch (Exception ignored) {}
        star.click();
    }

    @Then("rating star {string} should be selected")
    public void rating_star_should_be_selected(String value) {
        WebDriver driver = DriverFactory.getDriver();
        WebElement star = wait(driver).until(ExpectedConditions.presenceOfElementLocated(
                By.cssSelector("#stars .star[data-value='" + value.trim() + "']")));
        String ariaChecked = Optional.ofNullable(star.getAttribute("aria-checked")).orElse("");
        String cls = Optional.ofNullable(star.getAttribute("class")).orElse("");
        boolean selected = "true".equalsIgnoreCase(ariaChecked)
                || cls.toLowerCase().contains("active")
                || cls.toLowerCase().contains("selected")
                || cls.toLowerCase().contains("on");
        Assert.assertTrue(selected, "Star " + value + " should be marked selected");
    }

    @Then("the selected rating value should be {string} out of {string}")
    public void the_selected_rating_value_should_be_out_of(String current, String total) {
        WebDriver driver = DriverFactory.getDriver();
        List<WebElement> stars = wait(driver).until(d -> d.findElements(allStars));
        Assert.assertEquals(String.valueOf(stars.size()), total.trim(),
                "Total number of rating stars should match 'out of' value");

        WebElement slider = wait(driver).until(ExpectedConditions.presenceOfElementLocated(ratingSlider));
        String sliderVal = Optional.ofNullable(slider.getAttribute("value")).orElse("").trim();
        Assert.assertEquals(sliderVal, current.trim(), "Slider value should reflect selected rating");
    }

    @Then("the rating slider value should be {string}")
    public void the_rating_slider_value_should_be(String expected) {
        WebDriver driver = DriverFactory.getDriver();
        WebElement slider = wait(driver).until(ExpectedConditions.presenceOfElementLocated(ratingSlider));
        String sliderVal = Optional.ofNullable(slider.getAttribute("value")).orElse("").trim();
        Assert.assertEquals(sliderVal, expected.trim(), "Slider value mismatch");
    }

    @When("I move the rating slider to {string}")
    public void i_move_the_rating_slider_to(String value) {
        WebDriver driver = DriverFactory.getDriver();
        WebElement slider = wait(driver).until(ExpectedConditions.presenceOfElementLocated(ratingSlider));
        ((JavascriptExecutor) driver).executeScript(
            "arguments[0].value = arguments[1];" +
            "arguments[0].dispatchEvent(new Event('input', {bubbles:true}));" +
            "arguments[0].dispatchEvent(new Event('change', {bubbles:true}));",
            slider, value.trim()
        );
        try { Thread.sleep(100); } catch (InterruptedException ignored) {}
    }
}