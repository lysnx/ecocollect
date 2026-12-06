package recycling;

public final class SortedPickup extends Pickup {
    private static final double POINTS_PER_KG = 2.0;

    public SortedPickup(String id, double weightKg) {
        super(id, weightKg);
    }

    @Override
    public double rewardPoints() {
        return getWeightKg() * POINTS_PER_KG;
    }
}
