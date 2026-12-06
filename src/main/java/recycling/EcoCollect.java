package recycling;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class EcoCollect {
    private static final LocalDate DATE = LocalDate.of(2026, 12, 5);
    private static final PickupStore STORE = new CsvPickupStore();

    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            Path file = Files.createTempDirectory("ecocollect-").resolve("route.csv");
            System.out.println("Route file: " + file);
            for (String action : new String[]{"plan", "collect", "reload", "report"}) run(action, file);
        } else if (args.length == 2) {
            run(args[0], Path.of(args[1]));
        } else if (args.length == 4 && args[0].equals("report")) {
            report(Path.of(args[1]), args[2], YearMonth.parse(args[3]));
        } else {
            throw new IllegalArgumentException("Usage: EcoCollect [plan|collect|reload|report file.csv] "
                    + "or EcoCollect report file.csv zone YYYY-MM");
        }
    }

    private static void run(String action, Path file) throws IOException {
        switch (action) {
            case "plan" -> {
                if (Files.exists(file)) throw new IOException("File already exists. Choose a new filename.");
                RecyclingData data = plan();
                STORE.saveAll(file, data);
                printRoute(data.getTruck("T1"));
            }
            case "collect" -> {
                RecyclingData data = STORE.loadAll(file);
                recordSamplePickups(data);
                STORE.saveAll(file, data);
                System.out.println("Logged pickups");
                for (RecyclingData.PickupEntry entry : data.getPickups()) printEntry(entry);
            }
            case "reload" -> {
                RecyclingData data = STORE.loadAll(file);
                System.out.printf("CSV loaded. Zones: %d  Households: %d  Pickups: %d%n",
                        data.getZones().size(), data.getHouseholds().size(), data.getPickups().size());
                printRoute(data.getTruck("T1"));
            }
            case "report" -> report(file, "NORD", YearMonth.from(DATE));
            default -> throw new IllegalArgumentException("Unknown action: " + action);
        }
    }

    static RecyclingData plan() {
        RecyclingData data = new RecyclingData();
        data.addZone("NORD", "North Manouba");
        Household h1 = data.addHousehold("H01", "Jasmine Street", "NORD", Set.of("PAPER"));
        Household h2 = data.addHousehold("H02", "Olive Street", "NORD", Set.of("GLASS"));
        h1.declareWaste("PAPER", 3);
        h2.declareWaste("GLASS", 8);
        Truck truck = data.addTruck("T1", "NORD");
        truck.schedule(DATE);
        truck.addStop(h2);
        truck.addStop(h1);
        return data;
    }

    static void recordSamplePickups(RecyclingData data) {
        Truck truck = data.getTruck("T1");
        LocalDate date = truck.getScheduledDate();
        List<Household> route = truck.getRoute();
        if (date == null || route.size() != 2
                || !route.get(0).getId().equals("H02") || !route.get(1).getId().equals("H01")) {
            throw new IllegalArgumentException("The route must visit H02 first, then H01.");
        }
        if (data.getPickups().stream().anyMatch(entry -> {
            String id = entry.getPickup().getId();
            return id.equals("P01") || id.equals("P02");
        })) {
            throw new IllegalArgumentException("The pickups have already been recorded.");
        }
        data.addPickup(new SortedPickup("P01", 8), route.get(0).getId(), "A01", "GLASS", date, null);
        data.addPickup(new ResidualPickup("P02", 2), route.get(1).getId(), "A01", "PAPER", date, null);
    }

    private static void printRoute(Truck truck) {
        System.out.printf("Truck %s  |  %s  |  %s%n", truck.getId(), truck.getZone().getName(), truck.getScheduledDate());
        int stop = 0;
        for (Household h : truck.getRoute()) {
            System.out.printf(Locale.ROOT, "  Stop %d  %s  %-18s  %.1f kg expected%n",
                    ++stop, h.getId(), h.getAddress(), h.getExpectedWeightKg());
        }
        System.out.printf(Locale.ROOT, "Expected load: %.1f kg%n", truck.expectedLoad());
    }

    private static void printEntry(RecyclingData.PickupEntry entry) {
        Pickup pickup = entry.getPickup();
        System.out.printf(Locale.ROOT, "  %s  %s  %s  %s  %s  %.1f kg  %s  %.1f pts%n",
                pickup.getId(), entry.getHousehold().getId(), entry.getDate(), entry.getAgentId(),
                entry.getCategory(), pickup.getWeightKg(), entry.isSorted() ? "sorted" : "residual",
                pickup.rewardPoints());
    }

    private static void report(Path file, String zoneId, YearMonth month) throws IOException {
        RecyclingData data = STORE.loadAll(file);
        MonthlyReport report = new ReportService().generateReport(data.getZone(zoneId), month, data.getPickups());
        System.out.printf("Monthly report  |  %s  |  %s%n", report.zone().getName(), report.month());
        System.out.printf(Locale.ROOT, "Collected: %.1f kg  |  Correctly sorted: %.1f kg (%.1f%%)%n",
                report.totalKg(), report.sortedKg(), report.sortingRate());
        System.out.printf(Locale.ROOT, "Points this month: %.1f%n", report.totalPoints());
        int rank = 0;
        for (MonthlyReport.Score score : report.topRecyclers()) {
            System.out.printf(Locale.ROOT, "  %d. %s  %.1f pts%n", ++rank, score.household().getId(), score.points());
        }
    }
}
