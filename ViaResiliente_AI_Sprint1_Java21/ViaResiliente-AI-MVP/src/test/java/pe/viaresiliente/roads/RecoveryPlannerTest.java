package pe.viaresiliente.roads;

import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class RecoveryPlannerTest {
    @Test void prioritizesRestoringDestinationAndUsesShortestResultAsTieBreaker() {
        var planner = new RecoveryPlanner();
        var options = planner.rank(new RoadNetwork(), "H", "D", Set.of("T-03", "T-06", "T-08"));
        assertEquals(3, options.size());
        assertEquals("T-03", options.get(0).edgeId());
        assertTrue(options.get(0).destinationReachable());
        assertEquals(19.3, options.get(0).distanceKm(), 0.001);
    }

    @Test void leavesInputUnchangedAndDoesNotCountSimulations() {
        var service = new SimulationService();
        var closures = Set.of("T-03", "T-08");
        assertEquals(2, service.recoveryOptions("H", "D", closures).size());
        assertEquals(Set.of("T-03", "T-08"), closures);
        assertEquals(0, service.scenariosExecuted());
        assertThrows(IllegalArgumentException.class, () -> service.recoveryOptions("H", "D", Set.of("invalid")));
    }
}
