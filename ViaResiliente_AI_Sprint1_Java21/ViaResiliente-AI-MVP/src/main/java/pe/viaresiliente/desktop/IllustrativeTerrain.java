package pe.viaresiliente.desktop;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import pe.viaresiliente.roads.RoadNetwork;

/** Procedural visual relief in scene units; it is not a DEM or a geographic measurement. */
final class IllustrativeTerrain {
    private final RoadNetwork.Snapshot network;
    private final Map<String, RoadNetwork.Node> nodes;

    IllustrativeTerrain(RoadNetwork.Snapshot network) {
        this.network = network;
        this.nodes = network.nodes().stream().collect(Collectors.toMap(RoadNetwork.Node::id, Function.identity()));
    }

    double height(double x, double y) {
        double nearest = Double.POSITIVE_INFINITY;
        for (var edge : network.edges()) {
            var a = nodes.get(edge.from()); var b = nodes.get(edge.to());
            double ax = (a.x() - 450) * .7, ay = (a.y() - 300) * .7;
            double dx = (b.x() - a.x()) * .7, dy = (b.y() - a.y()) * .7;
            double t = Math.max(0, Math.min(1, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)));
            nearest = Math.min(nearest, Math.hypot(x - ax - t * dx, y - ay - t * dy));
        }
        // A level corridor keeps the existing illustrative graph and vehicle playback aligned.
        double clearance = Math.max(0, Math.min(1, (nearest - 27) / 65));
        double relief = 30 + 30 * Math.pow(Math.sin(x * .012 + Math.cos(y * .013)), 2)
            + 22 * Math.pow(Math.cos(y * .018 - x * .005), 2);
        return 15 - clearance * relief;
    }
}
