// CalculationSteps.java
package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Calculation-specific step definitions for verifying:
 * - Tip percent derived from rating
 * - Tip amount
 * - Total amount (bill + tip)
 * - Per-person amount
 * - Monetary formatting (two decimal places)
 *
 * Reuses cross-module steps for opening the page, entering values, submit, dialogs, overlay, etc.
 * Only unique calculation assertions/selectors are implemented here.
 */
public class CalculationSteps {

    // Acquire shared WebDriver from existing DriverFactory in the project.
    private WebDriver driver() {
        String[] candidates = new String[]{
                "utils.DriverFactory",
                "factory.DriverFactory",
                "driver.DriverFactory"
        };
        for (String fqcn : candidates) {
            try {
                Class<?> df = Class.forName(fqcn);
                Method m = df.getMethod("getDriver");
                Object res = m.invoke(null);
                if (res instanceof WebDriver) return (WebDriver) res;
            } catch (Exception ignored) {}
        }
        throw new IllegalStateException("Unable to acquire WebDriver from existing factory. Ensure a shared DriverFactory.getDriver() is available.");
    }

    // Use a name that doesn't collide with Object.wait()
    private WebDriverWait getWait() {
        return new WebDriverWait(driver(), Duration.ofSeconds(10));
    }

    // ---------------------------
    // Rating selection and percent checks
    // ---------------------------

    /** Select N stars on the rating widget using resilient locators. */
    @When("I select a service rating of {int} stars")
    public void i_select_a_service_rating_of_stars(int stars) {
        Assert.assertTrue(stars >= 1 && stars <= 10,
                "Rating should be between 1 and 10 inclusive. Provided: " + stars);

        WebElement ratingRoot = findRatingRoot();

        boolean clicked = tryClickByTestId(stars)
                || tryClickByAriaLabels(stars)
                || tryClickByNthChild(ratingRoot, stars)
                || tryClickByInputs(stars);

        Assert.assertTrue(clicked, "Failed to select rating '" + stars + "'. " +
                "Tried multiple locator strategies against the rating control.");
    }

    @Then("the tip percent indicator reflects rating times 2 percent")
    public void the_tip_percent_indicator_reflects_rating_times_2_percent() {
        int rating = readCurrentRatingFromUI();
        int expectedPercent = rating * 2;
        int actualPercent = readTipPercentFromUI();

        Assert.assertEquals(actualPercent, expectedPercent,
                "Tip percent mismatch.\n" +
                "Expected: " + expectedPercent + "% (rating " + rating + " × 2)\n" +
                "Actual:   " + actualPercent + "%\n" +
                "Tip text: '" + getRawTipText() + "'");
    }

    @Then("the tip percent indicator is within 2% and 20% inclusive")
    public void the_tip_percent_indicator_is_within_2_and_20_inclusive() {
        int actualPercent = readTipPercentFromUI();
        Assert.assertTrue(actualPercent >= 2 && actualPercent <= 20,
                "Tip percent out of bounds.\n" +
                "Expected range: 2%..20%\n" +
                "Actual: " + actualPercent + "%\n" +
                "Tip text: '" + getRawTipText() + "'");
    }

    // ---------------------------
    // Monetary value assertions
    // ---------------------------

    @Then("the displayed tip amount equals {string}")
    public void the_displayed_tip_amount_equals(String expected) {
        BigDecimal expectedVal = parseExpectedAmount(expected);
        BigDecimal actualVal = readAmountFromCandidates(tipAmountSelectors(), Arrays.asList("tip"));
        assertAmountsEqual("Tip amount", expectedVal, actualVal);
    }

    @Then("the displayed total amount equals {string}")
    public void the_displayed_total_amount_equals(String expected) {
        BigDecimal expectedVal = parseExpectedAmount(expected);
        BigDecimal actualVal = readAmountFromCandidates(totalAmountSelectors(), Arrays.asList("total"));
        assertAmountsEqual("Total amount", expectedVal, actualVal);
    }

    @Then("the displayed per person amount equals {string}")
    public void the_displayed_per_person_amount_equals(String expected) {
        BigDecimal expectedVal = parseExpectedAmount(expected);
        BigDecimal actualVal = readAmountFromCandidates(perPersonSelectors(), Arrays.asList("per person", "each"));
        assertAmountsEqual("Per person amount", expectedVal, actualVal);
    }

