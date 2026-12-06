package recycling;

public final class ResidualPickup extends Pickup {
    public ResidualPickup(String id, double weightKg) {
        super(id, weightKg);
    }

    @Override
    public double rewardPoints() {
        return 0.0;
    }
}
