package com.unbox.qa.pages;

import com.unbox.qa.support.AssessmentData;
import com.unbox.qa.support.Ui;
import java.net.URI;
import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchSessionException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class LoginPage {
    private static final By PHONE_INPUT = By.cssSelector(
            "input[autocomplete='tel'], input[type='tel'], input[aria-label='Enter Email/Mobile number' i]");
    private static final By PHONE_INPUT_BY_LABEL = By.xpath(
            ".//*[normalize-space(.)='Enter Email/Mobile number' and not(*)]/parent::*//input");
    private static final By REQUEST_OTP_ACTION = By.xpath(
            ".//*[normalize-space(translate(., 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'))='request otp'"
                    + " and not(*[normalize-space(translate(., 'ABCDEFGHIJKLMNOPQRSTUVWXYZ',"
                    + " 'abcdefghijklmnopqrstuvwxyz'))='request otp'])]"
                    + " | .//input[@type='submit' and translate(@value, 'ABCDEFGHIJKLMNOPQRSTUVWXYZ',"
                    + " 'abcdefghijklmnopqrstuvwxyz')='request otp']");
    private static final By CART_LOGIN_HEADING = Ui.text("Log in to check your Cart");
    private static final By CONTINUE_WITH_PHONE = By.xpath(
            "./ancestor::*[.//input[@type='tel'] and .//button[normalize-space(.)='Continue']][1]"
                    + "//button[normalize-space(.)='Continue']");
    private static final By MY_ACCOUNT_ACTION = Ui.text("My Account");
    private static final By LOGOUT_ACTION = Ui.text("Logout");
    private static final By OTP_INPUT = By.cssSelector(
            "input[autocomplete='one-time-code'], input[aria-label*='OTP' i], input[placeholder*='OTP' i]");

    private final WebDriver driver;
    private final Ui ui;

    public LoginPage(WebDriver driver, Ui ui) {
        this.driver = driver;
        this.ui = ui;
    }

    public boolean requestOtp(String phone) {
        var field = ui.await("Editable Flipkart phone input", () -> {
            requireFlipkartOrigin();
            var input = ui.visible(PHONE_INPUT, PHONE_INPUT_BY_LABEL);
            return input != null && input.isEnabled() && input.getDomAttribute("readonly") == null ? input : null;
        });
        requireFlipkartOrigin();
        field.sendKeys(phone);
        try {
            ui.click("Request OTP or continue with the cart login phone number", this::phoneSubmitControl);
            return true;
        } catch (TimeoutException timeout) {
            ui.checkForBlock();
            requireFlipkartOrigin();
            return false;
        }
    }

    private WebElement phoneSubmitControl() {
        URI url = requireFlipkartOrigin();
        WebElement requestOtp = ui.visible(REQUEST_OTP_ACTION);
        if (requestOtp != null || !"/login".equals(url.getPath())) {
            return requestOtp;
        }
        WebElement heading = ui.visible(CART_LOGIN_HEADING);
        return heading == null ? null : Ui.firstVisible(heading, CONTINUE_WITH_PHONE);
    }

    // [MANUAL_OTP] Observe the signed-in UI without reading or entering the OTP.
    public void waitForSignIn(CartPage cart) {
        boolean[] loginFormSeen = {false};
        String[] lastState = {"No completed page check"};
        try {
            new WebDriverWait(driver, Duration.ofMinutes(3))
                    .ignoring(StaleElementReferenceException.class)
                    .until(ignored -> {
                        try {
                            ui.checkForBlock();
                            URI url = requireFlipkartOrigin();
                            if ("/login".equals(url.getPath()) || ui.visible(CART_LOGIN_HEADING,
                                    Ui.text(AssessmentData.EMPTY_CART_LOGIN), REQUEST_OTP_ACTION,
                                    PHONE_INPUT, PHONE_INPUT_BY_LABEL, OTP_INPUT) != null) {
                                loginFormSeen[0] = true;
                                lastState[0] = "Login page or form still visible";
                                return false;
                            }
                            if (ui.visible(MY_ACCOUNT_ACTION, LOGOUT_ACTION) != null) {
                                return true;
                            }
                            if (!CartPage.isCartUrl(url.toString())) {
                                lastState[0] = "Not on the cart; no account controls visible";
                                return false;
                            }
                            boolean signedOut = cart.hasSignedOutControls();
                            boolean loaded = cart.hasLoadedContents();
                            lastState[0] = "On cart; login previously seen: " + loginFormSeen[0]
                                    + ", cart contents loaded: " + loaded + ", signed-out controls visible: " + signedOut;
                            return loginFormSeen[0] && loaded && !signedOut;
                        } catch (TimeoutException transition) {
                            String message = transition.getMessage();
                            if (message != null && (message.contains("aborted by navigation")
                                    || message.contains("target frame detached"))) {
                                return false;
                            }
                            throw transition;
                        }
                    });
        } catch (NoSuchSessionException disconnected) {
            throw new IllegalStateException(
                    "The browser disconnected during manual sign-in. The signed-in cart screenshot was not captured.",
                    disconnected);
        } catch (TimeoutException timeout) {
            throw new TimeoutException("Signed-in cart was not confirmed. Last observed state: " + lastState[0],
                    timeout);
        }
    }

    private URI requireFlipkartOrigin() {
        URI url = URI.create(driver.getCurrentUrl());
        if (!"https".equalsIgnoreCase(url.getScheme()) || !"www.flipkart.com".equalsIgnoreCase(url.getHost())
                || (url.getPort() != -1 && url.getPort() != 443)) {
            throw new IllegalStateException("Manual login is only supported on https://www.flipkart.com");
        }
        return url;
    }
}
