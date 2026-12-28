package dev.streamlake;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class PointerStoreTest {

    // A brand new Postgres, only for this test class
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Test
    void readsThePointerFromPostgres() throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             Statement statement = connection.createStatement()) {

            // Arrange: create the table and add one row
            statement.execute("""
                    CREATE TABLE table_pointer (
                        table_name        TEXT PRIMARY KEY,
                        metadata_location TEXT NOT NULL,
                        version           BIGINT NOT NULL
                    )
                    """);
            statement.execute("INSERT INTO table_pointer VALUES ('events', 's3://lake/v1.json', 1)");

            // Act: run our real code
            TablePointer pointer = new PointerStore(connection).read("events");

            // Assert: is it what we expect?
            assertEquals(new TablePointer("events", "s3://lake/v1.json", 1), pointer);
        }
    }
}