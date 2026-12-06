package recycling;

public final class RecyclingCenter {
    private final String id;
    private final String name;

    public RecyclingCenter(String id, String name) {
        this.id = Zone.text(id, "Center ID");
        this.name = Zone.text(name, "Center name");
    }

    public String getId() { return id; }
    public String getName() { return name; }
}
