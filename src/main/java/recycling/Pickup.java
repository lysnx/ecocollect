package recycling;

public abstract class Pickup {
    private final String id;
    private final double weightKg;

    protected Pickup(String id, double weightKg) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Pickup ID is required.");
        }
        if (!Double.isFinite(weightKg) || weightKg <= 0) {
            throw new IllegalArgumentException("Weight must be finite and greater than zero.");
        }
        this.id = id.strip();
        this.weightKg = weightKg;
    }

    public final String getId() {
        return id;
    }

    public final double getWeightKg() {
        return weightKg;
    }

    public abstract double rewardPoints();
}
