package utils;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.UnexpectedAlertBehaviour;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.logging.LogType;
import org.openqa.selenium.logging.LoggingPreferences;

import java.time.Duration;
import java.util.Objects;
import java.util.logging.Level;

public class DriverFactory {

    private static final ThreadLocal<WebDriver> TL_DRIVER = new ThreadLocal<>();

    /**
     * No-arg init: reads system properties
     *   -Dbrowser=chrome|edge (default: chrome)
     *   -Dheadless=true|false (default: false)
     *   -DbrowserVersion=145  (optional: pin major driver version for WDM)
     */
    public static void initDriver() {
        String browser = System.getProperty("browser", "chrome");
        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "false"));
        String browserVersion = System.getProperty("browserVersion"); // optional
        initDriver(browser, headless, browserVersion);
    }

    /** Overload kept for compatibility */
    public static void initDriver(String browser, boolean headless) {
        initDriver(browser, headless, System.getProperty("browserVersion"));
    }

    public static void initDriver(String browser, boolean headless, String browserVersion) {
        String br = (browser == null || browser.isBlank()) ? "chrome" : browser.toLowerCase();

        switch (br) {
            case "edge":
                TL_DRIVER.set(createEdgeWithWebDriverManager(headless, browserVersion));
                break;
            case "chrome":
            default:
                TL_DRIVER.set(createChromeWithWebDriverManager(headless, browserVersion));
                break;
        }

        Objects.requireNonNull(getDriver(), "Driver was not initialized");

        // Basic default setup
        try {
            getDriver().manage().deleteAllCookies();
            getDriver().manage().timeouts().implicitlyWait(Duration.ofSeconds(0));
        } catch (Exception ignored) { }
    }

    public static WebDriver getDriver() {
        return TL_DRIVER.get();
    }

    public static void quitDriver() {
        WebDriver d = TL_DRIVER.get();
        if (d != null) {
            try {
                d.quit();
            } finally {
                TL_DRIVER.remove();
            }
        }
    }

    // =========================
    // Chrome (WebDriverManager)
    // =========================
    private static WebDriver createChromeWithWebDriverManager(boolean headless, String browserVersion) {
        WebDriverManager wdm = WebDriverManager.chromedriver();
        wdm.clearResolutionCache();
        wdm.clearDriverCache();
        if (browserVersion != null && !browserVersion.isBlank()) {
            wdm.browserVersion(browserVersion.trim());
        }
        wdm.setup();

        ChromeOptions opts = new ChromeOptions();

        if (headless) opts.addArguments("--headless=new");
        opts.addArguments(
                "--disable-gpu",
                "--no-sandbox",
                "--disable-dev-shm-usage",
                "--window-size=1600,1000",
                "--disable-notifications",
                "--disable-infobars",
                "--disable-popup-blocking"
        );

        // Auto-accept unexpected alerts
        opts.setUnhandledPromptBehaviour(UnexpectedAlertBehaviour.ACCEPT);

        // (Optional) Enable BROWSER logs for debug
        LoggingPreferences lp = new LoggingPreferences();
        lp.enable(LogType.BROWSER, Level.ALL);
        opts.setCapability("goog:loggingPrefs", lp);

        return new ChromeDriver(opts);
    }

    // ======================
    // Edge (WebDriverManager)
    // ======================
    private static WebDriver createEdgeWithWebDriverManager(boolean headless, String browserVersion) {
        WebDriverManager wdm = WebDriverManager.edgedriver();
        wdm.clearResolutionCache();
        wdm.clearDriverCache();
        if (browserVersion != null && !browserVersion.isBlank()) {
            wdm.browserVersion(browserVersion.trim());
        }
        wdm.setup();

        EdgeOptions opts = new EdgeOptions();

        if (headless) opts.addArguments("--headless=new");
        opts.addArguments(
                "--disable-gpu",
                "--no-sandbox",
                "--disable-dev-shm-usage",
                "--window-size=1600,1000",
                "--disable-notifications",
                "--disable-infobars",
                "--disable-popup-blocking"
        );

        // Auto-accept unexpected alerts
        opts.setUnhandledPromptBehaviour(UnexpectedAlertBehaviour.ACCEPT);

        // (Optional) Enable BROWSER logs
        LoggingPreferences lp = new LoggingPreferences();
        lp.enable(LogType.BROWSER, Level.ALL);
        opts.setCapability("goog:loggingPrefs", lp);
        opts.setCapability("ms:loggingPrefs", lp);

        return new EdgeDriver(opts);
    }
}
