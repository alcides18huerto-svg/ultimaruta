package pe.viaresiliente.roads;
import org.springframework.stereotype.Service;
import java.util.Set;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class SimulationService {
    public record Result(String mode, String warning, String origin, String destination,
                         String blockedEdge, String blockedEdgeName,
                         RouteEngine.Route normalRoute, RouteEngine.Route simulatedRoute,
                         Double additionalKm, long scenariosExecuted) {}
    public record ScenarioResult(String mode, String warning, String origin, String destination,
                                 List<String> blockedEdges, RouteEngine.Route normalRoute,
                                 RouteEngine.Route simulatedRoute, Double additionalKm,
                                 List<String> disconnectedNodes, long scenariosExecuted) {}
    private final RoadNetwork network = new RoadNetwork();
    private final RouteEngine engine = new RouteEngine();
    private final AtomicLong runCount = new AtomicLong();
    public RoadNetwork.Snapshot network() { return network.snapshot(); }
    public long scenariosExecuted() {return runCount.get();}
    public List<RecoveryPlanner.Option> recoveryOptions(String origin, String destination, Set<String> closures) {
        return new RecoveryPlanner().rank(network, origin, destination, closures);
    }
    public ScenarioResult simulateScenario(String origin, String destination, List<String> blockedEdges) {
        if (origin == null || destination == null || origin.isBlank() || destination.isBlank())
            throw new IllegalArgumentException("Debes indicar origen y destino.");
        if (origin.equals(destination)) throw new IllegalArgumentException("El destino debe ser distinto del origen.");
        List<String> ids = blockedEdges == null ? List.of() : List.copyOf(blockedEdges);
        ids.forEach(network::edge);
        Set<String> blocked = Set.copyOf(ids);
        RouteEngine.Route normal = engine.route(network, origin, destination, Set.of());
        RouteEngine.Route altered = engine.route(network, origin, destination, blocked);
        Double delta = normal.reachable() && altered.reachable() ? Math.round((altered.distanceKm()-normal.distanceKm())*100.0)/100.0 : null;
        List<String> disconnected = network.nodes().stream().map(RoadNetwork.Node::id)
            .filter(id -> !engine.route(network, origin, id, blocked).reachable()).toList();
        return new ScenarioResult("SYNTHETIC", "Red y distancias inventadas; no apta para navegación.", origin, destination,
            ids.stream().distinct().sorted().toList(), normal, altered, delta, disconnected, runCount.incrementAndGet());
    }
    public Result simulate(String origin,String destination,String blockedEdge) {
        if (origin == null || destination == null || origin.isBlank() || destination.isBlank())
            throw new IllegalArgumentException("Debes indicar origen y destino.");
        RoadNetwork.Edge edge = blockedEdge == null || blockedEdge.isBlank() ? null : network.edge(blockedEdge);
        if (origin.equals(destination)) throw new IllegalArgumentException("El destino debe ser distinto del origen.");
        RouteEngine.Route normal = engine.route(network,origin,destination,Set.of());
        RouteEngine.Route altered = engine.route(network,origin,destination,
            edge==null?Set.of():Set.of(edge.id()));
        Double delta = normal.reachable() && altered.reachable()
            ? Math.round((altered.distanceKm()-normal.distanceKm())*100.0)/100.0 : null;
        return new Result("SYNTHETIC", "Simulación académica: distancias y vías ficticias, no aptas para navegación.",
            origin,destination,edge==null?null:edge.id(),edge==null?null:edge.name(),
            normal,altered,delta,runCount.incrementAndGet());
    }
}
