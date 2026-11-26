package pe.viaresiliente.roads;

import java.util.*;

/** Dijkstra sobre un grafo vial bidireccional. Distancias sintéticas en kilómetros. */
public final class RouteEngine {
    public record Route(boolean reachable, double distanceKm, List<String> nodes, List<String> edges) {}
    private record Link(String next, String id, double weight) {}
    private record State(String node, double cost) {}

    public Route route(RoadNetwork network, String origin, String destination, Set<String> blockedEdges) {
        if (!network.hasNode(origin) || !network.hasNode(destination))
            throw new IllegalArgumentException("Selecciona nodos de origen y destino válidos.");
        Map<String, List<Link>> adjacency = new HashMap<>();
        for (String n : network.nodeIds()) adjacency.put(n, new ArrayList<>());
        for (RoadNetwork.Edge e : network.edges()) {
            if (blockedEdges.contains(e.id())) continue;
            if (e.distanceKm() <= 0) throw new IllegalStateException("Distancia no positiva: " + e.id());
            adjacency.get(e.from()).add(new Link(e.to(),e.id(),e.distanceKm()));
            adjacency.get(e.to()).add(new Link(e.from(),e.id(),e.distanceKm()));
        }
        Map<String, Double> dist = new HashMap<>();
        Map<String, String> previousNode = new HashMap<>();
        Map<String, String> previousEdge = new HashMap<>();
        PriorityQueue<State> pq = new PriorityQueue<>(Comparator.comparingDouble(State::cost));
        dist.put(origin, 0.0); pq.add(new State(origin,0));
        while (!pq.isEmpty()) {
            State state = pq.poll();
            if (state.cost() > dist.getOrDefault(state.node(),Double.POSITIVE_INFINITY) + 1e-9) continue;
            if (state.node().equals(destination)) break;
            for (Link link : adjacency.get(state.node())) {
                double candidate = state.cost() + link.weight();
                if (candidate < dist.getOrDefault(link.next(),Double.POSITIVE_INFINITY) - 1e-9) {
                    dist.put(link.next(),candidate);
                    previousNode.put(link.next(),state.node());
                    previousEdge.put(link.next(),link.id());
                    pq.add(new State(link.next(),candidate));
                }
            }
        }
        if (!dist.containsKey(destination)) return new Route(false,0.0,List.of(),List.of());
        LinkedList<String> nodePath = new LinkedList<>();
        LinkedList<String> edgePath = new LinkedList<>();
        String at=destination;nodePath.addFirst(at);
        while (!at.equals(origin)) {
            edgePath.addFirst(previousEdge.get(at));
            at=previousNode.get(at); nodePath.addFirst(at);
        }
        return new Route(true,Math.round(dist.get(destination)*100.0)/100.0,List.copyOf(nodePath),List.copyOf(edgePath));
    }
}
