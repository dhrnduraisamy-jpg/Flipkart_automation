package com.unbox.qa.pages;

import com.unbox.qa.support.AssessmentData;
import com.unbox.qa.support.Ui;
import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

public final class CartPage {
    private static final By QUANTITY_INPUT_OR_SELECT = By.cssSelector("input:not([type='hidden']), select");
    private static final By QUANTITY_SELECT = By.tagName("select");
    private static final By QUANTITY_DROPDOWN_LABEL = By.xpath(".//*[starts-with(normalize-space(.), 'Qty:')"
            + " and not(*[starts-with(normalize-space(.), 'Qty:')])]");
    private static final By REMOVE_ACTION = textIgnoringCase("remove");
    private static final By CANCEL_ACTION = textIgnoringCase("cancel");
    private static final By REMOVE_ITEM_HEADING = textIgnoringCase("remove item");
    private static final By REMOVAL_DIALOG = By.cssSelector("[role='dialog'], dialog");
    private static final By SIGNED_OUT_CART_HEADING = Ui.text(AssessmentData.EMPTY_CART_HEADING);
    private static final By SIGNED_IN_EMPTY_CART_HEADING = Ui.text("Your cart is empty!");
    private static final By LOGIN_ACTION = Ui.text("Login");
    private static final By LOGIN_TO_PROCEED = Ui.text("Login to Proceed");
    private static final By TOTAL_AMOUNT_LABEL = Ui.text("Total Amount");
    private static final By PLATFORM_FEE_LABEL = Ui.text("Platform Fee");
    private static final By PROTECT_PROMISE_FEE_LABEL = Ui.text("Protect Promise Fee");
    private static final By RUPEE_AMOUNT = By.xpath(".//*[starts-with(normalize-space(.), '\u20B9')]");
    private static final Pattern QUANTITY_LABEL_PATTERN = Pattern.compile("(?i)^Qty\\s*:\\s*(\\d+)$");

    private final WebDriver driver;
    private final Ui ui;

    public CartPage(WebDriver driver, Ui ui) {
        this.driver = driver;
        this.ui = ui;
    }

    public boolean isOpen() {
        return ui.await("Cart route after Add to cart", () -> isCartUrl(driver.getCurrentUrl()));
    }

    static boolean isCartUrl(String url) {
        String path = URI.create(url).getPath();
        return "/cart".equals(path) || "/viewcart".equals(path);
    }

    public boolean containsProduct(String name) {
        return ui.await("Cart line item for " + name, () -> item(name)).isDisplayed();
    }

    // [QUANTITY_AND_PRICE] Wait for the selected quantity and recalculated total together.
    public CartPrices waitForQuantityAndTotal(String name, String quantity, BigDecimal expectedItems) {
        CartPrices[] lastSeen = new CartPrices[1];
        String[] lastQuantity = new String[1];
        try {
            return ui.await("Quantity " + quantity + " and merchandise total INR " + expectedItems, () -> {
                lastQuantity[0] = currentQuantity(name);
                BigDecimal total = amountBeside(TOTAL_AMOUNT_LABEL);
                BigDecimal platformFee = itemizedFee(PLATFORM_FEE_LABEL);
                BigDecimal protectPromiseFee = itemizedFee(PROTECT_PROMISE_FEE_LABEL);
                if (total == null || platformFee == null || protectPromiseFee == null) {
                    return null;
                }
                lastSeen[0] = new CartPrices(total, platformFee, protectPromiseFee);
                return quantity.equals(lastQuantity[0])
                        && lastSeen[0].itemsTotal().compareTo(expectedItems) == 0 ? lastSeen[0] : null;
            });
        } catch (TimeoutException timeout) {
            throw new TimeoutException(
                    "Expected " + name + " quantity " + quantity + " and merchandise total INR " + expectedItems
                            + "; last observed quantity: " + lastQuantity[0] + ", prices: " + lastSeen[0], timeout);
        }
    }

