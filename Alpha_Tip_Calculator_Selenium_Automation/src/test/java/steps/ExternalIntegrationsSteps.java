package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import utils.DriverFactory;

import java.net.URI;
import java.time.Duration;
import java.util.Set;

public class ExternalIntegrationsSteps {

    private static final Logger log = LoggerFactory.getLogger(ExternalIntegrationsSteps.class);

    // Locators
    private final By financeBuzzLink = By.cssSelector("a[href*='financebuzz.com/surprising-facts-about-tipping']");

    // Windows
    private String originalWindow;

    // -------------------------
    // TC047: Click link -> (new tab OR same tab) -> verify URL
    // -------------------------
    @When("I click the FinanceBuzz {string} link")
    public void i_click_the_financebuzz_link(String ignoredAlias) {
        sweepAlert(Duration.ofSeconds(1)); // just in case

        originalWindow = driver().getWindowHandle();
        Set<String> before = driver().getWindowHandles();

        WebElement link = wait(Duration.ofSeconds(12))
                .until(ExpectedConditions.elementToBeClickable(financeBuzzLink));

        String href = link.getDomAttribute("href");
        if (href == null) href = link.getAttribute("href");
        log.info("Clicking FinanceBuzz link: {}", href);

        link.click();
        sleep(300);

        // Switch if a new window appeared; otherwise remain (same-tab)
        switchIfNewWindowAppeared(before, Duration.ofSeconds(8));
    }

    @Then("the FinanceBuzz article should open successfully")
    public void the_financebuzz_article_should_open_successfully() {
        waitForDocumentReady(Duration.ofSeconds(12));

        String url = driver().getCurrentUrl();
        String host = uriHost(url);

        Assert.assertTrue(host != null && host.endsWith("financebuzz.com"),
                "Expected host financebuzz.com but got: " + host);
        Assert.assertTrue(url.startsWith("https://financebuzz.com/surprising-facts-about-tipping"),
                "Expected URL to start with https://financebuzz.com/surprising-facts-about-tipping but was: " + url);

        log.info("FinanceBuzz article opened: {}", url);
    }

    // -------------------------
    // TC048: Keyboard activate -> just verify loaded
    // -------------------------
    @When("I activate the FinanceBuzz link using keyboard")
    public void i_activate_the_link_using_keyboard() {
        sweepAlert(Duration.ofSeconds(1)); // just in case

        originalWindow = driver().getWindowHandle();

        WebElement link = wait(Duration.ofSeconds(12))
                .until(ExpectedConditions.visibilityOfElementLocated(financeBuzzLink));

        link.sendKeys(Keys.ENTER);
        log.info("Activated FinanceBuzz link via keyboard (Enter).");
    }

    @Then("the FinanceBuzz page should load successfully")
    public void the_financebuzz_page_should_load_successfully() {
        // If a new window exists, switch to it; otherwise remain
        if (driver().getWindowHandles().size() > 1) {
            switchToNewestWindow();
        }

        waitForDocumentReady(Duration.ofSeconds(12));

        String url = driver().getCurrentUrl();
        String host = uriHost(url);

        Assert.assertTrue(host != null && host.endsWith("financebuzz.com"),
                "Expected host financebuzz.com but got: " + host);
        log.info("FinanceBuzz page loaded successfully at {}", url);
    }

    // -------------------------
    // Helpers (always read driver from DriverFactory)
    // -------------------------
    private WebDriver driver() {
        return DriverFactory.getDriver();
    }

    private WebDriverWait wait(Duration timeout) {
        return new WebDriverWait(driver(), timeout);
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

    private void switchIfNewWindowAppeared(Set<String> beforeHandles, Duration timeout) {
        long end = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < end) {
            Set<String> current = driver().getWindowHandles();
            if (current.size() > beforeHandles.size()) {
                for (String h : current) {
                    if (!beforeHandles.contains(h)) {
                        driver().switchTo().window(h);
                        log.info("Switched to new tab: {}", driver().getCurrentUrl());
                        return;
                    }
                }
            }
            sleep(150);
        }
        log.info("No new tab opened; continuing in the same tab.");
    }

    private void switchToNewestWindow() {
        String newest = null;
        for (String h : driver().getWindowHandles()) {
            if (!h.equals(originalWindow)) newest = h;
        }
        if (newest != null) driver().switchTo().window(newest);
    }

    private void waitForDocumentReady(Duration timeout) {
        try {
            new WebDriverWait(driver(), timeout)
                    .until(d -> "complete".equals(
                            ((JavascriptExecutor) d).executeScript("return document.readyState")));
        } catch (TimeoutException te) {
            log.warn("Document readyState did not reach 'complete' within timeout.");
        }
    }

    private String uriHost(String url) {
        try {
            return URI.create(url).getHost();
        } catch (Exception e) {
            return null;
        }
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
}