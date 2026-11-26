package pe.viaresiliente.desktop;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import pe.viaresiliente.roads.SimulationService;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Historial local; guarda parámetros y resultado, con reemplazo seguro del archivo. */
final class ScenarioHistory {
    record Entry(String id, String date, String scenario, String networkVersion,
                 SimulationService.ScenarioResult result) {}

    private final Path file;
    private final ObjectMapper mapper = new ObjectMapper();

    ScenarioHistory(Path file) { this.file = file; }

    synchronized List<Entry> list() throws IOException {
        if (!Files.exists(file)) return List.of();
        return mapper.readValue(file.toFile(), new TypeReference<List<Entry>>() {});
    }

    synchronized void save(String scenario, SimulationService.ScenarioResult result) throws IOException {
        List<Entry> entries = new ArrayList<>(list());
        entries.add(new Entry(UUID.randomUUID().toString(), Instant.now().toString(), scenario,
                "red-sintetica-1", result));
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp = Files.createTempFile(file.toAbsolutePath().getParent(), "history-", ".tmp");
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(temp.toFile(), entries);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally { Files.deleteIfExists(temp); }
    }
}
