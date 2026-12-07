package recycling;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

final class BrowserPage {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.ENGLISH);

    private static final String PAGE = resource("dashboard.html");

    static String resource(String name) {
        try (InputStream stream = BrowserPage.class.getResourceAsStream(name)) {
            if (stream == null) {
                throw new IllegalStateException("Missing dashboard resource: " + name);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    static String render(RecyclingData data, String stop, String message, boolean error, String token) {
        Truck truck = data.getTruck("T1");
        List<Household> route = truck.getRoute();
        Household household = route.stream().filter(h -> h.getId().equals(stop)).findFirst().orElse(route.get(0));
        List<RecyclingData.PickupEntry> history = data.getPickups().stream()
                .filter(entry -> entry.getHousehold() == household).toList();
        double points = history.stream().mapToDouble(entry -> entry.getPickup().rewardPoints()).sum();
        MonthlyReport report = new ReportService().generateReport(truck.getZone(),
                YearMonth.from(truck.getScheduledDate()), data.getPickups());

        StringBuilder options = new StringBuilder();
        Household.CATEGORIES.stream().sorted().forEach(category -> options.append(
                "<option value=\"%s\"%s>%s</option>".formatted(category,
                        household.getBins().size() == 1 && household.hasBin(category) ? " selected" : "",
                        materialName(category))));

        return PAGE.formatted(truck.getScheduledDate(), DATE.format(truck.getScheduledDate()),
                escape(truck.getZone().getName()), escape(truck.getId()), route.size(), number(truck.expectedLoad()),
                number(report.sortingRate()), escape(household.getAddress()), escape(household.getId()), number(points),
                escape(token), escape(household.getId()), UUID.randomUUID(), options,
                error ? "alert" : "status", escape(message), route.size(), routeStops(route, household),
                escape(household.getAddress()), historyTable(history), MONTH.format(report.month()),
                number(report.totalKg()), number(report.sortedKg()), ranking(report));
    }

    private static String routeStops(List<Household> route, Household selected) {
        StringBuilder stops = new StringBuilder();
        for (Household stop : route) {
            stops.append("""
                    <tr><th scope="row" class="stop-id">%s</th><td>%s</td><td class="numeric">%s kg</td>
                      <td><a class="stop-link" href="/?stop=%s#pickups"%s>%s</a></td></tr>
                    """.formatted(escape(stop.getId()), escape(stop.getAddress()), number(stop.getExpectedWeightKg()),
                    URLEncoder.encode(stop.getId(), StandardCharsets.UTF_8),
                    stop == selected ? " aria-current=\"true\"" : "",
                    stop == selected ? "Selected" : "Select"));
        }
        return stops.toString();
    }

    private static String historyTable(List<RecyclingData.PickupEntry> history) {
        if (history.isEmpty()) {
            return """
                    <p class="empty">No pickups recorded for this stop yet.</p>
                    """;
        }
        StringBuilder rows = new StringBuilder();
        for (int i = history.size() - 1; i >= 0; i--) {
            RecyclingData.PickupEntry entry = history.get(i);
            Pickup pickup = entry.getPickup();
            rows.append("""
                    <tr><th scope="row">%s</th><td>%s</td><td>%s kg</td><td>%s</td></tr>
                    """.formatted(materialName(entry.getCategory()), entry.isSorted() ? "Sorted" : "Residual",
                    number(pickup.getWeightKg()), number(pickup.rewardPoints())));
        }
        return """
                <div class="history-table"><table aria-labelledby="history-title">
                  <thead><tr><th scope="col">Material</th><th scope="col">Sorting</th>
                    <th scope="col">Weight</th><th scope="col">Points</th></tr></thead>
                  <tbody>%s</tbody></table></div>
                """.formatted(rows);
    }

    private static String ranking(MonthlyReport report) {
        if (report.topRecyclers().isEmpty()) {
            return "<p class=\"empty\">Rankings appear after the first pickup.</p>";
        }
        StringBuilder items = new StringBuilder();
        for (MonthlyReport.Score score : report.topRecyclers()) {
            items.append("<li><div><span>%s</span><strong>%s pts</strong></div></li>".formatted(
                    escape(score.household().getId()), number(score.points())));
        }
        return "<ol class=\"ranking\">" + items + "</ol>";
    }

    private static String materialName(String material) {
        return material.substring(0, 1) + material.substring(1).toLowerCase(Locale.ROOT);
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%,.2f", value).replaceFirst("\\.?0+$", "");
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

}