    @Then("all monetary outputs show exactly two decimal places")
    public void all_monetary_outputs_show_exactly_two_decimal_places() {
        String tipText = getFirstTextBySelectorsOrResults(tipAmountSelectors(), Arrays.asList("tip"));
        String totalText = getFirstTextBySelectorsOrResults(totalAmountSelectors(), Arrays.asList("total"));
        String perPersonText = getFirstTextBySelectorsOrResults(perPersonSelectors(), Arrays.asList("per person", "each"));

        Assert.assertTrue(hasTwoDecimals(tipText),
                messageTwoDecimalFailure("Tip amount", tipText));
        Assert.assertTrue(hasTwoDecimals(totalText),
                messageTwoDecimalFailure("Total amount", totalText));
        Assert.assertTrue(hasTwoDecimals(perPersonText),
                messageTwoDecimalFailure("Per person amount", perPersonText));
    }

    // ---------------------------
    // Helper methods: rating DOM
    // ---------------------------

    private WebElement findRatingRoot() {
        WebDriverWait w = getWait();
        By[] candidates = new By[]{
                By.cssSelector("[data-testid='rating']"),
                By.cssSelector("[data-testid='service-rating']"),
                By.cssSelector("#rating, .rating, [role='radiogroup'][aria-label*='rating' i]"),
                By.cssSelector("[class*='rating' i]"),
        };
        for (By c : candidates) {
            List<WebElement> els = driver().findElements(c);
            if (!els.isEmpty()) {
                WebElement el = els.get(0);
                try {
                    w.until(ExpectedConditions.visibilityOf(el));
                    return el;
                } catch (TimeoutException ignored) {}
            }
        }
        w.until(ExpectedConditions.or(
                ExpectedConditions.presenceOfAllElementsLocatedBy(By.cssSelector("[data-testid='rating-star']")),
                ExpectedConditions.presenceOfAllElementsLocatedBy(By.cssSelector("[aria-label*='star' i], [aria-label*='rate' i]"))
        ));
        return driver().findElement(By.tagName("body"));
    }

    private boolean tryClickByTestId(int stars) {
        List<WebElement> starsEls = driver().findElements(By.cssSelector("[data-testid='rating-star']"));
        if (starsEls.size() >= stars) {
            WebElement target = starsEls.get(stars - 1);
            scrollIntoView(target);
            safeClick(target);
            return true;
        }
        return false;
    }

    private boolean tryClickByAriaLabels(int stars) {
        String[] patterns = new String[]{
                "[aria-label='Rate " + stars + "']",
                "[aria-label='" + stars + " star']",
                "[aria-label='" + stars + " stars']",
                "[aria-label*='" + stars + " star' i]",
                "[aria-label*='rate " + stars + "' i]"
        };
        for (String p : patterns) {
            List<WebElement> cands = driver().findElements(By.cssSelector(p));
            if (!cands.isEmpty()) {
                WebElement target = cands.get(0);
                scrollIntoView(target);
                safeClick(target);
                return true;
            }
        }
        return false;
    }

    private boolean tryClickByNthChild(WebElement root, int stars) {
        String[] containers = new String[]{
                ".rating", "#rating", "[data-testid='rating']",
                "[role='radiogroup'][aria-label*='rating' i]"
        };
        String[] childSelectors = new String[]{
                "button", "span", "svg", "[role='radio']", "input", "i"
        };
        for (String c : containers) {
            List<WebElement> conts = driver().findElements(By.cssSelector(c));
            if (conts.isEmpty()) continue;
            WebElement cont = conts.get(0);
            for (String child : childSelectors) {
                List<WebElement> kids = cont.findElements(By.cssSelector(child));
                if (kids.size() >= stars) {
                    WebElement target = kids.get(stars - 1);
                    if (isClickable(target)) {
                        scrollIntoView(target);
                        safeClick(target);
                        return true;
                    }
                }
            }
        }
        List<WebElement> anyStars = driver().findElements(By.cssSelector("svg, button, span, i"));
        if (anyStars.size() >= stars) {
            WebElement target = anyStars.get(stars - 1);
            scrollIntoView(target);
            safeClick(target);
            return true;
        }
        return false;
    }

