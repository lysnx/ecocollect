package recycling;

import java.time.YearMonth;
import java.util.List;

public record MonthlyReport(Zone zone, YearMonth month, double totalKg, double sortedKg,
                            double totalPoints, List<Score> topRecyclers) {
    public record Score(Household household, double points) {}

    public MonthlyReport {
        topRecyclers = List.copyOf(topRecyclers);
    }

    public double sortingRate() {
        return totalKg == 0 ? 0 : 100 * (sortedKg / totalKg);
    }
}
