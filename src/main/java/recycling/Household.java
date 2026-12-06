package recycling;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class Household {
    public static final Set<String> CATEGORIES = Set.of("PLASTIC", "GLASS", "PAPER", "ORGANIC");
    private final String id;
    private final String address;
    private final Zone zone;
    private final Set<String> bins = new LinkedHashSet<>();
    private final Map<String, Double> estimates = new LinkedHashMap<>();
    private Truck truck;

    Household(String id, String address, Zone zone, Set<String> bins) {
        this.id = Zone.text(id, "Household ID");
        this.address = Zone.text(address, "Address");
        if (zone == null || bins == null) {
            throw new IllegalArgumentException("A household needs a zone and a set of bins.");
        }
        this.zone = zone;
        for (String bin : bins) this.bins.add(category(bin));
    }

    public String getId() { return id; }
    public String getAddress() { return address; }
    public Zone getZone() { return zone; }
    public Set<String> getBins() { return Set.copyOf(bins); }
    public Truck getTruck() { return truck; }
    public boolean hasBin(String category) { return bins.contains(category(category)); }

    public void declareWaste(String category, double weightKg) {
        String key = category(category);
        if (!bins.contains(key)) throw new IllegalArgumentException("No bin for category: " + key);
        if (!Double.isFinite(weightKg) || weightKg <= 0) {
            throw new IllegalArgumentException("Estimated weight must be finite and greater than zero.");
        }

        double total = weightKg;
        for (Map.Entry<String, Double> estimate : estimates.entrySet()) {
            if (!estimate.getKey().equals(key)) total += estimate.getValue();
        }
        if (!Double.isFinite(total)) throw new IllegalArgumentException("Estimated load is too large.");
        estimates.put(key, weightKg);
    }

    public void clearDeclaration(String category) { estimates.remove(category(category)); }

    public Map<String, Double> getEstimates() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(estimates));
    }

    public double getExpectedWeightKg() {
        double total = 0;
        for (double weight : estimates.values()) total += weight;
        return total;
    }

    void assignTruck(Truck truck) { this.truck = truck; }

    static String category(String value) {
        String normalized = Zone.text(value, "Category").toUpperCase(Locale.ROOT);
        if (!CATEGORIES.contains(normalized)) {
            throw new IllegalArgumentException("Unknown category: " + value);
        }
        return normalized;
    }
}
