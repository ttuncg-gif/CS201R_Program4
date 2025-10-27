/**
 * Media.java
 * Media base class used by Main.java
 *
 * Fields:
 * - type: 'M' (movie), 'B' (book), 'S' (song)
 * - title, keyName, genre: Strings
 * - rating, length, yearReleased: ints
 *
 * Simple getters/setters, default + parameterized constructor.
 */

public class Media {
    private char type;
    private String title;
    private String keyName;
    private int rating;
    private String genre;
    private int length;
    private int yearReleased;

    // Default constructor
    public Media() {
        this.type = 'U';
        this.title = "";
        this.keyName = "";
        this.rating = 0;
        this.genre = "";
        this.length = 0;
        this.yearReleased = 0;
    }

    // Parameterized constructor
    public Media(char type, String title, String keyName, int rating, String genre, int length, int yearReleased) {
        this.type = type;
        this.title = title;
        this.keyName = keyName;
        this.rating = rating;
        this.genre = genre;
        this.length = length;
        this.yearReleased = yearReleased;
    }

    // Getters
    public char getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getKeyName() {
        return keyName;
    }

    public int getRating() {
        return rating;
    }

    public String getGenre() {
        return genre;
    }

    public int getLength() {
        return length;
    }

    public int getYearReleased() {
        return yearReleased;
    }

    // Setters
    public void setType(char type) {
        this.type = type;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setKeyName(String keyName) {
        this.keyName = keyName;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public void setGenre(String genre) {
        this.genre = genre;
    }

    public void setLength(int length) {
        this.length = length;
    }

    public void setYearReleased(int yearReleased) {
        this.yearReleased = yearReleased;
    }

    // Human-friendly output for reports
    @Override
    public String toString() {
        // Example row:
        // M Title (max 30) | KeyName (max 20) | R:10 | Genre (max 15) | Len | Year
        return String.format("%-1s  %-30s %-20s %3s  %-15s %5s  %4s",
                String.valueOf(type),
                truncate(title, 30),
                truncate(keyName, 20),
                (rating <= 0 ? "-" : String.valueOf(rating)),
                truncate(genre, 15),
                (length <= 0 ? "-" : String.valueOf(length)),
                (yearReleased <= 0 ? "-" : String.valueOf(yearReleased)));
    }

    private String truncate(String s, int max) {
        if (s == null)
            return "";
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
