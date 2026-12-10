package savethewatt.model;

import savethewatt.exception.InvalidInputException;

/** Represents a validated room name and ID used to group household appliances. */
public class Room {
    private final String id, name;
    /** Initializes the Room object from its supplied values. */
    public Room(String id, String name) throws InvalidInputException {
        if (id == null || id.isBlank() || name == null || name.isBlank() || name.length() > 100
                || name.contains("|") || name.contains("\r") || name.contains("\n"))
            throw new InvalidInputException("Room name must contain 1–100 characters without a pipe or newline.");
        this.id = id; this.name = name.trim();
    }
    /** Returns the stored id value. */
    public String getId() { return id; }
    /** Returns the stored name value. */
    public String getName() { return name; }
}
