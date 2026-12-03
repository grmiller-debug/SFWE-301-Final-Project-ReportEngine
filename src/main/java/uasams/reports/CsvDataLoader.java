package uasams.reports;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Scanner;

// loads the applications csv into Application objects
public class CsvDataLoader {

    private static final int NUMBER_OF_FIELDS = 6;

    // reads the csv, skips the header and any blank/bad lines.
    // if the file isn't there we print a message and return an empty list
    public static ArrayList<Application> loadApplications(String filePath) {
        ArrayList<Application> applications = new ArrayList<Application>();
        Scanner fileScanner = null;

        try {
            fileScanner = new Scanner(new File(filePath));

            if (fileScanner.hasNextLine()) {
                fileScanner.nextLine();
            }

            int lineNumber = 1;
            while (fileScanner.hasNextLine()) {
                String line = fileScanner.nextLine();
                lineNumber++;

                Application application = parseLine(line);
                if (application != null) {
                    applications.add(application);
                } else if (!line.trim().isEmpty()) {
                    System.out.println("Skipping malformed line " + lineNumber + ": " + line);
                }
            }
        } catch (FileNotFoundException e) {
            System.out.println("Data file not found: " + filePath);
        } finally {
            if (fileScanner != null) {
                fileScanner.close();
            }
        }

        return applications;
    }

    // returns null for a blank line, the wrong number of columns, or an empty value
    private static Application parseLine(String line) {
        if (line.trim().isEmpty()) {
            return null;
        }

        // plain split works since none of our fields have commas in them
        String[] parts = line.split(",");
        if (parts.length != NUMBER_OF_FIELDS) {
            return null;
        }

        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim();
            if (parts[i].isEmpty()) {
                return null;
            }
        }

        return new Application(parts[0], parts[1], parts[2], parts[3], parts[4], parts[5]);
    }
}
