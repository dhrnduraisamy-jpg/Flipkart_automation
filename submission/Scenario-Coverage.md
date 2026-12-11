# What the Test Checks

This is a quick summary of the Flipkart shopping journey covered by the script.

1. **Open Flipkart:** The home page is ready. If a login pop-up appears, close it.
2. **Search for phones:** Search for "mobile" and check the results summary.
3. **Compare two phones:** Select results 10 and 11, then check that both appear in the comparison.
4. **Open a product:** Open result 10 and confirm it is the product selected from search.
5. **Add to cart:** Check that the selected product appears in the cart.
6. **Change quantity:** Check the price at quantity 1, then change it to 2 and check the updated amount.
7. **Remove the product:** Remove it from the cart and check that the empty-cart message appears.

The script can also pause for a person to sign in with an OTP, if that option is enabled. This is optional; the person enters the OTP in the browser.

## Evidence

The test saves screenshots at selected points and when a check fails. A screenshot from a failed run helps explain where it stopped; it does not mean the whole journey passed. See [Handoff Notes](./Handoff-Notes.md) for the status of the latest saved run.
