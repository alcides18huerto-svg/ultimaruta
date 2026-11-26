package pe.viaresiliente.roads;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
class RouteEngineTest {
    private final RoadNetwork network = new RoadNetwork();
    private final RouteEngine engine = new RouteEngine();
    @Test void baselineIsShortest(){
        RouteEngine.Route r=engine.route(network,"H","D",Set.of());
        assertTrue(r.reachable());
        assertEquals(19.3,r.distanceKm(),1e-6);
        assertEquals(java.util.List.of("T-01","T-02","T-03"),r.edges());
    }
    @Test void blockRemovesEdgeFromRoute(){
        RouteEngine.Route r=engine.route(network,"H","D",Set.of("T-03"));
        assertTrue(r.reachable());assertFalse(r.edges().contains("T-03"));
        assertEquals(21.3,r.distanceKm(),1e-6);
    }
    @Test void isolateDestinationReturnsUnreachable(){
        RouteEngine.Route r=engine.route(network,"H","D",Set.of("T-03","T-06","T-08"));
        assertFalse(r.reachable());assertTrue(r.edges().isEmpty());
    }
    @Test void unknownNodeRejected(){
        assertThrows(IllegalArgumentException.class,()->engine.route(network,"X","D",Set.of()));
    }
}
