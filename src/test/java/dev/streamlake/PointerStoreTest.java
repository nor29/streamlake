package dev.streamlake;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class PointerStoreTest {

    // A brand new Postgres, only for this test class
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    Connection connection;
    PointerStore store;

    // Runs before every test: a fresh table with one row, at version 1
    @BeforeEach
    void setUp() throws SQLException {
        connection = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        try (Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS table_pointer");
            statement.execute("""
                    CREATE TABLE table_pointer (
                        table_name        TEXT PRIMARY KEY,
                        metadata_location TEXT NOT NULL,
                        version           BIGINT NOT NULL
                    )
                    """);
            statement.execute("INSERT INTO table_pointer VALUES ('events', 's3://lake/v1.json', 1)");
        }
        store = new PointerStore(connection);
    }

    // Runs after every test: hang up
    @AfterEach
    void tearDown() throws SQLException {
        connection.close();
    }

    @Test
    void readsThePointerFromPostgres() throws SQLException {
        assertEquals(new TablePointer("events", "s3://lake/v1.json", 1), store.read("events"));
    }

    @Test
    void twoWritersBothKeepTheirWork() throws SQLException {
        // Both read version 1
        TablePointer yours = store.read("events");
        TablePointer friends = store.read("events");

        // You save first, so you win
        assertTrue(store.compareAndSet(yours, yours.next("s3://lake/yours.json")));

        // Your friend's card is old, so the save is refused
        assertFalse(store.compareAndSet(friends, friends.next("s3://lake/friends.json")));

        // Your work is still there
        assertEquals("s3://lake/yours.json", store.read("events").metadataLocation());

        // Your friend reads again and retries
        TablePointer fresh = store.read("events");
        assertTrue(store.compareAndSet(fresh, fresh.next("s3://lake/both.json")));

        // Two successful saves after version 1 give version 3
        assertEquals(3, store.read("events").version());
    }
}