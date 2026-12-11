package com.unbox.qa.pages;

import com.unbox.qa.support.Ui;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.testng.Reporter;

public final class ProductPage {
    private static final String BUTTON_TEXT =
            "translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz')";
    private static final By ADD_TO_CART = button("add to cart");
    private static final By COMPACT_ADD_TO_CART = compactCartControl("AddToCart_a");
    private static final By COMPACT_GO_TO_CART = compactCartControl("AddedToCart_a");
    private static final By GOING_TO_CART = button("going to cart");
    private static final By GO_TO_CART_BUTTON = button("go to cart");
    private static final By GO_TO_CART = By.xpath(".//*[not(self::script or self::style) and "
            + BUTTON_TEXT + "='go to cart' and not(*[" + BUTTON_TEXT + "='go to cart'])]");
    private static final By CART_LINK = By.cssSelector(
            "a[href='/viewcart'], a[href^='/viewcart?'], a[href='/cart'], a[href^='/cart?']");

    private final Ui ui;

    public ProductPage(Ui ui) {
        this.ui = ui;
    }

    public boolean showsProduct(String name) {
        By heading = By.xpath(".//*[self::h1 or @role='heading']//*[normalize-space(.)="
                + Ui.literal(name) + "] | .//*[self::h1 or @role='heading'][normalize-space(.)="
                + Ui.literal(name) + "]");
        int brandSeparator = name.indexOf(' ');
        By breadcrumbName = Ui.text(brandSeparator < 0 ? name : name.substring(brandSeparator + 1));
        // The detail heading can be truncated, while the breadcrumb shows the full model without its brand.
        return ui.await("Product details for " + name, () -> ui.visible(heading, Ui.text(name), breadcrumbName))
                .isDisplayed();
    }

    public void addToCart() {
        ui.click("Clickable Add to cart control",
                () -> ui.visible(ADD_TO_CART, COMPACT_ADD_TO_CART, Ui.text("Add to cart")));
    }

    public boolean waitForGoingToCart() {
        return ui.await("Add to cart changes to Going to cart, Go to cart, or the confirmed cart icon",
                () -> ui.visible(GOING_TO_CART, Ui.text("Going to cart"), Ui.text("Going to cart..."),
                        Ui.text("Going to cart\u2026"), GO_TO_CART, COMPACT_GO_TO_CART)).isDisplayed();
    }

    // [CART_NAVIGATION] Fall back to the header Cart link if an overlay blocks Go to cart.
    public void openCartIfNeeded() {
        ui.await("Automatically opened cart or visible Go to cart control", () -> {
            if (CartPage.isCartUrl(ui.currentUrl())) {
                return true;
            }
            return cartControl() != null;
        });
        if (!CartPage.isCartUrl(ui.currentUrl())) {
            try {
                ui.click("Open cart from the product page", this::cartControl);
            } catch (TimeoutException timeout) {
                if (CartPage.isCartUrl(ui.currentUrl())) {
                    return;
                }
                if (!(timeout.getCause() instanceof ElementClickInterceptedException)) {
                    throw timeout;
                }
                Reporter.log("Product cart control was covered; opening the cart through the visible Cart link.", true);
                ui.click("Open cart using the visible Cart link", () -> ui.visible(CART_LINK));
            }
        }
    }

    private WebElement cartControl() {
        return ui.visible(COMPACT_GO_TO_CART, GO_TO_CART_BUTTON, GO_TO_CART);
    }

    private static By compactCartControl(String iconId) {
        return By.cssSelector("div:has(> div > svg [id='" + iconId + "'])");
    }

    private static By button(String label) {
        return By.xpath(".//*[self::button or @role='button'][" + BUTTON_TEXT + "=" + Ui.literal(label) + "]");
    }
}
