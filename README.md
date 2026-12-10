# Unbox Robotics QA Automation — Java + Selenium

This Maven project automates the one-page **QA Test Automation - Assignment** PDF using Java, Selenium WebDriver, and TestNG. It is independent of the original Playwright project.

## Run on Windows in VS Code

Install a JDK (21 or later), Maven 3.9 or later, VS Code, and Microsoft Edge or Chrome. In VS Code, install the **Extension Pack for Java** for Java navigation and Maven integration. In a PowerShell terminal:

```powershell
Set-Location 'C:\Users\shank\Documents\Flipkart'
code --install-extension vscjava.vscode-java-pack
code .
java -version
mvn.cmd -version
mvn.cmd verify                         # compile and run the offline checks
mvn.cmd -Plive test                    # run live Flipkart in a visible browser
```

If `java` or `mvn.cmd` is not found, adjust these example paths for your installations and run the commands in the same terminal:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
$env:Path = "$env:JAVA_HOME\bin;C:\Tools\apache-maven-3.9.11\bin;$env:Path"
```

[browser.properties](./src/test/resources/browser.properties) defaults to visible Chrome. Add `'-Dbrowser=edge'`, `'-Dheadless=true'`, or `'-DtimeoutSeconds=25'` to override those settings. Selenium Manager normally resolves a local driver. If downloads are blocked, install the official driver matching your browser and provide `'-Dwebdriver.chrome.driver=C:\Tools\chromedriver.exe'` (Edge: `webdriver.edge.driver`). `remoteUrl` is for a Selenium server such as the one in CI.

## How to explain the framework

### Optional manual OTP checkpoint

Run this only in a local headed browser, using a number you control:

```powershell
mvn.cmd -Plive '-Dflipkart.manualLogin=true' test
```

After capturing the signed-out empty cart, Selenium clicks **Login**. Enter your mobile number and use Flipkart's **Request OTP** or **Continue** control, depending on the layout. Enter and submit the OTP directly in Chrome, not in the terminal or chat. Leave the test browser open. Selenium waits up to three minutes for the login page or form to close and the cart to load without signed-out controls. If the account controls appear first, Selenium returns to Cart and waits for it to load. You do not need to open the account menu once the signed-in cart is showing. The test saves `target/screenshots/cart-signed-in-*.png` and TestNG closes the test browser. It does not capture the OTP screen. The signed-in screenshot may contain account or cart details; review it before sharing.

To have Selenium fill the number and request the OTP, run this instead in your local PowerShell terminal:

```powershell
$env:FLIPKART_LOGIN_PHONE = Read-Host 'Enter your 10-digit Flipkart phone number'
try { mvn.cmd -Plive '-Dheadless=false' test }
finally { Remove-Item Env:FLIPKART_LOGIN_PHONE }
```

Do not add `-Dflipkart.manualLogin=true` to this command; that flag makes phone entry manual as well. Selenium attempts to click **Request OTP** or the cart login form's **Continue** button. If it cannot, submit the number in Chrome. Then enter the OTP and click Flipkart's confirmation button yourself. Leave both options off for normal and CI runs.

| Layer | What it does and why |
|---|---|
| [Maven and Surefire](./pom.xml) | Maven pins the Java dependencies and compiles for Java 21. Surefire runs offline assertion checks by default and the real browser journey with `-Plive`. |
| [TestNG setup and teardown](./src/test/java/com/unbox/qa/BrowserTest.java) | `@BeforeMethod` creates one fresh WebDriver session. `@AfterMethod(alwaysRun = true)` captures failure evidence before quitting. Inheritance is used here for the shared lifecycle. |
| [Browser settings](./src/test/java/com/unbox/qa/support/BrowserSettings.java) and [session creation](./src/test/java/com/unbox/qa/support/BrowserSession.java) | Configuration is separate from the scenario. Page objects program against the `WebDriver` interface, so the same journey can use Edge, Chrome, or a remote session. |
| [Page objects](./src/test/java/com/unbox/qa/pages) and [shared waits](./src/test/java/com/unbox/qa/support/Ui.java) | Each page hides its locators and uses `Ui` to wait for specific conditions. The cart waits for a visible quantity control, then for the expected quantity and recalculated total together before capturing evidence. There are no fixed sleeps: `timeoutSeconds` only caps how long Selenium polls before reporting a failure. |
| [Assessment test](./src/test/java/com/unbox/qa/FlipkartAssessmentTest.java) and [test data](./src/test/java/com/unbox/qa/support/AssessmentData.java) | The test reads as the business journey and owns the assertions. Constants hold the PDF's expected messages; a small class carries the selected live title and price. `BigDecimal` compares currency amounts without floating-point rounding. |

## PDF-to-test walkthrough

| Step | What the test verifies |
|---|---|
| Open Flipkart, close the login popup if shown, click global search | [HomePage](./src/test/java/com/unbox/qa/pages/HomePage.java) waits for the search field. If the login popup appears, it clicks the cross and checks that the popup disappears. If the popup is absent, the test logs that and continues to search for `mobile`. An observed popup that cannot be closed still fails the test. |
| Verify results and select the 10th and 11th phones for comparison | [SearchResultsPage](./src/test/java/com/unbox/qa/pages/SearchResultsPage.java) reads the summary. The assertion requires results **1–24** for `mobile` and validates the displayed live total as an integer of at least 24. The PDF's `9,664` is an example, not a fixed expectation. The test checks that the two titles differ, each checkbox starts unchecked and becomes selected, and the first remains selected after selecting the second. It checks the compare tray after each selection. If the compact tray exposes only a count, the test checks `COMPARE 1` then `COMPARE 2` alongside the selected checkboxes. |
| Open Compare, capture evidence, then click the 10th phone and add it to the cart | [ComparisonPage](./src/test/java/com/unbox/qa/pages/ComparisonPage.java) checks that both selected products appear before saving `compare-results-10-and-11-*.png` under `target/screenshots/`. The test returns to the results and opens the same 10th product. [ProductPage](./src/test/java/com/unbox/qa/pages/ProductPage.java) verifies the selected title and the cart button state, and clicks **Go to cart** if Flipkart does not open the cart automatically. |
| Verify cart contents and price at quantities 1 and 2 | [CartPage](./src/test/java/com/unbox/qa/pages/CartPage.java) selects `2` from the `Qty` dropdown. It waits for the displayed quantity and checks that **Total Amount** minus separately itemized **Platform Fee** and **Protect Promise Fee**, when present, equals the 10th result's selling price times the quantity. It captures the updated cart, then removes the item without resetting the quantity. |
| Remove the item and verify the empty cart | The test waits for either **Cancel / Remove** or the empty cart. If a dialog appears, it confirms removal and checks the removal notice. In both layouts it verifies the item is gone and captures **Missing Cart items?** before the optional manual sign-in. The older explanatory sentence is not required. |

For an interview, start with the journey, then trace one action into a page object. For example, [CartPage](./src/test/java/com/unbox/qa/pages/CartPage.java) finds the `Qty:` control within the selected product's row, selects `2`, then waits for both the new quantity and the recalculated total. A click is an input, not proof of success.

The code uses conventional Java names: `PascalCase` for classes, `lowerCamelCase` for methods, and `UPPER_SNAKE_CASE` for locator constants. Search for tags like `[COMPARE_SELECTION]`, `[QUANTITY_AND_PRICE]`, and `[MANUAL_OTP]` to find the relevant page logic. Locators use cues you can explain from the UI or DevTools, such as visible text, field names, and element roles. Generated classes are retained where the existing Flipkart layouts depend on them.

Some product pages show a cart icon instead of an **Add to cart** label. The test uses the icon's distinct SVG markers before and after adding, then opens the cart through the confirmed icon. It does not click the neighboring **Buy now** or **Buy with EMI** controls. If an overlay intercepts **Go to cart**, Selenium uses the storefront's visible **Cart** link instead. The test still verifies that the selected product appears in the cart before checking the quantity and price.

The compact **Compare** link animates its number and can retain the previous digit in the page markup. The test reads the single rendered badge, not the combined link text, so the old digit cannot satisfy or obscure the expected count.

## Reports, live execution, and GitLab CI

- TestNG step logs appear in the terminal and [Surefire reports](./target/surefire-reports/). Surefire writes JUnit-compatible `TEST-*.xml` files for CI and TestNG HTML for humans. The default report directory is reused on each run.
- The run saves PNGs under `target/screenshots/` after verified search, comparison, product detail, cart quantities, removal confirmation, and empty cart. Failures also save a screenshot. If a verification challenge or access denial is detected, the run stops with `ENVIRONMENT BLOCK`. It does not solve, dismiss, or retry the challenge. If an unrecognized screen causes a timeout, inspect the screenshot before classifying it.
- Verification failures are logged and captured as `failed-*.png`. The journey continues when later actions are still safe, and TestNG's `assertAll()` reports the failures at the end instead of marking the run as passed. Required navigation and product identity checks still guard dependent actions.
- [GitLab CI](./.gitlab-ci.yml) builds and runs the offline tests first, then runs the live TestNG suite against a standalone Selenium service with headless Chrome. It retains reports and both comparison and failure screenshots for seven days, even if the test fails. The pipeline has not been exercised on a GitLab runner.
- Previous headed runs verified comparison, product selection, cart totals at quantities 1 and 2, and removal. The manual OTP-to-screenshot flow has not been verified end to end.
