package recycling;

public final class PickupSmokeTest {
    private PickupSmokeTest() {}

    public static void main(String[] args) {
        Pickup sorted = new SortedPickup(" P-001 ", 4);
        Pickup residual = new ResidualPickup("P-002", 1);
        require("P-001".equals(sorted.getId()), "trim pickup ID");
        require(sorted.getWeightKg() == 4, "keep sorted weight");
        require(residual.getWeightKg() == 1, "keep residual weight");
        require(sorted.rewardPoints() == 8, "4 sorted kg earn 8 points");
        require(residual.rewardPoints() == 0, "1 residual kg earns 0 points");
        rejects(() -> new SortedPickup(null, 1), "null ID");
        rejects(() -> new ResidualPickup("  ", 1), "blank ID");
        rejects(() -> new SortedPickup("P-003", 0), "zero weight");
        rejects(() -> new ResidualPickup("P-004", -1), "negative weight");
        rejects(() -> new SortedPickup("P-005", Double.NaN), "NaN weight");
        rejects(() -> new ResidualPickup("P-006", Double.POSITIVE_INFINITY), "infinite weight");
        System.out.println("PickupSmokeTest: 11 checks passed.");
    }

    private static void require(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError(name);
        }
    }

    private static void rejects(Runnable action, String name) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Accepted invalid input: " + name);
    }
}
