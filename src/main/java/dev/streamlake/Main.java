package dev.streamlake;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.TimeZone;

public class Main {

    public static void main(String[] args) throws SQLException {
        // Use the world's standard clock, so every machine behaves the same
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        // Where the database is: this laptop, port 5433, database "streamlake"
        String url = "jdbc:postgresql://127.0.0.1:5433/streamlake";
        // The ? is a blank that we fill in below
        String sql = "SELECT table_name, metadata_location, version FROM table_pointer WHERE table_name = ?";

        // Connect, and prepare the question
        try (Connection connection = DriverManager.getConnection(url, "streamlake", "streamlake");
             PreparedStatement statement = connection.prepareStatement(sql)) {

            // Fill blank number 1 with "events"
            statement.setString(1, "events");

            // Ask the question and read the answer
            try (ResultSet row = statement.executeQuery()) {
                if (row.next()) {
                    TablePointer pointer = new TablePointer(
                            row.getString("table_name"),
                            row.getString("metadata_location"),
                            row.getLong("version"));
                    System.out.println(pointer);
                } else {
                    System.out.println("No row found for events");
                }
            }
        }
    }
}