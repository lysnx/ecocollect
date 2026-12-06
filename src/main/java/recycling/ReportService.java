package recycling;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ReportService {
    public MonthlyReport generateReport(Zone zone, YearMonth month, List<RecyclingData.PickupEntry> entries) {
        Map<Household, Double> scores = new LinkedHashMap<>();
        double totalKg = 0;
        double sortedKg = 0;
        double totalPoints = 0;

        for (RecyclingData.PickupEntry entry : entries) {
            Household household = entry.getHousehold();
            if (household.getZone() != zone || !YearMonth.from(entry.getDate()).equals(month)) {
                continue;
            }
            Pickup pickup = entry.getPickup();
            totalKg += pickup.getWeightKg();
            if (entry.isSorted()) {
                sortedKg += pickup.getWeightKg();
            }
            double points = pickup.rewardPoints();
            scores.merge(household, points, Double::sum);
            totalPoints += points;
        }

        List<MonthlyReport.Score> ranking = new ArrayList<>();
        scores.forEach((household, points) -> ranking.add(new MonthlyReport.Score(household, points)));
        ranking.sort(Comparator.comparingDouble(MonthlyReport.Score::points).reversed()
                .thenComparing(score -> score.household().getId()));
        return new MonthlyReport(zone, month, totalKg, sortedKg, totalPoints,
                ranking.subList(0, Math.min(5, ranking.size())));
    }
}
