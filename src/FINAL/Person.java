/**
 * Base type for people who interact with the clinic system.
 * Stores the information shared by patients and clinic staff.
 */
public abstract class Person {
    private final String id;
    private final String name;

    protected Person(String id, String name) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID is required.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name is required.");
        }
        this.id = id.trim();
        this.name = name.trim();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
