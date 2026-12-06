package recycling;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.DateTimeException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class CsvPickupStore implements PickupStore {
    private static final String HEADER = "COMMUNITY_RECYCLING;1";

    @Override
    public void saveAll(Path file, RecyclingData data) throws IOException {
        Path target = file.toAbsolutePath();

        // Write beside the destination so the final move can be atomic.
        Path temporary = Files.createTempFile(target.getParent(), "recycling-", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                writer.write(HEADER);
                writer.write('\n');
                for (Zone zone : data.getZones()) {
                    row(writer, "ZONE", zone.getId(), zone.getName());
                }
                for (Household h : data.getHouseholds()) {
                    List<String> fields = new ArrayList<>(List.of("HOUSEHOLD", h.getId(),
                            h.getAddress(), h.getZone().getId()));
                    fields.addAll(new TreeSet<>(h.getBins()));
                    row(writer, fields.toArray(new String[0]));
                    for (Map.Entry<String, Double> estimate : h.getEstimates().entrySet()) {
                        row(writer, "ESTIMATE", h.getId(), estimate.getKey(), estimate.getValue().toString());
                    }
                }
                for (Truck truck : data.getTrucks()) {
                    row(writer, "TRUCK", truck.getId(), truck.getZone().getId());
                    if (truck.getScheduledDate() != null) {
                        row(writer, "SCHEDULE", truck.getId(), truck.getScheduledDate().toString());
                    }
                    for (Household h : truck.getRoute()) {
                        row(writer, "STOP", truck.getId(), h.getId());
                    }
                }
                for (RecyclingCenter center : data.getCenters()) {
                    row(writer, "CENTER", center.getId(), center.getName());
                }
                for (RecyclingData.PickupEntry entry : data.getPickups()) {
                    Pickup pickup = entry.getPickup();
                    row(writer, "PICKUP", pickup.getId(), entry.isSorted() ? "SORTED" : "RESIDUAL",
                            entry.getHousehold().getId(), entry.getAgentId(), entry.getCategory(),
                            entry.getDate().toString(), Double.toString(pickup.getWeightKg()),
                            entry.getCenter() == null ? "" : entry.getCenter().getId());
                }
                row(writer, "END");
            }
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    @Override
    public RecyclingData loadAll(Path file) throws IOException {
        RecyclingData loaded = new RecyclingData();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            if (!HEADER.equals(reader.readLine())) throw new IOException("Invalid CSV header.");
            String line;
            int number = 1;
            while ((line = reader.readLine()) != null) {
                number++;
                try {
                    List<String> fields = parseRow(line);
                    if (fields.get(0).equals("END")) {
                        checkSize(fields, 1);
                        if (reader.readLine() != null) throw new IllegalArgumentException("Unexpected data after END.");
                        return loaded;
                    }
                    loadRow(loaded, fields);
                } catch (IllegalArgumentException | DateTimeException e) {
                    throw new IOException("Invalid CSV at line " + number + ": " + e.getMessage(), e);
                }
            }
            throw new IOException("Missing END row.");
        }
    }

    private static void loadRow(RecyclingData data, List<String> f) {
        switch (f.get(0)) {
            case "ZONE":
                checkSize(f, 3);
                data.addZone(f.get(1), f.get(2));
                break;
            case "HOUSEHOLD":
                if (f.size() < 4) throw new IllegalArgumentException("Incomplete household row.");
                Set<String> bins = new LinkedHashSet<>();
                for (int i = 4; i < f.size(); i++) {
                    if (!bins.add(Household.category(f.get(i)))) {
                        throw new IllegalArgumentException("Duplicate bin.");
                    }
                }
                data.addHousehold(f.get(1), f.get(2), f.get(3), bins);
                break;
            case "ESTIMATE":
                checkSize(f, 4);
                Household h = data.getHousehold(f.get(1));
                String category = Household.category(f.get(2));
                if (h.getEstimates().containsKey(category)) {
                    throw new IllegalArgumentException("Duplicate weight estimate.");
                }
                h.declareWaste(category, Double.parseDouble(f.get(3)));
                break;
            case "TRUCK":
                checkSize(f, 3);
                data.addTruck(f.get(1), f.get(2));
                break;
            case "SCHEDULE":
                checkSize(f, 3);
                Truck truck = data.getTruck(f.get(1));
                if (truck.getScheduledDate() != null) throw new IllegalArgumentException("Duplicate route date.");
                truck.schedule(LocalDate.parse(f.get(2)));
                break;
            case "STOP":
                checkSize(f, 3);
                data.getTruck(f.get(1)).addStop(data.getHousehold(f.get(2)));
                break;
            case "CENTER":
                checkSize(f, 3);
                data.addCenter(f.get(1), f.get(2));
                break;
            case "PICKUP":
                checkSize(f, 9);
                double weight = Double.parseDouble(f.get(7));
                Pickup pickup;
                if (f.get(2).equals("SORTED")) pickup = new SortedPickup(f.get(1), weight);
                else if (f.get(2).equals("RESIDUAL")) pickup = new ResidualPickup(f.get(1), weight);
                else throw new IllegalArgumentException("Unknown pickup status.");
                data.addPickup(pickup, f.get(3), f.get(4), f.get(5), LocalDate.parse(f.get(6)),
                        f.get(8).isEmpty() ? null : f.get(8));
                break;
            default:
                throw new IllegalArgumentException("Unknown row type: " + f.get(0));
        }
    }

    private static void checkSize(List<String> fields, int expected) {
        if (fields.size() != expected) throw new IllegalArgumentException("Wrong number of fields.");
    }

    private static void row(BufferedWriter writer, String... fields) throws IOException {
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) writer.write(';');
            String value = fields[i];
            if (value.contains(";") || value.contains("\"")) {
                writer.write('"');
                writer.write(value.replace("\"", "\"\""));
                writer.write('"');
            } else {
                writer.write(value);
            }
        }
        writer.write('\n');
    }

    private static List<String> parseRow(String line) {
        List<String> fields = new ArrayList<>();
        int i = 0;
        while (true) {
            StringBuilder value = new StringBuilder();
            if (i < line.length() && line.charAt(i) == '"') {
                i++;
                boolean closed = false;
                while (i < line.length()) {
                    char c = line.charAt(i++);
                    if (c != '"') value.append(c);
                    else if (i < line.length() && line.charAt(i) == '"') {
                        value.append('"');
                        i++;
                    } else {
                        closed = true;
                        break;
                    }
                }
                if (!closed || (i < line.length() && line.charAt(i) != ';')) {
                    throw new IllegalArgumentException("Invalid CSV quotes.");
                }
            } else {
                while (i < line.length() && line.charAt(i) != ';') {
                    char c = line.charAt(i++);
                    if (c == '"') throw new IllegalArgumentException("Unexpected quote.");
                    value.append(c);
                }
            }
            fields.add(value.toString());
            if (i == line.length()) return fields;
            i++;
        }
    }
}
