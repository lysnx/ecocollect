package recycling;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

public final class MonthlyReportTest {
    private static int passed;

    public static void main(String[] args) throws Exception {
        LocalDate date = LocalDate.of(2026, 12, 5);
        RecyclingData data = EcoCollect.plan();
        Truck truck = data.getTruck("T1");
        check(truck.getScheduledDate().equals(date), "scheduled date");
        check(truck.getRoute().equals(List.of(data.getHousehold("H02"), data.getHousehold("H01"))), "stop order");
        check(truck.expectedLoad() == 11, "expected load");
        EcoCollect.recordSamplePickups(data);

        data.addZone("SUD", "South Manouba");
        data.addHousehold("H03", "Stadium Street", "SUD", Set.of("PAPER"));
        data.addPickup(new SortedPickup("P03", 100), "H03", "A01", "PAPER", date, null);
        data.addPickup(new SortedPickup("P04", 50), "H01", "A01", "PAPER", date.minusMonths(1), null);
        MonthlyReport december = report(data, "NORD", date);
        check(december.totalKg() == 10 && december.sortedKg() == 8, "weights for selected month and zone");
        check(december.sortingRate() == 80 && december.totalPoints() == 16, "sorting rate and points");
        check(december.topRecyclers().size() == 2, "households in the zone");
        check(december.topRecyclers().get(0).household().getId().equals("H02"), "monthly winner");
        check(december.topRecyclers().get(1).points() == 0, "exclude earlier points");
        check(report(data, "SUD", date).totalPoints() == 200, "other zone");
        check(report(data, "NORD", date.minusMonths(1)).totalPoints() == 100, "other month");
        MonthlyReport empty = report(data, "NORD", date.plusMonths(1));
        check(empty.sortingRate() == 0 && empty.topRecyclers().isEmpty(), "empty month");

        Path file = Files.createTempFile("ecocollect-test-", ".csv");
        try {
            PickupStore store = new CsvPickupStore();
            store.saveAll(file, data);
            RecyclingData loaded = store.loadAll(file);
            check(loaded.getTruck("T1").getScheduledDate().equals(date), "restore route date");
            MonthlyReport after = report(loaded, "NORD", date);
            check(after.totalKg() == 10 && after.totalPoints() == 16 && after.sortingRate() == 80, "restore monthly totals");
            check(after.topRecyclers().get(0).household() == loaded.getHousehold("H02"), "ranking references restored household");
            try {
                EcoCollect.recordSamplePickups(loaded);
                throw new AssertionError("counted a pickup twice");
            } catch (IllegalArgumentException expected) {
                check(report(loaded, "NORD", date).totalPoints() == 16, "duplicate earns no extra points");
            }
        } finally {
            Files.deleteIfExists(file);
        }

        for (int i = 4; i <= 9; i++) {
            String id = "H0" + i;
            data.addHousehold(id, "Test Street", "NORD", Set.of("GLASS"));
            data.addPickup(new SortedPickup("test" + i, 8), id, "A01", "GLASS", date, null);
        }
        List<MonthlyReport.Score> top = report(data, "NORD", date).topRecyclers();
        check(top.size() == 5, "top five only");
        check(top.get(0).household().getId().equals("H02") && top.get(4).household().getId().equals("H07"), "break ties by household ID");
        System.out.println("MonthlyReportTest: " + passed + " checks passed.");
    }

    private static MonthlyReport report(RecyclingData data, String zone, LocalDate date) {
        return new ReportService().generateReport(data.getZone(zone), YearMonth.from(date), data.getPickups());
    }

    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        passed++;
    }
}
