package dev.streamlake;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class TablePointerTest {

    @Test
    void nextMovesToTheNewLocationAndAddsOneToTheVersion() {
        TablePointer current = new TablePointer("events", "s3://lake/v1.json", 1);

        TablePointer next = current.next("s3://lake/v2.json");

        assertEquals(new TablePointer("events", "s3://lake/v2.json", 2), next);
    }

    @Test
    void nextLeavesTheOriginalUnchanged() {
        TablePointer current = new TablePointer("events", "s3://lake/v1.json", 1);

        current.next("s3://lake/v2.json");

        assertEquals(new TablePointer("events", "s3://lake/v1.json", 1), current);
    }

    @Test
    void rejectsABlankTableName() {
        assertThrows(IllegalArgumentException.class,
                () -> new TablePointer(" ", "s3://lake/v1.json", 1));
    }

    @Test
    void rejectsAVersionBelowOne() {
        assertThrows(IllegalArgumentException.class,
                () -> new TablePointer("events", "s3://lake/v1.json", 0));
    }
}