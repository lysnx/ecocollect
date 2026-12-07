package recycling;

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

        return PAGE.formatted(BrowserStyles.CSS, truck.getScheduledDate(), DATE.format(truck.getScheduledDate()),
                escape(truck.getZone().getName()), escape(truck.getId()), number(truck.expectedLoad()),
                routeStops(route, household), escape(household.getAddress()), escape(household.getId()), number(points),
                escape(token), escape(household.getId()), UUID.randomUUID(), options,
                error ? "alert" : "status", escape(message), historyTable(history),
                MONTH.format(report.month()), number(report.totalKg()), number(report.sortedKg()),
                number(report.sortingRate()), Double.toString(report.sortingRate()), ranking(report));
    }

    private static String routeStops(List<Household> route, Household selected) {
        StringBuilder stops = new StringBuilder();
        for (int i = 0; i < route.size(); i++) {
            Household stop = route.get(i);
            stops.append("""
                    <li><a class="stop" href="/?stop=%s"%s>
                      <span class="marker"><span class="sr-only">Stop </span>%02d</span>
                      <strong>%s</strong><span class="stop-details">%s · %s kg</span>
                    </a></li>
                    """.formatted(URLEncoder.encode(stop.getId(), StandardCharsets.UTF_8),
                    stop == selected ? " aria-current=\"step\"" : "", i + 1, escape(stop.getAddress()),
                    escape(stop.getId()), number(stop.getExpectedWeightKg())));
        }
        return stops.toString();
    }

    private static String historyTable(List<RecyclingData.PickupEntry> history) {
        if (history.isEmpty()) {
            return """
                    <p class="empty-history"><svg class="icon" aria-hidden="true"><use href="#ledger"/></svg>
                      No pickups recorded for this stop yet.</p>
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
            return "<p class=\"empty-ranking\">Rankings appear after the first pickup.</p>";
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

    private static final String PAGE = """
            <!doctype html>
            <html lang="en">
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <title>Collection route · EcoCollect</title>
              <style>%s</style>
            </head>
            <body>
              <svg class="symbols" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
                <symbol id="calendar" viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="16" rx="3"/>
                  <path d="M7 3v4m10-4v4M3 10h18"/></symbol>
                <symbol id="truck" viewBox="0 0 24 24"><path d="M2 6h12v11H8m-6 0V6m12 3h4l4 5v3h-2m-6 0h2"/>
                  <circle cx="5" cy="17" r="2.5"/><circle cx="18" cy="17" r="2.5"/></symbol>
                <symbol id="ledger" viewBox="0 0 24 24"><rect x="4" y="3" width="16" height="18" rx="2"/>
                  <path d="M8 8h8m-8 4h8m-8 4h4"/></symbol>
                <symbol id="plus" viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></symbol>
              </svg>
              <a class="skip" href="#pickup-form">Skip to pickup form</a>
              <header class="masthead"><div class="wrap masthead-inner">
                <span class="brand">
                  <svg viewBox="0 0 32 32" aria-hidden="true"><rect width="32" height="32" rx="9" fill="currentColor"/>
                    <g fill="none" stroke="#def37d" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round">
                      <path d="m8 18 5-9 6 1m-6-1 2 6m9-1-5 9-6-1m6 1-2-6"/></g></svg>
                  EcoCollect
                </span>
                <time datetime="%s"><svg class="icon" aria-hidden="true"><use href="#calendar"/></svg>%s</time>
              </div></header>
              <main class="wrap">
                <section class="route-board" aria-labelledby="route-title">
                  <div class="route-summary">
                    <h1 id="route-title">%s</h1>
                    <p><span><svg class="icon" aria-hidden="true"><use href="#truck"/></svg>Route %s</span>
                      <span>%s kg expected</span></p>
                  </div>
                  <nav class="route-nav" aria-label="Route stops">
                    <h2>Select a route stop</h2><ol class="stops">%s</ol>
                  </nav>
                </section>
                <div class="workspace">
                  <section class="household panel" aria-labelledby="household-title">
                    <div class="household-head">
                      <div><h2 id="household-title">%s</h2><p class="subtle">Household %s</p></div>
                      <p class="points"><strong>%s</strong> points</p>
                    </div>
                    <form id="pickup-form" method="post" action="/pickups" aria-labelledby="form-title" tabindex="-1">
                      <h3 id="form-title">Record a pickup</h3>
                      <input type="hidden" name="token" value="%s">
                      <input type="hidden" name="stop" value="%s">
                      <input type="hidden" name="pickupId" value="%s">
                      <div class="fields">
                        <div><label for="material">Material</label><select id="material" name="material" required>%s</select></div>
                        <div><label for="weight">Weight (kg)</label>
                          <input id="weight" name="weight" inputmode="decimal" type="number" placeholder="0.00"
                            min="0.01" max="1000" step="0.01" required></div>
                        <div><label for="sorting">Sorting</label><select id="sorting" name="sorting">
                          <option value="sorted">Sorted</option><option value="residual">Residual</option></select></div>
                      </div>
                      <button type="submit"><svg class="icon" aria-hidden="true"><use href="#plus"/></svg>Save pickup</button>
                    </form>
                    <p id="pickup-status" role="%s">%s</p>
                    <section class="history" aria-labelledby="history-title">
                      <h3 id="history-title">Pickup history</h3>%s
                    </section>
                  </section>
                  <section class="report panel" aria-labelledby="report-title">
                    <h2 id="report-title">Monthly report</h2><p class="subtle">%s</p>
                    <dl class="weights">
                      <div><dt>Collected</dt><dd>%s <span>kg</span></dd></div>
                      <div><dt>Sorted</dt><dd>%s <span>kg</span></dd></div>
                    </dl>
                    <dl class="rate"><dt>Sorting rate</dt><dd>%s%%</dd></dl>
                    <div class="track" aria-hidden="true"><span style="width:%s%%"></span></div>
                    <h3>Top recyclers</h3>%s
                  </section>
                </div>
              </main>
            </body>
            </html>
            """;
}