    public void selectQuantity(String name, String target) {
        By quantityControl = ui.await("Visible quantity control for " + name, () -> {
            WebElement line = item(name);
            for (By locator : new By[] {QUANTITY_SELECT, QUANTITY_DROPDOWN_LABEL}) {
                if (control(line, locator) != null) {
                    return locator;
                }
            }
            return null;
        });
        if (quantityControl.equals(QUANTITY_SELECT)) {
            ui.await("Enabled quantity selection " + target, () -> {
                WebElement current = control(item(name), QUANTITY_SELECT);
                if (current == null || !current.isEnabled()) {
                    return false;
                }
                Select select = new Select(current);
                boolean enabledOptionFound = false;
                for (WebElement option : select.getOptions()) {
                    if (option.isEnabled() && target.equals(Ui.textOf(option))) {
                        enabledOptionFound = true;
                        break;
                    }
                }
                if (!enabledOptionFound) {
                    return false;
                }
                select.selectByVisibleText(target);
                return true;
            });
        } else {
            ui.click("Open quantity dropdown for " + name, () -> control(item(name), QUANTITY_DROPDOWN_LABEL));
            By option = Ui.text(target);
            By menuOption = By.xpath(".//*[@role='option' or @role='menuitem'][normalize-space(.)="
                    + Ui.literal(target) + "]");
            ui.click("Select quantity " + target, () -> {
                WebElement currentLine = item(name);
                WebElement localOption = control(currentLine, option);
                return localOption != null ? localOption : ui.visible(menuOption);
            });
        }
    }

    // [REMOVE_ITEM] Flipkart can remove the item directly or ask for confirmation.
    public void requestRemoval(String name) {
        ui.click("Clickable Remove for " + name, () -> control(item(name), REMOVE_ACTION));
    }

    public boolean removalNeedsConfirmation() {
        return ui.await("Removal confirmation or empty-cart heading", () -> {
            if (dialog() != null) {
                return RemovalOutcome.CONFIRM;
            }
            return ui.visible(SIGNED_OUT_CART_HEADING) != null ? RemovalOutcome.EMPTY : null;
        }) == RemovalOutcome.CONFIRM;
    }

    public void confirmRemoval() {
        ui.click("Clickable Remove in the confirmation", () -> control(dialog(), REMOVE_ACTION));
    }

    public String removalNotice(String name, Pattern expected) {
        String contents = "contains(normalize-space(.), " + Ui.literal(name) + ")"
                + " and contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ',"
                + " 'abcdefghijklmnopqrstuvwxyz'), 'from your cart')";
        By notice = By.xpath(".//*[not(self::script or self::style) and " + contents + " and not(*[" + contents + "])]");
        return ui.await("Removal notice for " + name, () -> {
            for (WebElement element : driver.findElements(notice)) {
                if (element.isDisplayed()) {
                    for (String line : element.getText().split("\\R")) {
                        String text = AssessmentData.normalize(line);
                        if (expected.matcher(text).matches()) {
                            return text;
                        }
                    }
                }
            }
            return null;
        });
    }

    public boolean removalCompleted(String name) {
        return ui.await("Removed cart item and confirmation are no longer visible",
                () -> ui.visible(Ui.text(name), REMOVE_ITEM_HEADING) == null && dialog() == null);
    }

    public boolean showsText(String message) {
        return ui.await("Visible cart text: " + message, () -> ui.visible(Ui.text(message))).isDisplayed();
    }

    // [CART_SIGN_IN] Use the Login control in the empty-cart panel, not the header.
    public URI openEmptyCartLogin() {
        URI cartUrl = URI.create(driver.getCurrentUrl());
        ui.click("Login button inside the empty cart", this::emptyCartLogin);
        return cartUrl.resolve(cartUrl.getPath());
    }

    public void waitForCartAfterSignIn(URI cartUrl) {
        if (!isCartUrl(driver.getCurrentUrl())) {
            driver.navigate().to(cartUrl.toString());
        }
        ui.await("Signed-in cart showing a price summary or an empty cart", () ->
                isCartUrl(driver.getCurrentUrl()) && !hasSignedOutControls() && hasLoadedContents());
    }

    boolean hasSignedOutControls() {
        return ui.visible(SIGNED_OUT_CART_HEADING, LOGIN_TO_PROCEED, LOGIN_ACTION) != null;
    }

    boolean hasLoadedContents() {
        return ui.visible(TOTAL_AMOUNT_LABEL, SIGNED_IN_EMPTY_CART_HEADING) != null;
    }

    private WebElement emptyCartLogin() {
        WebElement heading = ui.visible(SIGNED_OUT_CART_HEADING);
        if (heading == null || !isCartUrl(driver.getCurrentUrl())) {
            return null;
        }
        for (WebElement scope : Ui.ancestors(heading)) {
            List<WebElement> candidates = new ArrayList<>();
            for (WebElement candidate : scope.findElements(LOGIN_ACTION)) {
                if (candidate.isDisplayed()) {
                    candidates.add(candidate);
                }
            }
            if (!candidates.isEmpty()) {
                return candidates.size() == 1 ? candidates.getFirst() : null;
            }
        }
        return null;
    }

