package dev.streamlake;

// The card: three values that never change
// Record declaration
public record TablePointer(String tableName, String metadataLocation, long version) {

    // Runs every time a card is created, and rejects bad cards
    // Compact constructor
    public TablePointer {
        if (tableName.isBlank()) {
            throw new IllegalArgumentException("tableName must not be blank");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be at least 1");
        }
    }

    // Method
    // Writes a new card: same table, new location, version + 1
    public TablePointer next(String newLocation) {
        return new TablePointer(tableName, newLocation, version + 1);
    }
}