import java.io.*;
import java.util.*;

/**
 * Main.java
 *
 * Reads mediaList.txt and mediaCommands.txt from working directory.
 * Produces report.txt (command outputs) and error.txt (validation errors).
 * 
 * Records that don't meet validation are written to error.txt.
 */

public class Main {
    private static final String DATA_FILE = "mediaList.txt";
    private static final String COMMAND_FILE = "mediaCommands.txt";
    private static final String REPORT_FILE = "report.txt";
    private static final String ERROR_FILE = "error.txt";

    private ArrayList<Media> library = new ArrayList<>();
    private PrintWriter reportWriter;
    private PrintWriter errorWriter;

    public static void main(String[] args) {
        Main app = new Main();
        app.run();
    }

    private void run() {
        try (PrintWriter rpt = new PrintWriter(new FileWriter(REPORT_FILE));
                PrintWriter err = new PrintWriter(new FileWriter(ERROR_FILE))) {

            this.reportWriter = rpt;
            this.errorWriter = err;

            // Read input file
            readDataFile(DATA_FILE);

            // Print initial totals to report (as assignment expects)
            printTotals("Initial:");

            // Execute commands
            readCommandFile(COMMAND_FILE);

            // After commands run, print final totals
            printTotals("Final:");

            System.out.println("Done. See " + REPORT_FILE + " and " + ERROR_FILE);
        } catch (IOException e) {
            System.err.println("Unable to open output files: " + e.getMessage());
        }
    }

