package pe.viaresiliente.desktop;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pe.viaresiliente.roads.SimulationService;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioHistoryTest {
    @TempDir Path directory;

    @Test void savedScenarioSurvivesRepositoryRecreation() throws Exception {
        Path file = directory.resolve("data").resolve("history.json");
        var result = new SimulationService().simulateScenario("H", "D", List.of("T-03", "T-06", "T-08"));
        new ScenarioHistory(file).save("Interrupción crítica", result);
        var entries = new ScenarioHistory(file).list();
        assertEquals(1, entries.size());
        assertEquals("red-sintetica-1", entries.get(0).networkVersion());
        assertEquals(result, entries.get(0).result());
        assertFalse(entries.get(0).result().simulatedRoute().reachable());
    }
}
