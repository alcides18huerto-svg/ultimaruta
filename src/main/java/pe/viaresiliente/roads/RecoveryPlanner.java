package pe.viaresiliente.roads;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.HashSet;

/** Ranks one-segment reopenings on the current synthetic graph, not repair feasibility. */
public final class RecoveryPlanner {
    public record Option(String edgeId, boolean destinationReachable, int reachableNodes,
                         Double distanceKm) {}

    public List<Option> rank(RoadNetwork network, String origin, String destination, Set<String> closures) {
        if (!network.hasNode(origin) || !network.hasNode(destination))
            throw new IllegalArgumentException("Invalid origin or destination.");
        closures.forEach(network::edge);
        RouteEngine engine = new RouteEngine();
        return closures.stream().map(id -> {
            Set<String> remaining = new HashSet<>(closures);
            remaining.remove(id);
            var route = engine.route(network, origin, destination, remaining);
            int reachable = (int) network.nodes().stream()
                .filter(node -> engine.route(network, origin, node.id(), remaining).reachable()).count();
            return new Option(id, route.reachable(), reachable, route.reachable() ? route.distanceKm() : null);
        }).sorted(Comparator.comparing(Option::destinationReachable).reversed()
            .thenComparing(Comparator.comparingInt(Option::reachableNodes).reversed())
            .thenComparing(Option::distanceKm, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Option::edgeId)).toList();
    }
}
