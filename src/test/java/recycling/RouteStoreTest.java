package recycling;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public final class RouteStoreTest {
    private static int passed;

    public static void main(String[] args) throws IOException {
        RecyclingData data = new RecyclingData();
        Zone z1 = data.addZone(" Z1 ", "North zone");
        data.addZone("Z2", "South zone");
        Household h1 = data.addHousehold("H1", "12 Olive Street; \"Café\"", "Z1", Set.of("plastic", "PAPER"));
        Household h2 = data.addHousehold("H2", "8 Jasmine Street", "Z1", Set.of("GLASS"));
        Household h3 = data.addHousehold("H3", "South zone", "Z2", Set.of("ORGANIC"));
        check(z1.getId().equals("Z1"), "trim zone ID");
        check(h1.getZone() == z1 && z1.getHouseholds().equals(List.of(h1, h2)), "household and zone reference each other");
        check(h1.hasBin("plastic") && !h1.hasBin("GLASS"), "normalize bin categories");
        rejects(() -> data.addZone("Z1", "Duplicate"), "duplicate zone");
        rejects(() -> data.addHousehold("H1", "Other address", "Z2", Set.of()), "household IDs are unique across zones");
        rejects(() -> data.addHousehold("H4", " ", "Z1", Set.of()), "blank address");
        rejects(() -> data.addHousehold("H4", "Street", "Z9", Set.of()), "unknown zone");
        rejects(() -> data.addHousehold("H4", "Street", "Z1", Set.of("METAL")), "unknown category");
        check(data.getHouseholds().size() == 3 && z1.getHouseholds().size() == 2, "invalid registration leaves both lists intact");
        immutable(() -> data.getHouseholds().clear(), "registry list is read-only");
        immutable(() -> z1.getHouseholds().clear(), "zone list is read-only");
        immutable(() -> h1.getBins().clear(), "bin set is read-only");

        h1.declareWaste("PLASTIC", 3);
        h1.declareWaste("PAPER", 1);
        h2.declareWaste("GLASS", 2);
        rejects(() -> h1.declareWaste("GLASS", 1), "missing bin");
        rejects(() -> h1.declareWaste("PAPER", 0), "zero estimate");
        rejects(() -> h1.declareWaste("PAPER", -1), "negative estimate");
        rejects(() -> h1.declareWaste("PAPER", Double.NaN), "NaN estimate");
        rejects(() -> h1.declareWaste("PAPER", Double.POSITIVE_INFINITY), "infinite estimate");
        immutable(() -> h1.getEstimates().clear(), "estimates are read-only");
        check(h1.getExpectedWeightKg() == 4, "sum category estimates");
        Truck t1 = data.addTruck("T1", "Z1");
        Truck t2 = data.addTruck("T2", "Z1");
        rejects(() -> data.addTruck("T1", "Z2"), "duplicate truck");
        rejects(() -> data.addTruck("T3", "Z9"), "unknown truck zone");
        t1.addStop(h2);
        t1.addStop(h1);
        check(t1.getRoute().equals(List.of(h2, h1)), "keep planned stop order");
        check(t1.expectedLoad() == 6, "expected load is 6 kg");
        rejects(() -> t1.addStop(h1), "duplicate stop");
        rejects(() -> t2.addStop(h1), "only one active truck per household");
        rejects(() -> t1.addStop(h3), "household outside zone");
        immutable(() -> t1.getRoute().clear(), "route is read-only");
        h1.declareWaste("PAPER", 2);
        check(t1.expectedLoad() == 7, "updated expected load");
        h1.clearDeclaration("PAPER");
        check(t1.expectedLoad() == 5, "removed estimate");
        h1.declareWaste("PAPER", 1);
        check(t1.removeStop(h1) && h1.getTruck() == null, "removed stop frees the household");
        t2.addStop(h1);
        t2.clearRoute();
        t1.addStop(h1);
        check(t1.expectedLoad() == 6 && h1.getTruck() == t1, "household reassigned");

        RecyclingCenter center = data.addCenter("C1", "North center");
        LocalDate date = LocalDate.of(2026, 12, 5);
        data.addPickup(new SortedPickup("P1", 4), "H1", "A1", "PLASTIC", date, "C1");
        data.addPickup(new ResidualPickup("P2", 1), "H2", "A1", "GLASS", date, null);
        rejects(() -> data.addPickup(new SortedPickup("P1", 4), "H1", "A1", "PLASTIC", date, "C1"), "duplicate pickup ID");
        rejects(() -> data.addPickup(new SortedPickup("P3", 1), "H9", "A1", "PAPER", date, null), "unknown household");
        rejects(() -> data.addPickup(new SortedPickup("P3", 1), "H1", "A1", "PAPER", date, "C9"), "unknown center");
        rejects(() -> data.addPickup(new SortedPickup("P3", 1), "H1", " ", "PAPER", date, null), "blank agent ID");
        rejects(() -> data.addPickup(new SortedPickup("P3", 1), "H1", "A1", "PAPER", null, null), "missing date");
        check(data.getPickup("P1").getCenter() == center, "pickup references its center");
        check(data.getPickups().size() == 2, "invalid pickups leave the log intact");

        Path dir = Files.createTempDirectory("recycling-test-");
        Path file = dir.resolve("data.csv");
        PickupStore store = new CsvPickupStore();
        try {
            store.saveAll(file, data);
            String original = Files.readString(file, StandardCharsets.UTF_8);
            RecyclingData copy = store.loadAll(file);
            check(copy != data && copy.getZones().size() == 2, "reload creates a new registry");
            Household loaded = copy.getHousehold("H1");
            check(loaded.getAddress().equals(h1.getAddress()), "preserve Unicode, semicolons and quotes");
            check(loaded.getBins().equals(h1.getBins()) && loaded.getEstimates().equals(h1.getEstimates()), "restore bins and estimates");
            check(loaded.getZone() == copy.getZone("Z1") && copy.getZone("Z1").getHouseholds().contains(loaded), "restore zone references");
            Truck route = copy.getTruck("T1");
            check(route.getRoute().equals(List.of(copy.getHousehold("H2"), loaded)) && route.getZone() == loaded.getZone(), "restore stop order and household references");
            check(loaded.getTruck() == route && copy.getTruck("T2").getRoute().isEmpty(), "restore truck assignments");
            check(route.expectedLoad() == 6, "expected load stays at 6 kg");
            RecyclingData.PickupEntry p1 = copy.getPickup("P1");
            RecyclingData.PickupEntry p2 = copy.getPickup("P2");
            check(p1.getHousehold() == loaded && p1.getCenter() == copy.getCenter("C1"), "restore pickup references");
            check(p1.getAgentId().equals("A1") && p1.getCategory().equals("PLASTIC") && p1.getDate().equals(date), "restore pickup details");
            check(p2.getCenter() == null && p1.isSorted() && !p2.isSorted(), "restore sorting status and optional center");
            check(p1.getPickup().getWeightKg() + p2.getPickup().getWeightKg() == 5, "5 kg collected against 6 kg expected");
            check(p1.getPickup().rewardPoints() + p2.getPickup().rewardPoints() == 8, "8 points after reload");
            check(100 * p1.getPickup().getWeightKg() / 5 == 80, "4 of 5 kg correctly sorted");
            store.saveAll(file, copy);
            check(Files.readString(file, StandardCharsets.UTF_8).equals(original), "saving twice gives identical files");
            RecyclingData twice = store.loadAll(file);
            check(twice.getPickups().size() == 2, "reload keeps each pickup once");

            String[] badFiles = {
                "BAD\nEND\n",
                "COMMUNITY_RECYCLING;1\nZONE;Z1;North\n",
                "COMMUNITY_RECYCLING;1\nZONE;Z1;North\nZONE;Z1;South\nEND\n",
                "COMMUNITY_RECYCLING;1\nHOUSEHOLD;H1;Street;Z9;PAPER\nEND\n",
                "COMMUNITY_RECYCLING;1\nZONE;Z1;\"unclosed\nEND\n",
                original.replace("END\n", "STOP;T1;H1\nEND\n"),
                original.replace("END\n", "ESTIMATE;H1;PLASTIC;9\nEND\n"),
                original.replace("END\n", "PICKUP;P1;SORTED;H1;A1;PLASTIC;2026-12-05;4;C1\nEND\n"),
                original.replace("2026-12-05", "2026-02-30"),
                original.replace(";4.0;C1", ";NaN;C1"),
                original + "ZONE;X;Y\n"
            };
            for (String bad : badFiles) {
                Files.writeString(file, bad, StandardCharsets.UTF_8);
                RecyclingData current = copy;
                try {
                    current = store.loadAll(file);
                    throw new AssertionError("Accepted invalid file: " + bad);
                } catch (IOException expected) {
                    check(current == copy && current.getTruck("T1").expectedLoad() == 6
                            && current.getPickups().size() == 2, "invalid file leaves registry intact");
                }
            }
            store.saveAll(file, new RecyclingData());
            check(store.loadAll(file).getZones().isEmpty(), "empty registry round trip");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
        System.out.println("RouteStoreTest: " + passed + " checks passed.");
    }

    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        passed++;
    }

    private static void rejects(Runnable action, String name) {
        try { action.run(); }
        catch (IllegalArgumentException expected) { passed++; return; }
        throw new AssertionError("Accepted invalid input: " + name);
    }

    private static void immutable(Runnable action, String name) {
        try { action.run(); }
        catch (UnsupportedOperationException expected) { passed++; return; }
        throw new AssertionError("Collection allowed a write: " + name);
    }
}
