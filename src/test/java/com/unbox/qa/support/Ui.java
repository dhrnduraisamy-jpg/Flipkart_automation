package com.unbox.qa.support;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.SearchContext;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class Ui {
    private static final By CHALLENGE_FRAME = By.cssSelector(
            "iframe[title*='recaptcha challenge' i], iframe[title*='hcaptcha challenge' i], "
                    + "iframe[title*='security challenge' i], iframe[title*='captcha' i]:not([title='reCAPTCHA'])");
    private static final By BODY = By.tagName("body");
    private static final Pattern CHALLENGE_TEXT = Pattern.compile(
            "(?i)^(?:verify (?:that )?you(?: are|'re) (?:a )?human|are you (?:a human|a robot)"
                    + "|(?:please )?(?:complete the (?:captcha|security check)"
                    + "|(?:verify|confirm) (?:that )?you(?: are|'re) (?:a )?human)"
                    + "|human verification|access denied|request blocked|just a moment)[.!?]*$");

    private final WebDriver driver;
    private final Duration timeout;

    public Ui(WebDriver driver, Duration timeout) {
        this.driver = driver;
        this.timeout = timeout;
    }

    public <T> T await(String description, Supplier<T> condition) {
        return waitFor(description).until(ignored -> {
            checkForBlock();
            return condition.get();
        });
    }

    public WebElement click(String description, Supplier<WebElement> locate) {
        return waitFor(description).ignoring(ElementClickInterceptedException.class).until(ignored -> {
            checkForBlock();
            WebElement control = locate.get();
            if (control == null || !control.isDisplayed() || !control.isEnabled()
                    || "true".equals(control.getDomAttribute("aria-disabled"))) {
                return null;
            }
            control.click();
            return control;
        });
    }

    private WebDriverWait waitFor(String description) {
        WebDriverWait wait = new WebDriverWait(driver, timeout, Duration.ofMillis(150));
        wait
                .ignoring(StaleElementReferenceException.class)
                .withMessage(description);
        return wait;
    }

    public WebElement visible(By... locators) {
        return firstVisible(driver, locators);
    }

    public String currentUrl() {
        return driver.getCurrentUrl();
    }

    public static WebElement firstVisible(SearchContext context, By... locators) {
        for (By locator : locators) {
            for (WebElement element : context.findElements(locator)) {
                if (element.isDisplayed()) {
                    return element;
                }
            }
        }
        return null;
    }

    public static By text(String text) {
        return By.xpath(".//*[not(self::script or self::style) and normalize-space(.)=" + literal(text)
                + " and not(*[normalize-space(.)=" + literal(text) + "])]");
    }

    public static String literal(String value) {
        if (!value.contains("'")) {
            return "'" + value + "'";
        }
        if (!value.contains("\"")) {
            return "\"" + value + "\"";
        }
        String[] parts = value.split("'", -1);
        StringBuilder result = new StringBuilder("concat(");
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                result.append(", \"'\", ");
            }
            result.append("'").append(parts[i]).append("'");
        }
        return result.append(")").toString();
    }

    public static String textOf(WebElement element) {
        return AssessmentData.normalize(element.getText());
    }

    public static List<WebElement> ancestors(WebElement node) {
        // XPath returns document order; reverse it so the smallest matching scope wins.
        return node.findElements(By.xpath("./ancestor::*[not(self::body or self::html)]")).reversed();
    }

    public void checkForBlock() {
        WebElement body = visible(BODY);
        if (visible(CHALLENGE_FRAME) != null || CHALLENGE_TEXT.matcher(driver.getTitle().strip()).matches()) {
            throw environmentBlock();
        }
        if (body != null) {
            for (String line : body.getText().split("\\R")) {
                if (CHALLENGE_TEXT.matcher(line.strip()).matches()) {
                    throw environmentBlock();
                }
            }
        }
    }

    private EnvironmentBlockedException environmentBlock() {
        return new EnvironmentBlockedException(
                "ENVIRONMENT BLOCK at " + driver.getCurrentUrl() + ": verification or access denial detected. "
                        + "Stopped without interacting with it.");
    }

    public static final class EnvironmentBlockedException extends RuntimeException {
        public EnvironmentBlockedException(String message) {
            super(message);
        }
    }
}
