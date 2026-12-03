package uasams.reports;

// one row from the applications csv
public class Application {

    private String appId;
    private String lastName;
    private String firstName;
    private String scholarshipId;
    private String submittedDate;   // kept as text (MM/dd/yyyy), ReportEngine parses it when filtering
    private String status;

    public Application(String appId, String lastName, String firstName,
                       String scholarshipId, String submittedDate, String status) {
        this.appId = appId;
        this.lastName = lastName;
        this.firstName = firstName;
        this.scholarshipId = scholarshipId;
        this.submittedDate = submittedDate;
        this.status = status;
    }

    // getters
    public String getAppId() {
        return appId;
    }

    public String getLastName() {
        return lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getScholarshipId() {
        return scholarshipId;
    }

    public String getSubmittedDate() {
        return submittedDate;
    }

    public String getStatus() {
        return status;
    }

    // same column order as the csv header, export uses this
    public String toCsvLine() {
        return appId + "," + lastName + "," + firstName + ","
                + scholarshipId + "," + submittedDate + "," + status;
    }

    // mostly for printing while debugging
    @Override
    public String toString() {
        return toCsvLine();
    }
}
