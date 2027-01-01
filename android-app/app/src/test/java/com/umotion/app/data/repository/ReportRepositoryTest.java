package com.umotion.app.data.repository;

import static org.junit.Assert.assertEquals;

import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.model.ReportConfirmation;

import org.junit.Test;

import java.util.Arrays;

/** FR-17: a cleared report no longer blocks its route. */
public class ReportRepositoryTest {

    @Test
    public void withoutCleared_keepsReportsNobodyClearedLast() {
        HazardReport unanswered = report(null);
        HazardReport stillThere = report("STILL_THERE");
        HazardReport cleared = report("CLEARED");

        assertEquals(Arrays.asList(unanswered, stillThere),
                ReportRepository.withoutCleared(Arrays.asList(unanswered, cleared, stillThere)));
    }

    private static HazardReport report(String latestStatus) {
        HazardReport report = new HazardReport();
        if (latestStatus != null) {
            report.latestConfirmation = new ReportConfirmation();
            report.latestConfirmation.status = latestStatus;
        }
        return report;
    }
}
