package recycling;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class Truck {
    private final String id;
    private final Zone zone;
    private final List<Household> route = new ArrayList<>();

    private LocalDate scheduledDate;

    public void schedule(LocalDate date) {
        if (date == null) throw new IllegalArgumentException("Route date is required.");
        scheduledDate = date;
    }

    public LocalDate getScheduledDate() { return scheduledDate; }

    Truck(String id, Zone zone) {
        this.id = Zone.text(id, "Truck ID");
        if (zone == null) throw new IllegalArgumentException("Zone is required.");
        this.zone = zone;
    }

    public String getId() { return id; }
    public Zone getZone() { return zone; }
    public List<Household> getRoute() { return List.copyOf(route); }

    public void addStop(Household household) {
        if (household == null || household.getZone() != zone
                || !zone.getHouseholds().contains(household)) {
            throw new IllegalArgumentException("The household must belong to the truck zone.");
        }
        if (household.getTruck() != null) {
            throw new IllegalArgumentException("The household already has an active route.");
        }
        route.add(household);
        household.assignTruck(this);
    }

    public boolean removeStop(Household household) {
        if (!route.remove(household)) return false;
        household.assignTruck(null);
        return true;
    }

    public void clearRoute() {
        for (Household household : route) household.assignTruck(null);
        route.clear();
    }

    public double expectedLoad() {
        double total = 0;
        for (Household household : route) total += household.getExpectedWeightKg();
        if (!Double.isFinite(total)) throw new IllegalStateException("Estimated load is too large.");
        return total;
    }
}
