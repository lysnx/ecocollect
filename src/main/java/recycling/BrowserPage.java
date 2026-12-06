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

        StringBuilder stops = new StringBuilder();
        for (int i = 0; i < route.size(); i++) {
            Household next = route.get(i);
            stops.append("""
                    <a class="stop" href="/?stop=%s"%s>
                      <span class="index">%d</span>
                      <span><strong>%s</strong><small>%s</small></span>
                      <span class="weight">%s kg</span>
                    </a>
                    """.formatted(URLEncoder.encode(next.getId(), StandardCharsets.UTF_8),
                    next == household ? " aria-current=\"true\"" : "", i + 1,
                    escape(next.getId()), escape(next.getAddress()), number(next.getExpectedWeightKg())));
        }

        StringBuilder options = new StringBuilder();
        Household.CATEGORIES.stream().sorted().forEach(category -> options.append(
                "<option value=\"%s\"%s>%s</option>".formatted(category,
                        household.getBins().size() == 1 && household.hasBin(category) ? " selected" : "",
                        materialName(category))));

        StringBuilder rows = new StringBuilder();
        for (int i = history.size() - 1; i >= 0; i--) {
            RecyclingData.PickupEntry entry = history.get(i);
            Pickup pickup = entry.getPickup();
            rows.append("<tr><td>%s</td><td>%s</td><td>%s kg</td><td>%s</td></tr>".formatted(
                    materialName(entry.getCategory()), entry.isSorted() ? "Sorted" : "Residual",
                    number(pickup.getWeightKg()), number(pickup.rewardPoints())));
        }

        StringBuilder ranking = new StringBuilder();
        for (MonthlyReport.Score score : report.topRecyclers()) {
            ranking.append("<li><span>%s</span><strong>%s pts</strong></li>".formatted(
                    escape(score.household().getId()), number(score.points())));
        }

        return PAGE.formatted(
                escape(truck.getZone().getName()), DATE.format(truck.getScheduledDate()), escape(truck.getId()),
                number(truck.expectedLoad()), stops, escape(household.getId()), escape(household.getAddress()),
                number(points), token, escape(household.getId()), UUID.randomUUID(), options,
                error ? "alert" : "status", escape(message),
                rows.isEmpty() ? "<p class=\"empty\">No pickups recorded for this stop.</p>"
                        : """
                          <div class="history"><table><thead><tr><th>Material</th><th>Sorting</th>
                          <th>Weight</th><th>Points</th></tr></thead><tbody>%s</tbody></table></div>
                          """.formatted(rows),
                MONTH.format(report.month()), number(report.totalKg()), number(report.sortedKg()),
                number(report.sortingRate()), ranking.isEmpty() ? "" : "<ol class=\"ranking\">" + ranking + "</ol>");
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
              <title>EcoCollect</title>
              <style>
                :root { color-scheme: light; --ink:#192c25; --muted:#52665d; --green:#205740;
                        --line:#d9e3d9; --wash:#edf4eb; --white:#fff; }
                * { box-sizing:border-box; }
                body { margin:0; background:#f5f7f2; color:var(--ink);
                       font:16px/1.5 "Inter",system-ui,sans-serif; }
                main { max-width:1120px; margin:auto; padding:28px 24px 48px; }
                header { display:flex; justify-content:space-between; gap:12px; align-items:end;
                         margin-bottom:24px; border-bottom:1px solid var(--line); padding-bottom:18px; }
                h1,h2,h3,p { margin:0; }
                h1 { font-size:clamp(2.2rem,5vw,3.3rem); letter-spacing:-.06em; line-height:1.05; }
                h2 { font-size:1.2rem; letter-spacing:-.025em; }
                h3 { font-size:1rem; }
                header p,.muted,small,.empty { color:var(--muted); }
                header p { margin-top:4px; }
                .layout { display:grid; grid-template-columns:minmax(250px,1fr) minmax(0,1.7fr); gap:18px; align-items:start; grid-template-rows:auto 1fr; }
                section { background:var(--white); border:1px solid var(--line); border-radius:16px; padding:20px; }
                .household { grid-column:2; grid-row:1 / span 2; }
                .heading { display:flex; justify-content:space-between; align-items:start; gap:12px; }
                .stop { display:grid; grid-template-columns:32px 1fr auto; align-items:center; gap:10px;
                        padding:10px; margin-top:8px; border:1px solid var(--line); border-radius:10px;
                        color:inherit; text-decoration:none; }
                .stop[aria-current],.stop:hover { background:var(--wash); border-color:#a6bea9; }
                small { display:block; }
                .index { display:grid; place-items:center; width:30px; height:30px; border-radius:50%%;
                         background:#dcebdd; color:var(--green); font-weight:700; }
                .weight,.metric strong,.score strong { font-variant-numeric:tabular-nums; white-space:nowrap; }
                .score { text-align:right; }
                .score strong { display:block; color:var(--green); font-size:1.55rem; line-height:1; }
                form { margin:18px 0 10px; background:#f5f8f4; border:1px solid var(--line);
                       border-radius:12px; padding:14px; }
                .fields { display:grid; grid-template-columns:1fr 1fr 1fr; gap:9px; margin:10px 0; }
                label { display:grid; gap:4px; font-size:.88rem; font-weight:650; min-width:0; }
                select,input,button { font:inherit; border-radius:7px; }
                select,input { width:100%%; min-height:40px; background:white; color:var(--ink);
                               border:1px solid #aabbb0; padding:6px 8px; }
                button { background:var(--green); color:white; border:0; padding:9px 14px;
                         cursor:pointer; font-weight:650; }
                button:hover { background:#173e2f; }
                :focus-visible { outline:3px solid #437a57; outline-offset:3px; }
                #pickup-status:not(:empty) { margin:10px 0; color:var(--green); font-weight:650; }
                #pickup-status[role=alert]:not(:empty) { color:#963d29; }
                .empty { padding-top:7px; }
                .history { overflow-x:auto; }
                table { width:100%%; border-collapse:collapse; margin-top:6px; }
                th,td { text-align:left; padding:7px 5px; border-bottom:1px solid var(--line); }
                th { color:var(--muted); font-size:.85rem; }
                th:last-child,td:last-child { text-align:right; }
                .metrics { display:flex; flex-wrap:wrap; gap:10px 18px; margin-top:9px; }
                .metric strong { display:block; font-size:1.25rem; }
                .ranking { margin:10px 0 0; padding:0; list-style:none; }
                .ranking li { display:flex; justify-content:space-between; border-top:1px solid var(--line); padding-top:6px; margin-top:6px; }
                @media (max-width:720px) { .layout { grid-template-columns:1fr; } .household { grid-area:auto; } }
                @media (max-width:460px) { main { padding:16px 12px 32px; }
                    section { padding:14px; } .fields { grid-template-columns:1fr; } }
              </style>
            </head>
            <body>
              <main>
                <header><div><h1>EcoCollect</h1><p>%s</p></div><p>%s</p></header>
                <div class="layout">
                  <section class="route" aria-labelledby="route">
                    <h2 id="route">Route %s</h2><p class="muted">%s kg expected</p>
                    <nav aria-label="Route stops">%s</nav>
                  </section>
                  <section class="household" aria-labelledby="household">
                    <div class="heading">
                      <div><h2 id="household">Household %s</h2><p class="muted">%s</p></div>
                      <div class="score"><strong>%s</strong><small>points</small></div>
                    </div>
                    <form method="post" action="/pickups">
                      <h3>Record a pickup</h3>
                      <input type="hidden" name="token" value="%s">
                      <input type="hidden" name="stop" value="%s">
                      <input type="hidden" name="pickupId" value="%s">
                      <div class="fields">
                        <label>Material<select name="material" required>%s</select></label>
                        <label>Weight (kg)<input name="weight" inputmode="decimal" type="number"
                               min="0.01" max="1000" step="0.01" required></label>
                        <label>Sorting<select name="sorting"><option value="sorted">Sorted</option>
                               <option value="residual">Residual</option></select></label>
                      </div>
                      <button>Save pickup</button>
                    </form>
                    <p id="pickup-status" role="%s">%s</p>
                    <h3>Pickup history</h3>%s
                  </section>
                  <section class="report" aria-labelledby="report">
                    <h2 id="report">Monthly report</h2><p class="muted">%s</p>
                    <div class="metrics">
                      <div class="metric"><strong>%s kg</strong><small>Collected</small></div>
                      <div class="metric"><strong>%s kg</strong><small>Sorted</small></div>
                      <div class="metric"><strong>%s%%</strong><small>Sorting rate</small></div>
                    </div>%s
                  </section>
                </div>
              </main>
            </body>
            </html>
            """;
}
