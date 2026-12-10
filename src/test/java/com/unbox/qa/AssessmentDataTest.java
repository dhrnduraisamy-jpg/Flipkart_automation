package com.unbox.qa;

import com.unbox.qa.support.AssessmentData;
import org.testng.annotations.Test;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertThrows;
import static org.testng.Assert.assertTrue;

public final class AssessmentDataTest {
    @Test
    public void searchSummaryAcceptsLiveTotalsButChecksRangeAndKeyword() {
        assertTrue(AssessmentData.isValidSearchSummary(
                "Showing 1 \u2013 24 of 8,253 results for \u201cmobile\u201d"));
        assertTrue(AssessmentData.isValidSearchSummary("Showing 1 - 24 of 24 results for \"mobile\""));
        assertFalse(AssessmentData.isValidSearchSummary("Showing 1 - 24 of 23 results for \"mobile\""));
        assertFalse(AssessmentData.isValidSearchSummary("Showing 1 - 24 of 82,53 results for \"mobile\""));
        assertFalse(AssessmentData.isValidSearchSummary("Showing 2 - 24 of 8,253 results for \"mobile\""));
        assertFalse(AssessmentData.isValidSearchSummary("Showing 1 - 24 of 8,253 results for \"tablet\""));
    }

    @Test
    public void priceComparesWholeAmountsAndAllowsDisplayFormatting() {
        var listPrice = AssessmentData.price("\u20b91,23,456");
        assertEquals(listPrice.compareTo(AssessmentData.price("\u20b9\u00a0123456.00")), 0);
        assertNotEquals(listPrice.compareTo(AssessmentData.price("\u20b99123456")), 0);
        assertThrows(IllegalArgumentException.class, () -> AssessmentData.price("\u20b9123 + \u20b9456"));
    }

    @Test
    public void removalNoticeMatchesTheActualProductNotAnotherVariant() {
        var expected = AssessmentData.removalNotice("Phone+ (128 GB)");
        assertTrue(expected.matcher("'Phone+ (128 GB)' removed from your cart").matches());
        assertFalse(expected.matcher("'Phone+ (128 GB)Pro' removed from your cart").matches());
        assertFalse(expected.matcher("'Phone+ (64 GB)' removed from your cart").matches());
    }
}
