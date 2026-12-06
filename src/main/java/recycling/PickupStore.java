package recycling;

import java.io.IOException;
import java.nio.file.Path;

public interface PickupStore {
    void saveAll(Path file, RecyclingData data) throws IOException;
    RecyclingData loadAll(Path file) throws IOException;
}
