package uasams.reports;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Locale;

// filtering, sorting, export and the timestamp all live here.
// no Swing in this class so we can unit test it without opening the window
public class ReportEngine {

    public static final String CSV_HEADER = "AppID,LastName,FirstName,ScholarshipID,SubmittedDate,Status";

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MM/dd/yyyy");
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a", Locale.US);

    private ArrayList<Application> allApplications;

    public ReportEngine(ArrayList<Application> allApplications) {
        this.allApplications = allApplications;
    }

    // the full list, no filters
    public ArrayList<Application> getAllApplications() {
        return allApplications;
    }

    // REQ 8.5.3
    // "All" or blank = don't filter. returns a new list so the original isn't touched
    public ArrayList<Application> filterByStatus(ArrayList<Application> list, String status) {
        ArrayList<Application> filteredList = new ArrayList<Application>();
        boolean noFilter = status == null || status.trim().isEmpty() || status.equalsIgnoreCase("All");

        for (int i = 0; i < list.size(); i++) {
            Application application = list.get(i);
            if (noFilter || application.getStatus().equalsIgnoreCase(status.trim())) {
                filteredList.add(application);
            }
        }
        return filteredList;
    }

    // REQ 8.5.2
    // start and end are both inclusive, blank means no limit on that side.
    // call getDateError first, this throws if it gets a bad date
    public ArrayList<Application> filterByDateRange(ArrayList<Application> list, String start, String end) {
        LocalDate startDate = parseLimit(start);
        LocalDate endDate = parseLimit(end);
        ArrayList<Application> filteredList = new ArrayList<Application>();

        for (int i = 0; i < list.size(); i++) {
            Application application = list.get(i);
            LocalDate submitted = parseDate(application.getSubmittedDate());
            if (submitted == null) {
                System.out.println("Skipping record with bad date: " + application.toCsvLine());
            } else if (isInRange(submitted, startDate, endDate)) {
                filteredList.add(application);
            }
        }
        return filteredList;
    }

    // REQ 8.5.10
    // exact match but ignores case and extra spaces, so s-201 finds S-201. blank = no filter
    public ArrayList<Application> filterByScholarshipId(ArrayList<Application> list, String id) {
        ArrayList<Application> filteredList = new ArrayList<Application>();
        boolean noFilter = id == null || id.trim().isEmpty();

        for (int i = 0; i < list.size(); i++) {
            Application application = list.get(i);
            if (noFilter || application.getScholarshipId().equalsIgnoreCase(id.trim())) {
                filteredList.add(application);
            }
        }
        return filteredList;
    }

    // REQ 8.5.5
    // last name A-Z, first name if they match. selection sort on purpose so we can
    // walk through it at the ATR
    public ArrayList<Application> sortByLastName(ArrayList<Application> list) {
        ArrayList<Application> sortedList = new ArrayList<Application>(list);

        for (int i = 0; i < sortedList.size() - 1; i++) {
            int smallestIndex = i;
            for (int j = i + 1; j < sortedList.size(); j++) {
                if (compareNames(sortedList.get(j), sortedList.get(smallestIndex)) < 0) {
                    smallestIndex = j;
                }
            }
            // move the smallest one into spot i
            Application temp = sortedList.get(i);
            sortedList.set(i, sortedList.get(smallestIndex));
            sortedList.set(smallestIndex, temp);
        }
        return sortedList;
    }

    // all the filters ANDed together, then sorted
    public ArrayList<Application> generateReport(String status, String start, String end, String scholarshipId) {
        ArrayList<Application> reportList = filterByStatus(allApplications, status);
        reportList = filterByDateRange(reportList, start, end);
        reportList = filterByScholarshipId(reportList, scholarshipId);
        return sortByLastName(reportList);
    }

    // REQ 8.5.1
    // header first, then one line per record. no count or timestamp lines in the file
    public void exportToCsv(ArrayList<Application> list, File file) throws IOException {
        FileWriter writer = new FileWriter(file);
        try {
            writer.write(CSV_HEADER + "\n");
            for (int i = 0; i < list.size(); i++) {
                writer.write(list.get(i).toCsvLine() + "\n");
            }
        } finally {
            writer.close();
        }
    }

    // REQ 8.5.7
    // e.g. "Generated: 09/10/2026 02:15 PM"
    public String getTimestamp() {
        return "Generated: " + LocalDateTime.now().format(TIMESTAMP_FORMAT);
    }

    // true only for a real MM/dd/yyyy date (blank counts as invalid)
    public boolean isValidDate(String text) {
        return parseDate(text) != null;
    }

    // REQ 8.5.2, REQ 8.6.2
    // checks both date fields. returns the text for the red label, or "" if they're fine
    public String getDateError(String start, String end) {
        boolean startBlank = start == null || start.trim().isEmpty();
        boolean endBlank = end == null || end.trim().isEmpty();

        if (!startBlank && !isValidDate(start)) {
            return "Invalid Start Date. Use MM/dd/yyyy.";
        }
        if (!endBlank && !isValidDate(end)) {
            return "Invalid End Date. Use MM/dd/yyyy.";
        }
        if (!startBlank && !endBlank && parseDate(start).isAfter(parseDate(end))) {
            return "Start Date must be on or before End Date.";
        }
        return "";
    }

    // null if it isn't a real date
    private LocalDate parseDate(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        String trimmed = text.trim();
        try {
            LocalDate date = LocalDate.parse(trimmed, DATE_FORMAT);
            // LocalDate quietly turns 02/30 into 02/28, so format it back and compare to catch that
            if (!date.format(DATE_FORMAT).equals(trimmed)) {
                return null;
            }
            return date;
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // blank = no limit (null). anything else has to be a valid date or we throw
    private LocalDate parseLimit(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        LocalDate date = parseDate(text);
        if (date == null) {
            throw new IllegalArgumentException("Invalid date: " + text);
        }
        return date;
    }

    // a null start or end means that side is open
    private boolean isInRange(LocalDate date, LocalDate startDate, LocalDate endDate) {
        if (startDate != null && date.isBefore(startDate)) {
            return false;
        }
        if (endDate != null && date.isAfter(endDate)) {
            return false;
        }
        return true;
    }

    // for the sort: last name, then first name to break ties, case doesn't matter
    private int compareNames(Application first, Application second) {
        int result = first.getLastName().compareToIgnoreCase(second.getLastName());
        if (result == 0) {
            result = first.getFirstName().compareToIgnoreCase(second.getFirstName());
        }
        return result;
    }
}
