// The folder-style name this class lives under
package dev.streamlake;

// The open phone line to Postgres
import java.sql.Connection;
// A SQL form with blanks (?) to fill in
import java.sql.PreparedStatement;
// The rows that Postgres sends back
import java.sql.ResultSet;
// The error Java throws when the database fails
import java.sql.SQLException;

// The librarian: this class reads and moves the table pointer
public class PointerStore {

    // The line to Postgres. private: only this class uses it. final: it is set once
    private final Connection connection;

    // Constructor: whoever creates the store hands it an open connection
    public PointerStore(Connection connection) {
        // Copy the input into the field. Both now point to the same connection
        this.connection = connection;
    }

    // Returns the current pointer for one table
    public TablePointer read(String tableName) throws SQLException {
        // The question, with one blank for the table name
        String sql = "SELECT table_name, metadata_location, version FROM table_pointer WHERE table_name = ?";

        // Prepare the form. Java closes it for us when this block ends
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            // Fill blank 1. Blanks count from 1, not 0
            statement.setString(1, tableName);

            // Ask the question. Java closes the answer for us too
            try (ResultSet row = statement.executeQuery()) {
                // Move to the first row. false means there is no row
                if (!row.next()) {
                    // Stop here with a clear message
                    throw new IllegalArgumentException("No table named " + tableName);
                }
                // Copy the three columns into a new card and return it
                return new TablePointer(
                        row.getString("table_name"),
                        row.getString("metadata_location"),
                        row.getLong("version"));
            }
        }
    }

    // Saves next only if the row is still at the version in expected.
    // true: saved. false: refused, so read again and retry
    public boolean compareAndSet(TablePointer expected, TablePointer next) throws SQLException {
        // "AND version = ?" is the safety check. It runs inside the update itself
        String sql = "UPDATE table_pointer SET metadata_location = ?, version = ? WHERE table_name = ? AND version = ?";

        // Prepare the form. Java closes it for us when this block ends
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            // Blank 1: the new location
            statement.setString(1, next.metadataLocation());
            // Blank 2: the new version
            statement.setLong(2, next.version());
            // Blank 3: which table to change
            statement.setString(3, expected.tableName());
            // Blank 4: the old version we read earlier
            statement.setLong(4, expected.version());

            // Send the update. Postgres answers with how many rows changed
            int rowsChanged = statement.executeUpdate();
            // 1 row changed: we won. 0 rows changed: someone saved before us
            return rowsChanged == 1;
        }
    }
}
