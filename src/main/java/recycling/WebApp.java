package recycling;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class WebApp {
    private static final String DASHBOARD_CSS = BrowserPage.resource("dashboard.css");

    private final PickupStore store = new CsvPickupStore();
    private final String formToken = UUID.randomUUID().toString();
    private final Path file;

    private WebApp(Path file) throws IOException {
        this.file = file.toAbsolutePath();
        if (Files.notExists(this.file)) {
            store.saveAll(this.file, EcoCollect.plan());
        }
    }

    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        Path file = Path.of(args.length < 2 ? "pickups.csv" : args[1]);
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        try {
            WebApp app = new WebApp(file);
            server.createContext("/", app::handle);
            server.start();
        } catch (IOException | RuntimeException exception) {
            server.stop(0);
            throw exception;
        }
        System.out.println("Open http://127.0.0.1:" + server.getAddress().getPort());
        System.out.println("Pickup log: " + file.toAbsolutePath());
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            String host = exchange.getRequestHeaders().getFirst("Host");
            if (host == null || !host.matches("(127\\.0\\.0\\.1|localhost)(:[0-9]+)?")
                    && !"true".equals(System.getenv("CODESPACES"))) {
                send(exchange, 403, "text/plain", "Open EcoCollect from its local address.");
                return;
            }
            try {
                if (method.equals("GET") && path.equals("/")) {
                    Map<String, String> query = decode(exchange.getRequestURI().getRawQuery());
                    show(exchange, store.loadAll(file), query.get("stop"),
                            "1".equals(query.get("saved")) ? "Pickup saved." : "", 200);
                } else if (method.equals("GET") && path.equals("/dashboard.css")) {
                    send(exchange, 200, "text/css", DASHBOARD_CSS);
                } else if (method.equals("GET") && path.equals("/route-log.csv")) {
                    String log = Files.readString(file, StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=route-log.csv");
                    send(exchange, 200, "text/csv", log);
                } else if (method.equals("POST") && path.equals("/pickups")) {
                    record(exchange);
                } else {
                    send(exchange, 404, "text/plain", "Page not found.");
                }
            } catch (IllegalArgumentException exception) {
                send(exchange, 400, "text/plain", "Invalid request.");
            } catch (IOException exception) {
                System.err.println(exception.getMessage());
                send(exchange, 500, "text/plain", "EcoCollect could not read or save the pickup log.");
            }
        }
    }

    private void record(HttpExchange exchange) throws IOException {
        byte[] body = exchange.getRequestBody().readNBytes(4097);
        if (body.length > 4096) {
            send(exchange, 413, "text/plain", "Pickup form is too large.");
            return;
        }
        Map<String, String> form = decode(new String(body, StandardCharsets.UTF_8));
        if (!formToken.equals(form.get("token"))) {
            send(exchange, 403, "text/plain", "Reload EcoCollect and try again.");
            return;
        }

        RecyclingData data = store.loadAll(file);
        Truck route = data.getTruck("T1");
        String stop = form.get("stop");
        Household household = route.getRoute().stream()
                .filter(candidate -> candidate.getId().equals(stop)).findFirst().orElse(null);
        String material = form.getOrDefault("material", "");
        String sorting = form.getOrDefault("sorting", "");
        double weight;
        try {
            weight = Double.parseDouble(form.getOrDefault("weight", ""));
        } catch (NumberFormatException exception) {
            weight = 0;
        }
        if (household == null || !Household.CATEGORIES.contains(material)
                || !Double.isFinite(weight) || weight < 0.01 || weight > 1000
                || !sorting.equals("sorted") && !sorting.equals("residual")) {
            show(exchange, data, stop, "Choose a material and sorting result, and enter a weight between 0.01 and 1,000 kg.", 422);
            return;
        }

        String id = UUID.fromString(form.getOrDefault("pickupId", "")).toString();
        boolean alreadySaved = data.getPickups().stream().anyMatch(entry -> entry.getPickup().getId().equals(id));
        if (!alreadySaved) {
            Pickup pickup = sorting.equals("sorted") ? new SortedPickup(id, weight) : new ResidualPickup(id, weight);
            data.addPickup(pickup, stop, "A01", material, route.getScheduledDate(), null);
            store.saveAll(file, data);
        }

        exchange.getResponseHeaders().set("Location", "/?stop=" + URLEncoder.encode(stop, StandardCharsets.UTF_8) + "&saved=1");
        exchange.sendResponseHeaders(303, -1);
    }

    private void show(HttpExchange exchange, RecyclingData data, String stop, String message, int status) throws IOException {
        send(exchange, status, "text/html", BrowserPage.render(data, stop, message, status >= 400, formToken));
    }

    private static Map<String, String> decode(String input) {
        Map<String, String> values = new HashMap<>();
        if (input != null) {
            for (String pair : input.split("&")) {
                String[] parts = pair.split("=", 2);
                if (parts.length == 2) {
                    values.put(URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                            URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
                }
            }
        }
        return values;
    }

    private static void send(HttpExchange exchange, int status, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
