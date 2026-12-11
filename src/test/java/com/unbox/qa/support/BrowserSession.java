package com.unbox.qa.support;

import java.net.MalformedURLException;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;

public final class BrowserSession {
    private BrowserSession() {}

    public static WebDriver start(BrowserSettings settings) throws MalformedURLException {
        if ("chrome".equals(settings.browser())) {
            ChromeOptions options = new ChromeOptions();
            options.setPageLoadStrategy(PageLoadStrategy.NONE);
            options.addArguments("--window-size=1440,1000");
            if (settings.headless()) {
                options.addArguments("--headless=new");
            }
            return settings.remoteUrl() == null ? new ChromeDriver(options)
                    : new RemoteWebDriver(settings.remoteUrl().toURL(), options);
        }
        if ("edge".equals(settings.browser())) {
            EdgeOptions options = new EdgeOptions();
            options.setPageLoadStrategy(PageLoadStrategy.NONE);
            options.addArguments("--window-size=1440,1000");
            if (settings.headless()) {
                options.addArguments("--headless=new");
            }
            return settings.remoteUrl() == null ? new EdgeDriver(options)
                    : new RemoteWebDriver(settings.remoteUrl().toURL(), options);
        }
        throw new IllegalArgumentException("Unsupported browser: " + settings.browser());
    }
}
