package pe.viaresiliente.roads;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Red completamente sintética. NO representa geografía real. */
public final class RoadNetwork {
    public record Node(String id, String name, int x, int y, String type) {}
    public record Edge(String id, String from, String to, double distanceKm, String name) {}
    public record Snapshot(String source, String disclaimer, List<Node> nodes, List<Edge> edges) {}

    private final List<Node> nodes = List.of(
        new Node("H", "Base operativa", 105, 252, "origen"),
        new Node("A", "Cruce Norte", 294, 140, "cruce"),
        new Node("B", "Puente del Río", 500, 155, "cruce"),
        new Node("C", "Desvío Sierra", 460, 350, "cruce"),
        new Node("D", "Centro de Salud", 787, 236, "destino"),
        new Node("E", "Terminal Sur", 228, 480, "cruce"),
        new Node("F", "Paso Alto", 660, 480, "cruce")
    );
    private final List<Edge> edges = List.of(
        new Edge("T-01", "H", "A", 7.2, "Acceso Norte"),
        new Edge("T-02", "A", "B", 5.1, "Ruta del Puente"),
        new Edge("T-03", "B", "D", 7.0, "Acceso Hospitalario"),
        new Edge("T-04", "H", "E", 9.6, "Acceso Sur"),
        new Edge("T-05", "E", "F", 7.9, "Corredor Alto"),
        new Edge("T-06", "F", "D", 7.8, "Vía de Servicio"),
        new Edge("T-07", "A", "C", 6.6, "Camino Sierra"),
        new Edge("T-08", "C", "D", 7.5, "Ramal Centro"),
        new Edge("T-09", "B", "C", 4.1, "Conector Montaña"),
        new Edge("T-10", "E", "C", 9.4, "Desvío Sur"),
        new Edge("T-11", "C", "F", 6.1, "Enlace Elevado")
    );
    public List<Node> nodes() {return nodes;}
    public List<Edge> edges() {return edges;}
    public boolean hasNode(String id) {return nodes.stream().anyMatch(n -> n.id().equals(id));}
    public Edge edge(String id) {return edges.stream().filter(e -> e.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("Tramo desconocido: " + id));}
    public Snapshot snapshot() {return new Snapshot("SYNTHETIC", "Grafo didáctico. No corresponde a carreteras reales ni informa sobre su seguridad.",nodes,edges);}
    public Set<String> nodeIds() {return nodes.stream().map(Node::id).collect(Collectors.toSet());}
}
