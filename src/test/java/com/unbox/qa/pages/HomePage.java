package com.unbox.qa.pages;

import com.unbox.qa.support.Ui;
import java.net.URI;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public final class HomePage {
    private static final By SEARCH_INPUT = By.name("q");
    private static final By LOGIN_PROMPT = Ui.text("Log in for the best experience");
    private static final By LOGIN_POPUP_CLOSE = By.xpath(
            ".//*[@aria-label='Close' or @aria-label='close' or normalize-space(.)='\u2715'"
                    + " or normalize-space(.)='\u00D7'][not(*[normalize-space(.)='\u2715' or normalize-space(.)='\u00D7'])]");
    private static final By LOGIN_POPUP_CLOSE_LEGACY = By.cssSelector("button._2doB4z, span._30XB9F");

    private final WebDriver driver;
    private final Ui ui;

    public HomePage(WebDriver driver, Ui ui) {
        this.driver = driver;
        this.ui = ui;
    }

    public void open(URI baseUrl) {
        driver.get(baseUrl.toString());
        ui.await("Flipkart global search field on the homepage", () -> ui.visible(SEARCH_INPUT));
    }

    // [OPTIONAL_LOGIN_POPUP] Absence is allowed; a visible popup must be dismissed.
    public boolean dismissLoginPopupIfPresent() {
        try {
            ui.await("Optional login pop-up top-right cross", this::loginCross);
        } catch (TimeoutException timeout) {
            ui.checkForBlock();
            if (ui.visible(LOGIN_PROMPT) != null || loginCross() != null) {
                throw timeout;
            }
            return false;
        }
        ui.click("Close the visible login pop-up", this::loginCross);
        ui.await("Login pop-up disappears", () -> loginCross() == null && ui.visible(LOGIN_PROMPT) == null);
        return true;
    }

    public void searchFor(String keyword) {
        ui.click("Clickable global search field", () -> ui.visible(SEARCH_INPUT));
        WebElement search = ui.await("Editable global search field", () -> {
            WebElement input = ui.visible(SEARCH_INPUT);
            return input != null && input.isEnabled() && input.getDomAttribute("readonly") == null ? input : null;
        });
        search.clear();
        search.sendKeys(keyword, Keys.ENTER);
    }

    private WebElement loginCross() {
        WebElement prompt = ui.visible(LOGIN_PROMPT);
        if (prompt != null) {
            for (WebElement scope : Ui.ancestors(prompt)) {
                WebElement cross = Ui.firstVisible(scope, LOGIN_POPUP_CLOSE);
                if (cross != null) {
                    return cross;
                }
            }
        }
        return ui.visible(LOGIN_POPUP_CLOSE_LEGACY);
    }
}