    private String currentQuantity(String name) {
        WebElement line = item(name);
        WebElement label = control(line, QUANTITY_DROPDOWN_LABEL);
        if (label != null) {
            var match = QUANTITY_LABEL_PATTERN.matcher(Ui.textOf(label));
            return match.matches() ? match.group(1) : null;
        }
        WebElement input = control(line, QUANTITY_INPUT_OR_SELECT);
        if (input == null) {
            return null;
        }
        return "select".equals(input.getTagName()) ? Ui.textOf(new Select(input).getFirstSelectedOption())
                : input.getDomProperty("value");
    }

    private WebElement item(String name) {
        for (WebElement title : driver.findElements(Ui.text(name))) {
            if (title.isDisplayed()) {
                for (WebElement scope : Ui.ancestors(title)) {
                    if (Ui.firstVisible(scope, QUANTITY_DROPDOWN_LABEL, QUANTITY_INPUT_OR_SELECT) != null
                            && Ui.firstVisible(scope, REMOVE_ACTION) != null) {
                        return scope;
                    }
                }
            }
        }
        return null;
    }

    private BigDecimal itemizedFee(By locator) {
        WebElement label = ui.visible(locator);
        return label == null ? BigDecimal.ZERO : amountBeside(label);
    }

    private BigDecimal amountBeside(By locator) {
        WebElement label = ui.visible(locator);
        if (label == null) {
            return null;
        }
        return amountBeside(label);
    }

    private BigDecimal amountBeside(WebElement label) {
        for (WebElement scope : Ui.ancestors(label)) {
            List<String> amounts = new ArrayList<>();
            for (WebElement element : scope.findElements(RUPEE_AMOUNT)) {
                if (element.isDisplayed()) {
                    String text = Ui.textOf(element);
                    if (AssessmentData.isPrice(text) && !amounts.contains(text)) {
                        amounts.add(text);
                    }
                }
            }
            if (amounts.size() == 1) {
                return AssessmentData.price(amounts.getFirst());
            }
            if (amounts.size() > 1) {
                return null;
            }
        }
        return null;
    }

    private WebElement dialog() {
        for (WebElement scope : driver.findElements(REMOVAL_DIALOG)) {
            if (isRemovalDialog(scope)) {
                return scope;
            }
        }
        WebElement heading = ui.visible(REMOVE_ITEM_HEADING);
        if (heading != null) {
            for (WebElement scope : Ui.ancestors(heading)) {
                if (isRemovalDialog(scope)) {
                    return scope;
                }
            }
        }
        return null;
    }

    private static boolean isRemovalDialog(WebElement scope) {
        return scope.isDisplayed() && Ui.firstVisible(scope, CANCEL_ACTION) != null
                && Ui.firstVisible(scope, REMOVE_ACTION) != null;
    }

    private static WebElement control(WebElement scope, By action) {
        return scope == null ? null : Ui.firstVisible(scope, action);
    }

    private static By textIgnoringCase(String label) {
        String sameText = "translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz')="
                + Ui.literal(label);
        return By.xpath(".//*[not(self::script or self::style) and " + sameText + " and not(*[" + sameText + "])]");
    }

    public static final class CartPrices {
        private final BigDecimal total;
        private final BigDecimal platformFee;
        private final BigDecimal protectPromiseFee;

        public CartPrices(BigDecimal total, BigDecimal platformFee, BigDecimal protectPromiseFee) {
            this.total = total;
            this.platformFee = platformFee;
            this.protectPromiseFee = protectPromiseFee;
        }

        public BigDecimal total() {
            return total;
        }

        public BigDecimal platformFee() {
            return platformFee;
        }

        public BigDecimal itemsTotal() {
            return total.subtract(platformFee).subtract(protectPromiseFee);
        }

        public BigDecimal protectPromiseFee() {
            return protectPromiseFee;
        }

        @Override
        public String toString() {
            return "CartPrices[total=" + total + ", platformFee=" + platformFee
                    + ", protectPromiseFee=" + protectPromiseFee + "]";
        }
    }

    private enum RemovalOutcome {
        CONFIRM,
        EMPTY
    }
}
