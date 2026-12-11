# Framework Walkthrough

## A short introduction

I put together a Selenium test for a simple Flipkart shopping journey. It searches for phones, compares two products, adds one to the cart, changes the quantity, and removes it again.

## How the project is set up

- **The test script** describes the shopping journey from start to finish.
- **The page files** keep the actions for each part of Flipkart together, such as search, product details, and cart.
- **The shared browser setup** starts Chrome or Edge, waits for pages to respond, and saves screenshots when useful.
- **The test report** records which checks passed or where the run stopped.

This layout keeps the main test easy to follow while putting page-specific details in one place.

## What the test does

1. Opens Flipkart and closes the login pop-up if it appears.
2. Searches for "mobile" and checks that the results look right.
3. Selects phones 10 and 11 and opens the comparison page.
4. Opens phone 10 and adds it to the cart.
5. Checks the cart at quantities 1 and 2.
6. Removes the phone and checks that the cart is empty.

The detailed checks are in [What the Test Checks](./Scenario-Coverage.md).

## Running it

You need Java 21 or later, Maven 3.9 or later, and Chrome or Edge. From the project folder, run:

```powershell
mvn.cmd verify
```

This runs the live test against Flipkart, so the site and browser need to be available. Reports and screenshots are saved under `target/`.



"I kept the test steps in one readable flow and put the browser actions for each page in separate files. That makes it easier to see what the test is checking and easier to update a page action when the website changes."
