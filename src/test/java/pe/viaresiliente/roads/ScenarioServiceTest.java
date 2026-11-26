package pe.viaresiliente.roads;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ScenarioServiceTest {
    @Test void routesAvoidAllClosedEdgesAndDisconnectCriticalDestination() {
        SimulationService service = new SimulationService();
        var alternative = service.simulateScenario("H", "D", List.of("T-03"));
        assertEquals(19.3, alternative.normalRoute().distanceKm(), 0.001);
        assertEquals(21.3, alternative.simulatedRoute().distanceKm(), 0.001);
        assertFalse(alternative.simulatedRoute().edges().contains("T-03"));
        var critical = service.simulateScenario("H", "D", List.of("T-03", "T-06", "T-08"));
        assertFalse(critical.simulatedRoute().reachable());
        assertTrue(critical.disconnectedNodes().contains("D"));
        assertTrue(critical.simulatedRoute().edges().isEmpty());
    }

    @Test void rejectsUnknownEdgeAndRestoresReachability() {
        SimulationService service = new SimulationService();
        assertThrows(IllegalArgumentException.class, () -> service.simulateScenario("H", "D", List.of("INVALID")));
        var recovered = service.simulateScenario("H", "D", List.of("T-06", "T-08"));
        assertTrue(recovered.simulatedRoute().reachable());
        assertTrue(recovered.simulatedRoute().edges().stream().noneMatch(recovered.blockedEdges()::contains));
    }
}
