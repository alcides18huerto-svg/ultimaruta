package pe.viaresiliente.desktop;

import java.util.List;
import java.util.Locale;

/** Comparación y exportación de escenarios sintéticos guardados. */
final class HistoryReport {
    private HistoryReport() {}

    static String compare(ScenarioHistory.Entry first, ScenarioHistory.Entry second) {
        var a = first.result(); var b = second.result();
        StringBuilder text = new StringBuilder("ÚLTIMA RUTA · COMPARACIÓN DE ESCENARIOS SINTÉTICOS\n\n");
        text.append(describe("A", first)).append('\n').append(describe("B", second)).append('\n');
        if (!first.networkVersion().equals(second.networkVersion()) || !a.origin().equals(b.origin()) || !a.destination().equals(b.destination())) {
            text.append("Los escenarios tienen red, origen o destino diferentes; no se calcula una diferencia de distancia.\n");
        } else if (!a.simulatedRoute().reachable() || !b.simulatedRoute().reachable()) {
            text.append("Diferencia de distancia no calculable: al menos un escenario no tiene ruta.\n");
        } else {
            text.append(String.format(Locale.ROOT, "Diferencia B − A: %+.2f km%n", b.simulatedRoute().distanceKm() - a.simulatedRoute().distanceKm()));
        }
        return text.toString();
    }

    private static String describe(String name, ScenarioHistory.Entry entry) {
        var r = entry.result();
        return name + ": " + entry.scenario() + " · " + entry.date() + " · " + entry.networkVersion()
                + "\nOrigen/destino: " + r.origin() + " → " + r.destination()
                + "\nCierres: " + (r.blockedEdges().isEmpty() ? "ninguno" : String.join(", ", r.blockedEdges()))
                + "\nRuta: " + (r.simulatedRoute().reachable() ? r.simulatedRoute().distanceKm() + " km · " + String.join(" → ", r.simulatedRoute().nodes()) : "sin ruta")
                + "\nNodos desconectados: " + (r.disconnectedNodes().isEmpty() ? "ninguno" : String.join(", ", r.disconnectedNodes())) + "\n";
    }

    static String csv(List<ScenarioHistory.Entry> entries) {
        StringBuilder out = new StringBuilder("id,fecha_utc,escenario,version_red,origen,destino,cierres,disponible,distancia_km,ruta,nodos_desconectados,procedencia\r\n");
        for (var entry : entries) {
            var r = entry.result();
            List<String> fields = List.of(entry.id(), entry.date(), entry.scenario(), entry.networkVersion(), r.origin(), r.destination(),
                    String.join(";", r.blockedEdges()), Boolean.toString(r.simulatedRoute().reachable()),
                    r.simulatedRoute().reachable() ? Double.toString(r.simulatedRoute().distanceKm()) : "",
                    String.join(";", r.simulatedRoute().nodes()), String.join(";", r.disconnectedNodes()), r.mode());
            out.append(fields.stream().map(HistoryReport::quote).collect(java.util.stream.Collectors.joining(","))).append("\r\n");
        }
        return out.toString();
    }

    private static String quote(String value) {
        // Evita que los programas de hojas de cálculo interpreten texto importado como fórmula.
        String safe = value.stripLeading().matches("^[=+@\\-].*") ? "'" + value : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
