package uasams.reports;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Scanner;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// one test per requirement, all using data/test.csv (7 records)
public class ReportEngineTest {

    private ReportEngine engine;

    // fresh copy of the data for every test
    @BeforeEach
    public void setUp() {
        ArrayList<Application> applications = CsvDataLoader.loadApplications("data/test.csv");
        engine = new ReportEngine(applications);
    }

    // REQ 8.5.1
    // Export writes the header line plus one line per record.
    @Test
    public void testCsvExport_8_5_1() throws IOException {
        ArrayList<Application> report = engine.generateReport("All", "", "", "");
        File tempFile = File.createTempFile("report", ".csv");
        tempFile.deleteOnExit();

        engine.exportToCsv(report, tempFile);

        ArrayList<String> lines = new ArrayList<String>();
        Scanner reader = new Scanner(tempFile);
        while (reader.hasNextLine()) {
            lines.add(reader.nextLine());
        }
        reader.close();

        assertEquals("AppID,LastName,FirstName,ScholarshipID,SubmittedDate,Status", lines.get(0));
        assertEquals(8, lines.size());   // 1 header + 7 records, no count or timestamp lines
        assertEquals("A-1005,Brown,Alex,S-202,09/15/2026,Pending", lines.get(1));
    }

    // REQ 8.5.2
    // Date range is inclusive, blank means no limit, and invalid dates are rejected.
    @Test
    public void testDateFilter_8_5_2() {
        assertEquals(7, engine.generateReport("All", "09/01/2026", "09/30/2026", "").size());
        assertEquals(0, engine.generateReport("All", "10/01/2026", "10/31/2026", "").size());
        assertEquals(4, engine.generateReport("All", "09/10/2026", "09/20/2026", "").size());
        assertEquals(4, engine.generateReport("Pending", "09/01/2026", "09/30/2026", "").size());

        // Blank start or end means no limit on that side
        assertEquals(3, engine.generateReport("All", "09/15/2026", "", "").size());
        assertEquals(2, engine.generateReport("All", "", "09/05/2026", "").size());

        assertTrue(engine.isValidDate("09/10/2026"));
        assertFalse(engine.isValidDate("13/45/2026"));
        assertFalse(engine.isValidDate("abc"));
        assertFalse(engine.isValidDate("02/30/2026"));

        assertEquals("", engine.getDateError("09/01/2026", "09/30/2026"));
        assertEquals("", engine.getDateError("", ""));
        assertFalse(engine.getDateError("13/45/2026", "").isEmpty());
        assertFalse(engine.getDateError("09/30/2026", "09/01/2026").isEmpty());   // start > end
    }

    // REQ 8.5.3
    // Status filter returns the right number of records for each choice.
    @Test
    public void testStatusFilter_8_5_3() {
        ArrayList<Application> all = engine.getAllApplications();
        assertEquals(7, engine.filterByStatus(all, "All").size());
        assertEquals(4, engine.filterByStatus(all, "Pending").size());
        assertEquals(2, engine.filterByStatus(all, "Awarded").size());
        assertEquals(1, engine.filterByStatus(all, "Rejected").size());

        // The original list must not change
        assertEquals(7, engine.getAllApplications().size());
    }

    // REQ 8.5.4
    // The report contains exactly the matching records, so its size is the Total Records count.
    @Test
    public void testRecordCount_8_5_4() {
        assertEquals(7, engine.generateReport("All", "", "", "").size());
        assertEquals(4, engine.generateReport("Pending", "", "", "").size());
        assertEquals(2, engine.generateReport("Awarded", "", "", "").size());
        assertEquals(1, engine.generateReport("Rejected", "", "", "").size());
        assertEquals(0, engine.generateReport("All", "10/01/2026", "10/31/2026", "").size());
    }

    // REQ 8.5.5
    // Report is sorted A to Z by last name.
    @Test
    public void testAlphabeticalSort_8_5_5() {
        ArrayList<Application> report = engine.generateReport("All", "", "", "");
        String[] expected = {"Brown", "Garcia", "Johnson", "Lee", "Nguyen", "Patel", "Smith"};

        assertEquals(expected.length, report.size());
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], report.get(i).getLastName());
        }
    }

    // REQ 8.5.5
    // Same last name (any case) is sorted by first name.
    @Test
    public void testAlphabeticalSortTieBreak_8_5_5() {
        ArrayList<Application> list = new ArrayList<Application>();
        list.add(new Application("A-1", "smith", "Zoe", "S-1", "09/01/2026", "Pending"));
        list.add(new Application("A-2", "Smith", "Adam", "S-1", "09/01/2026", "Pending"));
        list.add(new Application("A-3", "Allen", "Bob", "S-1", "09/01/2026", "Pending"));

        ArrayList<Application> sorted = engine.sortByLastName(list);

        assertEquals("Allen", sorted.get(0).getLastName());
        assertEquals("Adam", sorted.get(1).getFirstName());
        assertEquals("Zoe", sorted.get(2).getFirstName());
    }

    // REQ 8.5.7
    // Timestamp has the format "Generated: MM/dd/yyyy hh:mm AM/PM".
    @Test
    public void testReportTimestamp_8_5_7() {
        String timestamp = engine.getTimestamp();
        assertTrue(timestamp.matches("Generated: \\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2} (AM|PM)"),
                "Bad timestamp: " + timestamp);
    }

    // REQ 8.5.10
    // Scholarship ID search is exact, ignores case and spaces, and works with other filters.
    @Test
    public void testScholarshipIdSearch_8_5_10() {
        ArrayList<Application> report = engine.generateReport("All", "", "", "S-201");
        assertEquals(2, report.size());
        assertEquals("Patel", report.get(0).getLastName());
        assertEquals("Smith", report.get(1).getLastName());

        assertEquals(2, engine.generateReport("All", "", "", "s-201").size());
        assertEquals(2, engine.generateReport("All", "", "", "  S-201  ").size());
        assertEquals(0, engine.generateReport("All", "", "", "S-999").size());

        // Combined with the status filter: only Smith is Pending for S-201
        assertEquals(1, engine.generateReport("Pending", "", "", "S-201").size());
    }
}
