package com.unbox.qa.pages;

import com.unbox.qa.support.AssessmentData;
import com.unbox.qa.support.Ui;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public final class SearchResultsPage {
    private static final By RESULTS_SUMMARY = By.xpath(".//*[starts-with(normalize-space(.), 'Showing ')"
            + " and contains(normalize-space(.), ' results for ')"
            + " and not(*[starts-with(normalize-space(.), 'Showing ') and contains(normalize-space(.), ' results for ')])]");
    private static final By PRODUCT_LINK = By.cssSelector("a[href*='/p/']");
    private static final By PRODUCT_CARD = By.cssSelector("div[data-id]:has(a[href*='/p/'])");
    // Flipkart renders different generated classes for some listing layouts.
    private static final By PRODUCT_CARD_BY_LAYOUT_CLASS = By.cssSelector(":is(.tUxRFH, ._2kHMtA):has(a[href*='/p/'])");
    private static final By PRODUCT_TITLE_BY_LAYOUT_CLASS = By.cssSelector(".RG5Slk, .KzDlHZ, ._4rR01T");
    private static final By SELLING_PRICE_BY_LAYOUT_CLASS = By.cssSelector(".hZ3P6w.DeU9vF, .Nx9bqj, ._30jeq3");
    private static final List<By> PRODUCT_CARD_LOCATORS = List.of(PRODUCT_CARD, PRODUCT_CARD_BY_LAYOUT_CLASS);
    private static final By COMPARE_CHECKBOX = By.cssSelector("input[type='checkbox'], [role='checkbox']");
    private static final By COMPARE_LABEL = Ui.text("Add to Compare");
    private static final String COMPARE_TEXT =
            "translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz')";
    private static final By COMPARE_TRAY_ACTION = By.xpath(
            ".//*[not(self::script or self::style) and starts-with(" + COMPARE_TEXT + ", 'compare')"
                    + " and not(*[starts-with(" + COMPARE_TEXT + ", 'compare')])]");
    private static final By CLICKABLE_COMPARE_ACTION = By.xpath(
            "./ancestor-or-self::*[self::button or self::a or @role='button'][1]");
    private static final By COMPARE_LINK = By.xpath("./ancestor::a[starts-with(@href, '/mobile/compare?')][1]");
    private static final By COMPARE_BADGES = By.xpath("./div/span");

    private final WebDriver driver;
    private final Ui ui;

    public SearchResultsPage(WebDriver driver, Ui ui) {
        this.driver = driver;
        this.ui = ui;
    }

    public String searchSummary(String keyword) {
        // A different count may be real, so report the observed summary instead of hiding it behind a timeout.
        return ui.await("Search summary for " + keyword, () -> {
            for (WebElement element : driver.findElements(RESULTS_SUMMARY)) {
                if (element.isDisplayed()) {
                    String text = Ui.textOf(element);
                    if (text.endsWith("\"" + keyword + "\"") || text.endsWith("\u201c" + keyword + "\u201d")) {
                        return text;
                    }
                }
            }
            return null;
        });
    }

    public boolean isCompared(int row) {
        return checked(ui.await("Compare checkbox on result " + row, () -> checkbox(row)));
    }

    // [COMPARE_SELECTION] Find the checkbox within the requested product card.
    public void selectForComparison(int row) {
        ui.click("Clickable Compare control on result " + row, () -> {
            WebElement card = card(row);
            WebElement checkbox = checkboxIn(card);
            if (card == null || checkbox == null || !checkbox.isEnabled()) {
                return null;
            }
            WebElement label = Ui.firstVisible(card, COMPARE_LABEL);
            WebElement control = label != null ? label : checkbox;
            if (!control.isDisplayed()) {
                return null;
            }
            return centerForClick(control);
        });
    }

    public boolean waitForCompared(int row) {
        return ui.await("Selected checkbox on result " + row, () -> {
            WebElement checkbox = checkbox(row);
            return checkbox != null && checked(checkbox);
        });
    }

    public String productName(int row) {
        return ui.await("Visible product title on result " + row, () -> {
            ResultTitle result = title(card(row));
            return result == null ? null : Ui.textOf(result.title());
        });
    }

    public boolean trayContains(String... names) {
        return ui.await("Compare tray contains " + String.join(" and ", names), () -> trayAction(names) != null);
    }

    private WebElement trayAction(String... names) {
        Pattern compactCount = Pattern.compile("(?i)^compare\\s*" + names.length + "$");
        for (WebElement action : driver.findElements(COMPARE_TRAY_ACTION)) {
            if (!action.isDisplayed()) {
                continue;
            }
            String label = Ui.textOf(action);
            if (compactCount.matcher(label).matches()) {
                return action;
            }
            if (!label.equalsIgnoreCase("Compare")) {
                continue;
            }
            WebElement link = Ui.firstVisible(action, COMPARE_LINK);
            if (link != null && hasRenderedCompareCount(link, names.length)) {
                return link;
            }
            for (WebElement scope : Ui.ancestors(action)) {
                if (!scope.findElements(COMPARE_LABEL).isEmpty()) {
                    break;
                }
                if (compactCount.matcher(Ui.textOf(scope)).matches()) {
                    return action;
                }
                boolean allNamesVisible = true;
                for (String name : names) {
                    if (Ui.firstVisible(scope, Ui.text(name),
                            By.xpath(".//img[@alt=" + Ui.literal(name) + "]")) == null) {
                        allNamesVisible = false;
                        break;
                    }
                }
                if (allNamesVisible) {
                    return action;
                }
            }
        }
        return null;
    }

    private boolean hasRenderedCompareCount(WebElement link, int expectedCount) {
        String count = null;
        for (WebElement badge : link.findElements(COMPARE_BADGES)) {
            // Flipkart leaves the previous digit in the DOM with a scaleY(0) transform.
            boolean hasRenderedHeight = Boolean.TRUE.equals(((JavascriptExecutor) driver)
                    .executeScript("return arguments[0].getBoundingClientRect().height > 0;", badge));
            if (hasRenderedHeight && badge.isDisplayed()) {
                if (count != null) {
                    return false;
                }
                count = Ui.textOf(badge);
            }
        }
        return Integer.toString(expectedCount).equals(count);
    }

    // [COMPARE_NAVIGATION] The comparison may open in the current tab or a new one.
    public String openComparison(String... names) {
        String searchTab = driver.getWindowHandle();
        var initialTabs = driver.getWindowHandles();
        ui.click("Open comparison for " + String.join(" and ", names), () -> {
            WebElement label = trayAction(names);
            if (label == null) {
                return null;
            }
            var controls = label.findElements(CLICKABLE_COMPARE_ACTION);
            return controls.isEmpty() ? label : controls.getFirst();
        });
        ui.await("Flipkart comparison page", () -> {
            for (String tab : driver.getWindowHandles()) {
                if (tab.equals(searchTab) || !initialTabs.contains(tab)) {
                    driver.switchTo().window(tab);
                    ui.checkForBlock();
                    if (ComparisonPage.isVisible(driver)) {
                        return true;
                    }
                }
            }
            return false;
        });
        return searchTab;
    }

    public void returnFromComparison(String searchTab, String keyword, int row, String expectedName) {
        if (searchTab.equals(driver.getWindowHandle())) {
            driver.navigate().back();
        } else {
            driver.close();
            driver.switchTo().window(searchTab);
        }
        searchSummary(keyword);
        ui.await("Original product returns at result " + row + ": " + expectedName, () -> {
            ResultTitle result = title(card(row));
            return result != null && expectedName.equals(Ui.textOf(result.title()));
        });
    }

    public ListedProduct openProduct(int row) {
        Listing listing = ui.await("Product link and selling price on result " + row, () -> {
            WebElement card = card(row);
            ResultTitle title = title(card);
            if (title == null) {
                return null;
            }
            WebElement price = Ui.firstVisible(card, SELLING_PRICE_BY_LAYOUT_CLASS);
            if (price == null || !AssessmentData.isPrice(price.getText())) {
                return null;
            }
            return new Listing(new ListedProduct(Ui.textOf(title.title()),
                    AssessmentData.price(price.getText())), URI.create(title.link().getDomProperty("href")));
        });
        String source = driver.getWindowHandle();
        var initialTabs = driver.getWindowHandles();
        ui.click("Clickable title for result " + row + ": " + listing.product().name(), () -> {
            ResultTitle result = title(card(row));
            return result != null && listing.destination().toString().equals(result.link().getDomProperty("href"))
                    && listing.product().name().equals(Ui.textOf(result.title())) ? centerForClick(result.title()) : null;
        });
        ui.await("Product page at " + listing.destination().getPath(), () -> {
            for (String tab : driver.getWindowHandles()) {
                if (!tab.equals(source) && initialTabs.contains(tab)) {
                    continue;
                }
                driver.switchTo().window(tab);
                ui.checkForBlock();
                URI current = URI.create(driver.getCurrentUrl());
                if (Objects.equals(current.getHost(), listing.destination().getHost())
                        && Objects.equals(current.getPath(), listing.destination().getPath())) {
                    return true;
                }
            }
            return false;
        });
        return listing.product();
    }

    private WebElement card(int row) {
        // The PDF numbers results from 1; List indexes start at 0.
        for (By layout : PRODUCT_CARD_LOCATORS) {
            int visibleRow = 0;
            for (WebElement card : driver.findElements(layout)) {
                if (card.isDisplayed() && ++visibleRow == row) {
                    return card;
                }
            }
        }
        return null;
    }

    private WebElement checkbox(int row) {
        return checkboxIn(card(row));
    }

    private WebElement centerForClick(WebElement control) {
        // Keep the click target clear of Flipkart's sticky navigation.
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", control);
        return control;
    }

    private static WebElement checkboxIn(WebElement card) {
        if (card == null) {
            return null;
        }
        List<WebElement> checkboxes = card.findElements(COMPARE_CHECKBOX);
        return checkboxes.isEmpty() ? null : checkboxes.getFirst();
    }

    private static boolean checked(WebElement checkbox) {
        return checkbox.isSelected() || "true".equals(checkbox.getDomAttribute("aria-checked"));
    }

    private static ResultTitle title(WebElement card) {
        if (card == null) {
            return null;
        }
        var links = card.findElements(PRODUCT_LINK);
        for (WebElement link : links) {
            WebElement title = Ui.firstVisible(link, PRODUCT_TITLE_BY_LAYOUT_CLASS);
            if (title != null && !Ui.textOf(title).isEmpty()) {
                return new ResultTitle(link, title);
            }
        }
        for (WebElement link : links) {
            if (link.isDisplayed() && link.findElements(By.tagName("div")).isEmpty() && !Ui.textOf(link).isEmpty()) {
                return new ResultTitle(link, link);
            }
        }
        return null;
    }

    public static final class ListedProduct {
        private final String name;
        private final BigDecimal price;

        public ListedProduct(String name, BigDecimal price) {
            this.name = name;
            this.price = price;
        }

        public String name() {
            return name;
        }

        public BigDecimal price() {
            return price;
        }
    }

    private static final class ResultTitle {
        private final WebElement link;
        private final WebElement title;

        private ResultTitle(WebElement link, WebElement title) {
            this.link = link;
            this.title = title;
        }

        private WebElement link() {
            return link;
        }

        private WebElement title() {
            return title;
        }
    }

    private static final class Listing {
        private final ListedProduct product;
        private final URI destination;

        private Listing(ListedProduct product, URI destination) {
            this.product = product;
            this.destination = destination;
        }

        private ListedProduct product() {
            return product;
        }

        private URI destination() {
            return destination;
        }
    }
}
