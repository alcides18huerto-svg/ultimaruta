package pe.viaresiliente.desktop;

import org.junit.jupiter.api.Test;
import pe.viaresiliente.roads.SimulationService;
import pe.viaresiliente.roads.RouteEngine;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RoutePlaybackTest {
    @Test void progressesAlongTheCalculatedRouteAndResets() {
        var service = new SimulationService();
        var result = service.simulateScenario("H", "D", List.of("T-03"));
        var playback = new RoutePlayback(service.network(), result);
        assertEquals(105, playback.position().x());
        assertFalse(playback.position().finished());
        var end = playback.advance(100_000);
        assertTrue(end.finished()); assertEquals(787, end.x(), 1e-9); assertEquals(236, end.y(), 1e-9);
        playback.reset(); assertEquals(105, playback.position().x());
    }

    @Test void refusesToAnimateDisconnectedDestination() {
        var service = new SimulationService();
        var result = service.simulateScenario("H", "D", List.of("T-03", "T-06", "T-08"));
        assertThrows(IllegalArgumentException.class, () -> new RoutePlayback(service.network(), result));
    }

    @Test void followsOnlyAlternativeEdgesWhenT07IsClosed() {
        var service = new SimulationService();
        var result = service.simulateScenario("A", "F", List.of("T-07"));
        assertEquals(List.of("A", "B", "C", "F"), result.simulatedRoute().nodes());
        var playback = new RoutePlayback(service.network(), result);
        assertEquals("T-02", playback.advance(100).edgeId());
        assertEquals("T-09", playback.advance(150).edgeId());
        assertEquals("T-11", playback.advance(200).edgeId());
        assertTrue(result.simulatedRoute().edges().stream().noneMatch(result.blockedEdges()::contains));
    }

    @Test void rejectsAnInconsistentRouteThatUsesAClosedEdge() {
        var service = new SimulationService();
        var valid = service.simulateScenario("A", "F", List.of("T-07"));
        var unsafe = new RouteEngine.Route(true, 12.7, List.of("A", "C", "F"), List.of("T-07", "T-11"));
        var inconsistent = new SimulationService.ScenarioResult(valid.mode(), valid.warning(), valid.origin(), valid.destination(),
            valid.blockedEdges(), valid.normalRoute(), unsafe, null, List.of(), valid.scenariosExecuted());
        assertThrows(IllegalArgumentException.class, () -> new RoutePlayback(service.network(), inconsistent));
    }
}