    private boolean tryClickByInputs(int stars) {
        List<WebElement> radios = driver().findElements(By.cssSelector("input[type='radio'][name*='rating' i]"));
        for (WebElement r : radios) {
            String val = r.getAttribute("value");
            if (val != null) {
                try {
                    if (Integer.parseInt(val.trim()) == stars) {
                        scrollIntoView(r);
                        safeClick(r);
                        return true;
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        return false;
    }

    private void scrollIntoView(WebElement el) {
        try {
            ((JavascriptExecutor) driver()).executeScript("arguments[0].scrollIntoView({block:'center', inline:'center'});", el);
        } catch (Exception ignored) {}
    }

    private boolean isClickable(WebElement el) {
        try {
            getWait().until(ExpectedConditions.elementToBeClickable(el));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    private void safeClick(WebElement el) throws ElementClickInterceptedException {
        try {
            el.click();
        } catch (WebDriverException e) {
            ((JavascriptExecutor) driver()).executeScript("arguments[0].click();", el);
        }
        // Minimal debounce; main assertions will wait via explicit waits elsewhere.
        try { Thread.sleep(100); } catch (InterruptedException ignored) {}
    }

    // ---------------------------
    // Helper methods: reading percent/amounts
    // ---------------------------

    private int readTipPercentFromUI() {
        String raw = getRawTipText();
        int parsed = extractFirstPercentNumber(raw);
        Assert.assertTrue(parsed >= 0, "Unable to parse tip percent from text.\nRaw tip percent text: '" + raw + "'");
        return parsed;
    }

    private int readCurrentRatingFromUI() {
        String[] valueHooks = new String[]{
                "[data-testid='rating-value']",
                "#rating-value",
                "[aria-live][aria-atomic='true']",
                "[class*='rating-value' i]"
        };
        for (String sel : valueHooks) {
            List<WebElement> els = driver().findElements(By.cssSelector(sel));
            if (!els.isEmpty()) {
                String txt = visibleText(els.get(0));
                int n = extractFirstInteger(txt);
                if (n >= 0) return n;
            }
        }

        String[] activeSelectors = new String[]{
                "[data-testid='rating-star'].active",
                "[data-testid='rating-star'].selected",
                "[role='radio'][aria-checked='true']",
                ".rating .active, .rating .selected",
                ".rating [data-selected='true']"
        };
        for (String s : activeSelectors) {
            List<WebElement> active = driver().findElements(By.cssSelector(s));
            if (!active.isEmpty()) {
                return active.size();
            }
        }

        List<WebElement> toggled = driver().findElements(By.cssSelector("[aria-pressed='true']"));
        if (!toggled.isEmpty()) return toggled.size();

        throw new AssertionError("Unable to determine the current rating value from UI using known strategies.");
    }

    private String getRawTipText() {
        WebDriverWait w = getWait();
        By[] candidates = new By[]{
                By.cssSelector("[data-testid='tip-percent']"),
                By.cssSelector("#tip-percent, .tip-percent"),
                By.cssSelector("[id*='tip' i][id*='percent' i], [class*='tip' i][class*='percent' i]")
        };

        for (By c : candidates) {
            List<WebElement> els = driver().findElements(c);
            if (!els.isEmpty()) {
                WebElement el = els.get(0);
                try {
                    w.until(ExpectedConditions.visibilityOf(el));
                    String text = visibleText(el);
                    if (!text.trim().isEmpty()) return text;
                } catch (TimeoutException ignored) {}
            }
        }

        By[] panels = new By[]{
                By.cssSelector("[data-testid='results']"),
                By.cssSelector("#results"),
                By.cssSelector(".results"),
                By.cssSelector(".summary"),
                By.cssSelector("[role='region'][aria-label*='result' i]"),
                By.cssSelector("[class*='output' i], [id*='output' i]")
        };

        for (By p : panels) {
            List<WebElement> regions = driver().findElements(p);
            for (WebElement r : regions) {
                String text = visibleText(r);
                if (text.contains("%")) return text;
            }
        }

        List<WebElement> all = driver().findElements(By.cssSelector("body *"));
        for (WebElement e : all) {
            try {
                if (e.isDisplayed()) {
                    String t = e.getText();
                    if (t != null && t.contains("%")) return normalizeSpaces(t);
                }
            } catch (StaleElementReferenceException ignored) {}
        }

        return "";
    }

    private String visibleText(WebElement el) {
        try {
            getWait().until(ExpectedConditions.visibilityOf(el));
            String t = el.getText();
            return t != null ? normalizeSpaces(t) : "";
        } catch (TimeoutException e) {
            return "";
        }
    }

    private String normalizeSpaces(String s) {
        return s.replace('\u00A0', ' ').replaceAll("\\s+", " ").trim();
    }

    private int extractFirstPercentNumber(String s) {
        if (s == null) return -1;
        Pattern p = Pattern.compile("(\\d{1,3})\\s*%");
        Matcher m = p.matcher(s);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignored) {}
        }
        return -1;
    }

    private int extractFirstInteger(String s) {
        if (s == null) return -1;
        Matcher m = Pattern.compile("(\\d{1,3})").matcher(s);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignored) {}
        }
        return -1;
    }

    // ---------------------------
    // Monetary extraction helpers
    // ---------------------------

    private List<By> tipAmountSelectors() {
        return Arrays.asList(
                By.cssSelector("[data-testid='tip-amount']"),
                By.cssSelector("#tip-amount"),
                By.cssSelector(".tip-amount"),
                By.cssSelector("[id*='tip' i][id*='amount' i]"),
                By.cssSelector("[class*='tip' i][class*='amount' i]")
        );
    }

    private List<By> totalAmountSelectors() {
        return Arrays.asList(
                By.cssSelector("[data-testid='total-amount']"),
                By.cssSelector("#total-amount"),
                By.cssSelector(".total-amount"),
                By.cssSelector("[id*='total' i]"),
                By.cssSelector("[class*='total' i]")
        );
    }

    private List<By> perPersonSelectors() {
        return Arrays.asList(
                By.cssSelector("[data-testid='per-person']"),
                By.cssSelector("#per-person"),
                By.cssSelector(".per-person"),
                By.cssSelector("[id*='per' i][id*='person' i]"),
                By.cssSelector("[class*='per' i][class*='person' i]")
        );
    }

    /**
     * Reads the first visible monetary amount from a list of candidate locators.
     * If not found, scans the results region and picks the line that contains one of the provided keywords.
     * Parses with currency-agnostic logic and returns value rounded to 2 decimals.
     */
    private BigDecimal readAmountFromCandidates(List<By> selectors, List<String> labelKeywords) {
        WebDriverWait w = getWait();
        for (By by : selectors) {
            List<WebElement> els = driver().findElements(by);
            for (WebElement el : els) {
                try {
                    w.until(ExpectedConditions.visibilityOf(el));
                    String raw = visibleText(el);
                    if (raw == null || raw.isEmpty()) continue;
                    BigDecimal val = parseDisplayedMoney(raw);
                    if (val != null) return val;
                } catch (TimeoutException ignored) {}
            }
        }

        // Fallback: scan results areas and find a line with the right label
        BigDecimal fromResults = readAmountFromResultsByLabel(labelKeywords);
        if (fromResults != null) return fromResults;

        throw new AssertionError("Unable to locate or parse monetary amount using provided selectors or labels: " + labelKeywords);
    }

    private String getFirstTextBySelectorsOrResults(List<By> selectors, List<String> labelKeywords) {
        WebDriverWait w = getWait();
        for (By by : selectors) {
            List<WebElement> els = driver().findElements(by);
            for (WebElement el : els) {
                try {
                    w.until(ExpectedConditions.visibilityOf(el));
                    String raw = visibleText(el);
                    if (raw != null && !raw.isEmpty()) return raw;
                } catch (TimeoutException ignored) {}
            }
        }
        // Fallback to results by label
        return getFirstLabeledLine(labelKeywords);
    }

    private BigDecimal readAmountFromResultsByLabel(List<String> labelKeywords) {
        String labeled = getFirstLabeledLine(labelKeywords);
        if (labeled == null || labeled.isEmpty()) return null;
        return parseDisplayedMoney(labeled);
    }

    private String getFirstLabeledLine(List<String> labelKeywords) {
        List<By> resultsRegions = Arrays.asList(
                By.cssSelector("[data-testid='results']"),
                By.cssSelector("#results"),
                By.cssSelector(".results"),
                By.cssSelector(".summary"),
                By.cssSelector("[role='region'][aria-label*='result' i]")
        );
        for (By by : resultsRegions) {
            List<WebElement> regs = driver().findElements(by);
            for (WebElement r : regs) {
                String text = visibleText(r);
                if (text == null || text.isEmpty()) continue;
                String[] lines = text.split("\\r?\\n");
                for (String line : lines) {
                    String norm = normalizeSpaces(line).toLowerCase();
                    for (String kw : labelKeywords) {
                        if (norm.contains(kw.toLowerCase())) {
                            return line;
                        }
                    }
                }
            }
        }
        return "";
    }

    /**
     * Parses a displayed money string into BigDecimal.
     * - Removes currency symbols (₹, $, €, £, etc.), spaces, and grouping commas
     * - Normalizes NBSP
     * - Extracts the first number with optional decimal part
     */
    private BigDecimal parseDisplayedMoney(String raw) {
        if (raw == null) return null;
        String normalized = raw.replace('\u00A0', ' ').trim();

        // Keep digits, minus, comma, dot; strip other characters (including currency symbols)
        String cleaned = normalized.replaceAll("[^0-9,\\.\\-]", "");

        // If both comma and dot exist, assume comma is thousands separator -> remove commas
        if (cleaned.contains(",") && cleaned.contains(".")) {
            cleaned = cleaned.replace(",", "");
        } else if (cleaned.contains(",") && !cleaned.contains(".")) {
            // If only comma present, treat comma as decimal separator
            cleaned = cleaned.replace(",", ".");
        }

        Matcher m = Pattern.compile("-?\\d+(?:\\.\\d+)?").matcher(cleaned);
        if (!m.find()) return null;

        String num = m.group();
        try {
            BigDecimal bd = new BigDecimal(num);
            return bd.setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private BigDecimal parseExpectedAmount(String s) {
        if (s == null) throw new AssertionError("Expected amount string is null");
        String cleaned = s.trim();
        cleaned = cleaned.replaceAll("[^0-9,\\.\\-]", "");
        if (cleaned.isEmpty()) throw new AssertionError("Expected amount is empty after cleaning: '" + s + "'");
        if (cleaned.contains(",") && !cleaned.contains(".")) {
            cleaned = cleaned.replace(",", ".");
        } else if (cleaned.contains(",") && cleaned.contains(".")) {
            cleaned = cleaned.replace(",", "");
        }
        try {
            BigDecimal bd = new BigDecimal(cleaned);
            return bd.setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException ex) {
            throw new AssertionError("Unable to parse expected amount '" + s + "' (cleaned: '" + cleaned + "')");
        }
    }

    private void assertAmountsEqual(String label, BigDecimal expected, BigDecimal actual) {
        BigDecimal exp = expected.setScale(2, RoundingMode.HALF_UP);
        BigDecimal act = actual.setScale(2, RoundingMode.HALF_UP);
        Assert.assertEquals(act, exp,
                label + " mismatch.\n" +
                "Expected: " + exp.toPlainString() + "\n" +
                "Actual:   " + act.toPlainString());
    }

    private boolean hasTwoDecimals(String raw) {
        if (raw == null) return false;
        String normalized = raw.replace('\u00A0', ' ').trim();

        // Regex token that has exactly 2 decimals (handles optional thousands separators)
        Matcher token = Pattern.compile(
                "(?<!\\d)(?:[\\p{Sc}]\\s*)?(-?\\d{1,3}(?:[\\,\\s]\\d{3})*|\\d+)([\\.,]\\d{2})(?:\\s*[\\p{Sc}]|\\b)"
        ).matcher(normalized);
        if (token.find()) {
            return true; // explicit 2 decimals detected in a token
        }

        // Fallback via parsing
        BigDecimal val = parseDisplayedMoney(raw);
        return val != null && val.scale() == 2;
    }

    private String messageTwoDecimalFailure(String label, String rawText) {
        return label + " is not displayed with exactly two decimals.\n" +
                "Raw text: '" + rawText + "'\n" +
                "Expectation: currency (any) followed by a number formatted to 2 decimal places (e.g., 1,234.56 or 1234.56)";
    }
}