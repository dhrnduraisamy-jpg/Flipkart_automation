package com.unbox.qa.tests;

import com.unbox.qa.pages.CartPage;
import com.unbox.qa.pages.ComparisonPage;
import com.unbox.qa.pages.HomePage;
import com.unbox.qa.pages.LoginPage;
import com.unbox.qa.pages.ProductPage;
import com.unbox.qa.pages.SearchResultsPage;
import com.unbox.qa.support.AssessmentData;
import java.io.IOException;
import java.math.BigDecimal;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriverException;
import org.testng.Reporter;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertTrue;

public final class FlipkartAssessmentTest extends BrowserTest {
    @Test(description = "Search mobile phones, compare results 10 and 11, and verify the cart lifecycle")
    public void comparePhonesAndVerifyCartLifecycle() throws IOException {
        String loginPhone = System.getenv("FLIPKART_LOGIN_PHONE");
        boolean enterPhoneInBrowser = Boolean.getBoolean("flipkart.manualLogin");
        boolean manualLogin = enterPhoneInBrowser || loginPhone != null;
        if (manualLogin && (settings.headless() || settings.remoteUrl() != null
                || !"https://www.flipkart.com/".equals(settings.baseUrl().toString()))) {
            throw new IllegalArgumentException(
                    "Manual login requires a local headed browser on https://www.flipkart.com/");
        }
        if (!enterPhoneInBrowser && loginPhone != null && !loginPhone.matches("[0-9]{10}")) {
            throw new IllegalArgumentException("FLIPKART_LOGIN_PHONE must contain exactly 10 digits");
        }
        SoftAssert checks = new SoftAssert();
        HomePage home = new HomePage(driver, ui);
        SearchResultsPage results = new SearchResultsPage(driver, ui);
        ProductPage product = new ProductPage(ui);
        CartPage cart = new CartPage(driver, ui);
        int first = AssessmentData.FIRST_PHONE;
        int second = AssessmentData.SECOND_PHONE;

        step("1. Open Flipkart and close the login popup using its cross if shown");
        home.open(settings.baseUrl());
        Reporter.log(home.dismissLoginPopupIfPresent() ? "Login popup dismissed." : "No login popup shown.", true);

        step("2. Click global search, search for mobile, and verify the live results summary");
        home.searchFor(AssessmentData.SEARCH_TERM);
        verify(checks, "search-results", true, () -> {
            String summary = results.searchSummary(AssessmentData.SEARCH_TERM);
            Reporter.log("Observed search summary: " + summary, true);
            assertTrue(AssessmentData.isValidSearchSummary(summary),
                    "Expected results 1-24 for mobile with a valid total of at least 24; observed: " + summary);
        });

        step("3. Select the 10th and 11th results and verify both in the compare tray");
        String firstName = results.productName(first);
        String secondName = results.productName(second);
        verify(checks, "compare-distinct-products", false, () -> assertNotEquals(firstName, secondName));
        selectForComparison(checks, results, first);
        verify(checks, "compare-first-tray-entry", false, () -> assertTrue(results.trayContains(firstName)));
        selectForComparison(checks, results, second);
        verify(checks, "compare-first-still-selected", false, () -> assertTrue(results.waitForCompared(first)));
        verify(checks, "compare-both-tray-entries", false,
                () -> assertTrue(results.trayContains(firstName, secondName)));
        String searchTab = results.openComparison(firstName, secondName);
        verify(checks, "compare-results-10-and-11", true,
                () -> assertTrue(new ComparisonPage(ui).showsProducts(firstName, secondName)));
        results.returnFromComparison(searchTab, AssessmentData.SEARCH_TERM, first, firstName);

        step("4. Click the 10th product name and verify its detail page");
        var selected = results.openProduct(first);
        assertEquals(selected.name(), firstName, "The previously compared 10th result should be opened");
        Reporter.log("Selected listing: " + selected.name() + "; price (INR): " + selected.price(), true);
        verify(checks, "product-10", true, () -> assertTrue(product.showsProduct(selected.name())));

        step("5. Add to cart, verify the cart control changes, and confirm item and Total Amount");
        product.addToCart();
        verify(checks, "product-cart-button", false, () -> assertTrue(product.waitForGoingToCart(),
                "Control must visibly change to Going to cart, Go to cart, or the confirmed cart icon"));
        product.openCartIfNeeded();
        cart.isOpen(); // Cart navigation must succeed before interacting with the item.
        verify(checks, "cart-selected-product", false, () -> assertTrue(cart.containsProduct(selected.name())));
        verify(checks, "cart-quantity-1", true,
                () -> assertCartState(cart, selected.name(), AssessmentData.START_QUANTITY, selected.price()));

        step("6. Select 2 from the quantity dropdown and verify the updated cart");
        verify(checks, "cart-select-quantity-2", false,
                () -> cart.selectQuantity(selected.name(), AssessmentData.UPDATED_QUANTITY));
        verify(checks, "cart-quantity-2", true,
                () -> assertCartState(cart, selected.name(), AssessmentData.UPDATED_QUANTITY, selected.price()));

        step("7. Remove the item and confirm only if Flipkart displays a dialog");
        cart.requestRemoval(selected.name());
        if (cart.removalNeedsConfirmation()) {
            saveScreenshot("cart-remove-confirmation");
            cart.confirmRemoval();
            var expectedNotice = AssessmentData.removalNotice(selected.name());
            verify(checks, "cart-removal-notice", false,
                    () -> assertTrue(expectedNotice.matcher(cart.removalNotice(selected.name(), expectedNotice)).matches()));
        } else {
            Reporter.log("Flipkart removed the item directly without a confirmation dialog.", true);
        }

        step("8. Verify the item is gone and capture Missing Cart items?");
        verify(checks, "cart-removal-completed", false, () -> assertTrue(cart.removalCompleted(selected.name())));
        boolean headingShown = verify(checks, "cart-empty", true,
                () -> assertTrue(cart.showsText(AssessmentData.EMPTY_CART_HEADING)));
        if (manualLogin && headingShown) {
            step("9. Request OTP and wait for manual login in the browser");
            authenticationInProgress = true;
            var cartUrl = cart.openEmptyCartLogin();
            LoginPage login = new LoginPage(driver, ui);
            if (enterPhoneInBrowser) {
                Reporter.log("Enter your mobile number in the browser and click Request OTP or Continue.", true);
            } else if (!login.requestOtp(loginPhone)) {
                Reporter.log("Selenium could not verify submitting the phone number. "
                        + "Use Flipkart's login form in the browser to request the code if needed.", true);
            }
            Reporter.log("Enter and submit the OTP in the browser and leave the window open. "
                    + "The test will capture the signed-in cart without requiring you to open the account menu. "
                    + "Waiting up to three minutes. Do not share the OTP in chat.", true);
            login.waitForSignIn(cart);
            step("10. Capture the signed-in cart before closing the browser");
            cart.waitForCartAfterSignIn(cartUrl);
            saveScreenshot("cart-signed-in");
            authenticationInProgress = false;
        }
        checks.assertAll();
    }

