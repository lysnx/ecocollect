package recycling;

import java.util.ArrayList;
import java.util.List;

public final class Zone {
    private final String id;
    private final String name;
    private final List<Household> households = new ArrayList<>();

    public Zone(String id, String name) {
        this.id = text(id, "Zone ID");
        this.name = text(name, "Zone name");
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public List<Household> getHouseholds() { return List.copyOf(households); }

    void addHousehold(Household household) {
        if (household.getZone() != this || households.contains(household)) {
            throw new IllegalArgumentException("The household does not belong to this zone.");
        }
        households.add(household);
    }

    static String text(String value, String field) {
        if (value == null || value.isBlank() || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException(field + " is required and must fit on one line.");
        }
        return value.strip();
    }
}
