package com.unbox.qa.pages;

import com.unbox.qa.support.Ui;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public final class ComparisonPage {
    private static final By DIFFERENCES = Ui.text("Show only differences");
    private final Ui ui;

    public ComparisonPage(Ui ui) {
        this.ui = ui;
    }

    public boolean showsProducts(String... names) {
        return ui.await("Visible comparison entries for " + String.join(" and ", names), () -> {
            if (ui.visible(Ui.text(names.length + " items")) == null) {
                return false;
            }
            for (String name : names) {
                By image = By.xpath(".//img[@alt=" + Ui.literal(name) + "]");
                if (ui.visible(Ui.text(name), image) == null) {
                    return false;
                }
            }
            return true;
        });
    }

    static boolean isVisible(WebDriver driver) {
        return Ui.firstVisible(driver, DIFFERENCES) != null;
    }
}
