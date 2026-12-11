package com.unbox.qa.tests;

import com.unbox.qa.support.BrowserSession;
import com.unbox.qa.support.BrowserSettings;
import com.unbox.qa.support.Ui;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.testng.ITestResult;
import org.testng.Reporter;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

public abstract class BrowserTest {
    protected BrowserSettings settings;
    protected WebDriver driver;
    protected Ui ui;
    protected boolean authenticationInProgress;

    protected void saveScreenshot(String label) throws IOException {
        if (!(driver instanceof TakesScreenshot camera)) {
            throw new IllegalStateException("The WebDriver session does not support screenshots");
        }
        Path directory = Files.createDirectories(Path.of("target", "screenshots"));
        Path screenshot = directory.resolve(label + "-" + UUID.randomUUID() + ".png");
        Files.write(screenshot, camera.getScreenshotAs(OutputType.BYTES));
        Reporter.log("Screenshot: " + screenshot, true);
    }

    @BeforeMethod
    public void startBrowser() throws IOException {
        authenticationInProgress = false;
        settings = BrowserSettings.load();
        Reporter.log("Starting " + settings.browser() + " against " + settings.baseUrl(), true);
        driver = BrowserSession.start(settings);
        ui = new Ui(driver, settings.timeout());
    }

    @AfterMethod(alwaysRun = true)
    public void stopBrowser(ITestResult result) {
        try {
            if (!result.isSuccess() && !authenticationInProgress && driver instanceof TakesScreenshot) {
                saveScreenshot(result.getName());
            }
        } catch (IOException | WebDriverException error) {
            Reporter.log("Unable to save failure screenshot: " + error, true);
        } finally {
            if (driver != null) {
                driver.quit();
                driver = null;
            }
        }
    }
}
