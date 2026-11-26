package pe.viaresiliente.desktop;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pe.viaresiliente.roads.SimulationService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SqliteScenarioHistoryTest {
    @TempDir Path directory;

    @Test void importsLegacyOnceAndPersistsNewResultsAcrossInstances() throws Exception {
        Path json = directory.resolve("historial.json"), db = directory.resolve("db").resolve("history.db");
        var service = new SimulationService();
        var first = service.simulateScenario("H", "D", List.of("T-03"));
        new ScenarioHistory(json).save("Old scenario", first);
        byte[] before = Files.readAllBytes(json);
        var repository = new SqliteScenarioHistory(db, json);
        assertEquals(first, repository.list().get(0).result());
        var second = service.simulateScenario("H", "D", List.of("T-03", "T-06", "T-08"));
        repository.save("New scenario", second);
        var entries = new SqliteScenarioHistory(db, json).list();
        assertEquals(2, entries.size());
        assertTrue(entries.stream().anyMatch(entry -> entry.result().equals(second)));
        assertArrayEquals(before, Files.readAllBytes(json));
        assertEquals(2, repository.list().size());
    }

    @Test void invalidLegacyHistoryIsNotSilentlyReplacedOrMarkedImported() throws Exception {
        Path json = directory.resolve("historial.json"), db = directory.resolve("history.db");
        Files.writeString(json, "invalid json");
        var repository = new SqliteScenarioHistory(db, json);
        assertThrows(java.io.IOException.class, repository::list);
        Files.delete(json);
        var scenario = new SimulationService().simulateScenario("H", "D", List.of());
        new ScenarioHistory(json).save("Recovered", scenario);
        assertEquals(scenario, repository.list().get(0).result());
    }
}
