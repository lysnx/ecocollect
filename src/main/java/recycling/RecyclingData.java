package recycling;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RecyclingData {
    private final Map<String, Zone> zones = new LinkedHashMap<>();
    private final Map<String, Household> households = new LinkedHashMap<>();
    private final Map<String, Truck> trucks = new LinkedHashMap<>();
    private final Map<String, RecyclingCenter> centers = new LinkedHashMap<>();
    private final Map<String, PickupEntry> pickups = new LinkedHashMap<>();

    public Zone addZone(String id, String name) {
        Zone zone = new Zone(id, name);
        addUnique(zones, zone.getId(), zone);
        return zone;
    }

    public Household addHousehold(String id, String address, String zoneId, Set<String> bins) {
        Zone zone = getZone(zoneId);
        Household household = new Household(id, address, zone, bins);
        addUnique(households, household.getId(), household);
        zone.addHousehold(household);
        return household;
    }

    public Truck addTruck(String id, String zoneId) {
        Truck truck = new Truck(id, getZone(zoneId));
        addUnique(trucks, truck.getId(), truck);
        return truck;
    }

    public RecyclingCenter addCenter(String id, String name) {
        RecyclingCenter center = new RecyclingCenter(id, name);
        addUnique(centers, center.getId(), center);
        return center;
    }

    public PickupEntry addPickup(Pickup pickup, String householdId, String agentId,
                                 String category, LocalDate date, String centerId) {
        if (!(pickup instanceof SortedPickup) && !(pickup instanceof ResidualPickup)) {
            throw new IllegalArgumentException("Unknown pickup type.");
        }
        if (date == null) throw new IllegalArgumentException("Date is required.");
        Household household = getHousehold(householdId);
        RecyclingCenter center = centerId == null ? null : getCenter(centerId);
        PickupEntry entry = new PickupEntry(pickup, household,
                Zone.text(agentId, "Agent"), Household.category(category), date, center);
        addUnique(pickups, pickup.getId(), entry);
        return entry;
    }

    public Zone getZone(String id) { return find(zones, id); }
    public Household getHousehold(String id) { return find(households, id); }
    public Truck getTruck(String id) { return find(trucks, id); }
    public RecyclingCenter getCenter(String id) { return find(centers, id); }
    public PickupEntry getPickup(String id) { return find(pickups, id); }
    public List<Zone> getZones() { return List.copyOf(zones.values()); }
    public List<Household> getHouseholds() { return List.copyOf(households.values()); }
    public List<Truck> getTrucks() { return List.copyOf(trucks.values()); }
    public List<RecyclingCenter> getCenters() { return List.copyOf(centers.values()); }
    public List<PickupEntry> getPickups() { return List.copyOf(pickups.values()); }

    private static <T> void addUnique(Map<String, T> values, String id, T value) {
        if (values.containsKey(id)) throw new IllegalArgumentException("Duplicate ID: " + id);
        values.put(id, value);
    }

    private static <T> T find(Map<String, T> values, String id) {
        T value = values.get(Zone.text(id, "ID"));
        if (value == null) throw new IllegalArgumentException("Unknown ID: " + id);
        return value;
    }

    public static final class PickupEntry {
        private final Pickup pickup;
        private final Household household;
        private final String agentId;
        private final String category;
        private final LocalDate date;
        private final RecyclingCenter center;

        private PickupEntry(Pickup pickup, Household household, String agentId,
                            String category, LocalDate date, RecyclingCenter center) {
            this.pickup = pickup;
            this.household = household;
            this.agentId = agentId;
            this.category = category;
            this.date = date;
            this.center = center;
        }

        public Pickup getPickup() { return pickup; }
        public Household getHousehold() { return household; }
        public String getAgentId() { return agentId; }
        public String getCategory() { return category; }
        public LocalDate getDate() { return date; }
        public RecyclingCenter getCenter() { return center; }
        public boolean isSorted() { return pickup instanceof SortedPickup; }
    }
}