    /*
     * ------------------------------
     * Reading data file (mediaList.txt)
     * Expected CSV format (basic):
     * type,title,keyName,rating,genre,length,year,...
     * Additional trailing fields ignored.
     * ------------------------------
     */
    private void readDataFile(String filename) {
        File f = new File(filename);
        if (!f.exists()) {
            errorWriter.println("Data file not found: " + filename);
            return;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty())
                    continue;

                // split into tokens (simple CSV split by comma)
                String[] parts = line.split(",", -1); // keep empties
                // Minimal expected: 7 tokens (type,title,keyName,rating,genre,length,year)
                if (parts.length < 7) {
                    errorWriter.println("Invalid data (too few fields): " + line);
                    continue;
                }

                String typeStr = parts[0].trim();
                if (typeStr.length() == 0) {
                    errorWriter.println("Missing type: " + line);
                    continue;
                }
                char type = Character.toUpperCase(typeStr.charAt(0));
                String title = parts[1].trim();
                String keyName = parts[2].trim();
                String ratingStr = parts[3].trim();
                String genre = parts[4].trim();
                String lengthStr = parts[5].trim();
                String yearStr = parts[6].trim();

                // Validate type
                if (!(type == 'M' || type == 'B' || type == 'S')) {
                    errorWriter.println("Invalid type (" + typeStr + "): " + line);
                    continue;
                }

                // Parse numeric fields
                Integer rating = parseIntegerSafe(ratingStr);
                Integer length = parseIntegerSafe(lengthStr);
                Integer year = parseIntegerSafe(yearStr);

                // Check numeric parse success
                if (rating == null) {
                    errorWriter.println("Non-integer rating: " + line);
                    continue;
                }
                if (length == null) {
                    errorWriter.println("Non-integer length: " + line);
                    continue;
                }
                if (year == null) {
                    errorWriter.println("Non-integer year: " + line);
                    continue;
                }

                // Check ranges
                if (rating <= 0 || rating > 10) {
                    errorWriter.println("Invalid rating value: " + line);
                    continue;
                }
                if (length <= 0) {
                    errorWriter.println("Invalid length value: " + line);
                    continue;
                }
                if (year < 1920 || year > 2024) {
                    errorWriter.println("Invalid year value: " + line);
                    continue;
                }

                // All good: add to library
                Media m = new Media(type, title, keyName, rating, genre, length, year);
                library.add(m);
            }
        } catch (IOException e) {
            errorWriter.println("Error reading data file: " + e.getMessage());
        }
    }

    /*
     * ------------------------------
     * Read commands and process them
     * Commands in mediaCommands.txt:
     * - Single-letter: A, M, B, S, T, Q
     * - Filters: A,integer or M,integer etc.
     * - Genre: A,string or M,string
     * - New entry:
     * N,type,title,keyName, rating, genre, length, year,...
     * Invalid commands should be logged to error file.
     * ------------------------------
     */
    private void readCommandFile(String filename) {
        File f = new File(filename);
        if (!f.exists()) {
            errorWriter.println("Command file not found: " + filename);
            return;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty())
                    continue;

                // Write a small separator to report for readability
                reportWriter.println("----- Command: " + line + " -----");

                String[] parts = line.split(",", -1);
                String cmd = parts[0].trim().toUpperCase();

                switch (cmd) {
                    case "A":
                        if (parts.length == 1) {
                            printAll();
                        } else if (parts.length == 2) {
                            // either rating filter (integer) or genre (string)
                            String arg = parts[1].trim();
                            Integer r = parseIntegerSafe(arg);
                            if (r != null) {
                                // rating filter
                                if (!validRatingArg(r)) {
                                    errorWriter.println("Error in rating provided: " + line);
                                } else {
                                    printAllWithRating(r);
                                }
                            } else {
                                // genre filter
                                printAllWithGenre(arg);
                            }
                        } else {
                            errorWriter.println("Invalid A command format: " + line);
                        }
                        break;

                    case "M":
                    case "B":
                    case "S":
                        handleTypeCommand(cmd.charAt(0), parts, line);
                        break;

                    case "T":
                        printTotals("Current:");
                        break;

                    case "N":
                        // Create new content
                        handleNewCommand(parts, line);
                        break;

                    case "Q":
                        reportWriter.println("End of commands (Q).");
                        return;

                    default:
                        // invalid commands (K, L, F, etc.)
                        errorWriter.println("Invalid command: " + line);
                        reportWriter.println("Invalid command encountered (see error file).");
                        break;
                }

                reportWriter.println(); // blank line for readability
            }
        } catch (IOException e) {
            errorWriter.println("Error reading command file: " + e.getMessage());
        }
    }

    // Handle M,B,S commands and their variants
    private void handleTypeCommand(char type, String[] parts, String originalLine) {
        if (parts.length == 1) {
            // Print items of that type
            printType(type);
        } else if (parts.length == 2) {
            String arg = parts[1].trim();
            Integer r = parseIntegerSafe(arg);
            if (r != null) {
                // rating filter
                if (!validRatingArg(r)) {
                    errorWriter.println("Error in rating provided: " + originalLine);
                    reportWriter.println("Invalid rating provided. (See error file)");
                } else {
                    printTypeWithRating(type, r);
                }
            } else {
                // genre filter
                printTypeWithGenre(type, arg);
            }
        } else {
            errorWriter.println("Invalid command format: " + originalLine);
        }
    }

    // Handle 'N' command to add new media
    private void handleNewCommand(String[] parts, String originalLine) {
        // Expected: N,Type,Title,KeyName,Rating,Genre,Length,Year,...
        if (parts.length < 8) {
            errorWriter.println("Invalid N command (too few fields): " + originalLine);
            reportWriter.println("Add failed (see error file).");
            return;
        }

        String typeStr = parts[1].trim();
        if (typeStr.length() == 0) {
            errorWriter.println("Missing type in N command: " + originalLine);
            reportWriter.println("Add failed (see error file).");
            return;
        }
        char type = Character.toUpperCase(typeStr.charAt(0));
        String title = parts[2].trim();
        String keyName = parts[3].trim();
        String ratingStr = parts[4].trim();
        String genre = parts[5].trim();
        String lengthStr = parts[6].trim();
        String yearStr = parts[7].trim();

        if (!(type == 'M' || type == 'B' || type == 'S')) {
            errorWriter.println("Invalid type in N command: " + originalLine);
            reportWriter.println("Add failed (see error file).");
            return;
        }

        Integer rating = parseIntegerSafe(ratingStr);
        Integer length = parseIntegerSafe(lengthStr);
        Integer year = parseIntegerSafe(yearStr);

        if (rating == null) {
            errorWriter.println("Error in rating provided: " + originalLine);
            reportWriter.println("Add failed (see error file).");
            return;
        }
        if (length == null) {
            errorWriter.println("Error in length provided: " + originalLine);
            reportWriter.println("Add failed (see error file).");
            return;
        }
        if (year == null) {
            errorWriter.println("Error in year provided: " + originalLine);
            reportWriter.println("Add failed (see error file).");
            return;
        }

        if (rating <= 0 || rating > 10) {
            errorWriter.println("Error in rating provided: " + originalLine);
            reportWriter.println("Add failed (see error file).");
            return;
        }
        if (length <= 0) {
            errorWriter.println("Error in length provided: " + originalLine);
            reportWriter.println("Add failed (see error file).");
            return;
        }
        if (year < 1920 || year > 2024) {
            errorWriter.println("Error in year provided: " + originalLine);
            reportWriter.println("Add failed (see error file).");
            return;
        }

        // All checks passed: add to library
        Media m = new Media(type, title, keyName, rating, genre, length, year);
        library.add(m);
        reportWriter.println("Added new media: " + m.getTitle() + " (" + type + ")");
    }

    /*
     * ------------------------------
     * Printing helpers
     * ------------------------------
     */

    private void printAll() {
        reportWriter.println(center("ALL MEDIA", 80));
        printHeader();
        if (library.isEmpty()) {
            reportWriter.println("No media in library.");
            return;
        }
        for (Media m : library) {
            reportWriter.println(m.toString());
        }
    }

    private void printAllWithRating(int rating) {
        reportWriter.println(center("ALL MEDIA - Rating >= " + rating, 80));
        printHeader();
        boolean found = false;
        for (Media m : library) {
            if (m.getRating() >= rating) {
                reportWriter.println(m.toString());
                found = true;
            }
        }
        if (!found) {
            reportWriter.println("No items found with rating >= " + rating + ".");
        }
    }

    private void printAllWithGenre(String genre) {
        reportWriter.println(center("ALL MEDIA - Genre = " + genre, 80));
        printHeader();
        boolean found = false;
        for (Media m : library) {
            if (m.getGenre() != null && m.getGenre().equalsIgnoreCase(genre)) {
                reportWriter.println(m.toString());
                found = true;
            }
        }
        if (!found) {
            reportWriter.println("No items found with genre = " + genre + ".");
        }
    }

    private void printType(char type) {
        reportWriter.println(center(typeName(type) + " LIST", 80));
        printHeader();
        boolean found = false;
        for (Media m : library) {
            if (m.getType() == type) {
                reportWriter.println(m.toString());
                found = true;
            }
        }
        if (!found) {
            reportWriter.println("No " + typeName(type) + " found.");
        }
    }

    private void printTypeWithRating(char type, int rating) {
        reportWriter.println(center(typeName(type) + " - Rating >= " + rating, 80));
        printHeader();
        boolean found = false;
        for (Media m : library) {
            if (m.getType() == type && m.getRating() >= rating) {
                reportWriter.println(m.toString());
                found = true;
            }
        }
        if (!found) {
            reportWriter.println("No " + typeName(type) + " found with rating >= " + rating + ".");
        }
    }

    private void printTypeWithGenre(char type, String genre) {
        reportWriter.println(center(typeName(type) + " - Genre = " + genre, 80));
        printHeader();
        boolean found = false;
        for (Media m : library) {
            if (m.getType() == type && m.getGenre() != null && m.getGenre().equalsIgnoreCase(genre)) {
                reportWriter.println(m.toString());
                found = true;
            }
        }
        if (!found) {
            reportWriter.println("No " + typeName(type) + " found with genre = " + genre + ".");
        }
    }

    private void printHeader() {
        reportWriter.printf("%-3s %-30s %-20s %-4s %-15s %5s %6s%n",
                "T", "Title", "KeyName", "R", "Genre", "Len", "Year");
        reportWriter.println("--------------------------------------------------------------------------------");
    }

    private void printTotals(String label) {
        long movies = library.stream().filter(m -> m.getType() == 'M').count();
        long books = library.stream().filter(m -> m.getType() == 'B').count();
        long songs = library.stream().filter(m -> m.getType() == 'S').count();
        long total = movies + books + songs;

        reportWriter.println(label);
        reportWriter.println();
        reportWriter.println("YOUR MEDIA LIBRARY");
        reportWriter.printf("%-22s %5d%n", "Movies", movies);
        reportWriter.printf("%-22s %5d%n", "Books", books);
        reportWriter.printf("%-22s %5d%n", "Songs", songs);
        reportWriter.printf("%-22s %5d%n", "TOTAL:", total);
        reportWriter.println();
    }

    /*
     * ------------------------------
     * Utilities
     * ------------------------------
     */
    private Integer parseIntegerSafe(String s) {
        if (s == null)
            return null;
        s = s.trim();
        if (s.isEmpty())
            return null;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean validRatingArg(int r) {
        return r >= 1 && r <= 10;
    }

    private String typeName(char c) {
        switch (c) {
            case 'M':
                return "Movies";
            case 'B':
                return "Books";
            case 'S':
                return "Songs";
            default:
                return "Unknown";
        }
    }

    private String center(String s, int width) {
        if (s == null)
            return "";
        if (s.length() >= width)
            return s;
        int left = (width - s.length()) / 2;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < left; i++)
            sb.append(' ');
        sb.append(s);
        return sb.toString();
    }
}
