package dev.streamlake;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class PointerStore {

    private final Connection connection;

    // Whoever creates the store hands it an open connection
    public PointerStore(Connection connection) {
        this.connection = connection;
    }

    public TablePointer read(String tableName) throws SQLException {
        String sql = "SELECT table_name, metadata_location, version FROM table_pointer WHERE table_name = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableName);

            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    throw new IllegalArgumentException("No table named " + tableName);
                }
                return new TablePointer(
                        row.getString("table_name"),
                        row.getString("metadata_location"),
                        row.getLong("version"));
            }
        }
    }
}
