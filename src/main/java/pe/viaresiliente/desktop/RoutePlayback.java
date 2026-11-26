package pe.viaresiliente.desktop;

import pe.viaresiliente.roads.RoadNetwork;
import pe.viaresiliente.roads.SimulationService;
import java.util.HashMap;
import java.util.Map;

/** Movimiento ilustrativo sobre los nodos de una ruta validada por el motor Java. */
final class RoutePlayback {
    record Position(double x, double y, double angle, String edgeId, boolean finished) {}
    private final Map<String, RoadNetwork.Node> nodes = new HashMap<>();
    private final java.util.List<String> route;
    private final java.util.List<String> routeEdges;
    private final double total;
    private double progress;

    RoutePlayback(RoadNetwork.Snapshot network, SimulationService.ScenarioResult result) {
        if (!result.simulatedRoute().reachable()) throw new IllegalArgumentException("No existe ruta para animar.");
        network.nodes().forEach(n -> nodes.put(n.id(), n));
        route = result.simulatedRoute().nodes();
        var edges = result.simulatedRoute().edges();
        routeEdges = java.util.List.copyOf(edges);
        if (route.size() < 2 || edges.size() != route.size() - 1) throw new IllegalArgumentException("Recorrido inválido.");
        double length = 0;
        for (int i=0; i<edges.size(); i++) {
            final int index=i;
            var edge = network.edges().stream().filter(e -> e.id().equals(edges.get(index))).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Tramo de ruta desconocido."));
            String a=route.get(i), b=route.get(i+1);
            if (result.blockedEdges().contains(edge.id()) || !((edge.from().equals(a) && edge.to().equals(b)) || (edge.from().equals(b) && edge.to().equals(a))))
                throw new IllegalArgumentException("La ruta contiene un tramo bloqueado o desconectado.");
            length += distance(nodes.get(a), nodes.get(b));
        }
        total = length;
    }
    private static double distance(RoadNetwork.Node a, RoadNetwork.Node b) { return Math.hypot(b.x()-a.x(),b.y()-a.y()); }
    void reset() { progress=0; }
    Position advance(double distance) { progress=Math.min(total,progress+Math.max(0,distance)); return position(); }
    Position position() {
        double remaining=progress;
        for(int i=0;i<route.size()-1;i++) {
            var a=nodes.get(route.get(i)); var b=nodes.get(route.get(i+1)); double length=distance(a,b);
            if(remaining<=length || i==route.size()-2) {
                double t=length==0?0:Math.min(1,remaining/length);
                return new Position(a.x()+(b.x()-a.x())*t,a.y()+(b.y()-a.y())*t,
                    Math.toDegrees(Math.atan2(b.y()-a.y(),b.x()-a.x())),routeEdges.get(i),progress>=total);
            }
            remaining-=length;
        }
        throw new IllegalStateException("Ruta sin tramos.");
    }
}