    private void selectForComparison(SoftAssert checks, SearchResultsPage results, int row) throws IOException {
        verify(checks, "compare-row-" + row + "-initial", false,
                () -> assertFalse(results.isCompared(row), "Checkbox starts unchecked"));
        if (!results.isCompared(row)) {
            results.selectForComparison(row);
        }
        verify(checks, "compare-row-" + row + "-selected", false, () -> assertTrue(results.waitForCompared(row)));
    }

    private boolean verify(SoftAssert checks, String checkpoint, boolean captureSuccess, Runnable check) throws IOException {
        try {
            check.run();
        } catch (AssertionError | TimeoutException failure) {
            String message = checkpoint + ": " + failure.getMessage();
            Reporter.log("Verification failed: " + message, true);
            checks.fail(message, failure);
            try {
                saveScreenshot("failed-" + checkpoint);
            } catch (IOException | WebDriverException screenshotFailure) {
                Reporter.log("Unable to capture " + checkpoint + ": " + screenshotFailure, true);
            }
            return false;
        }
        if (captureSuccess) {
            saveScreenshot(checkpoint);
        }
        return true;
    }

    private static void assertCartState(CartPage cart, String product, String quantity, BigDecimal unitPrice) {
        BigDecimal expected = unitPrice.multiply(new BigDecimal(quantity));
        var actual = cart.waitForQuantityAndTotal(product, quantity, expected);
        assertEquals(actual.itemsTotal().compareTo(expected), 0, "Unexpected cart merchandise total");
        Reporter.log("Verified cart quantity " + quantity + " (INR): total " + actual.total() + ", platform fee " + actual.platformFee()
                + ", Protect Promise Fee " + actual.protectPromiseFee() + ", merchandise " + actual.itemsTotal(), true);
    }

    private static void step(String description) {
        Reporter.log(description, true);
    }
}
