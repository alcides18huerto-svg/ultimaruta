package pe.viaresiliente.desktop;

import org.junit.jupiter.api.Test;
import pe.viaresiliente.roads.SimulationService;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class HistoryReportTest {
    @Test void comparesRoutesOnlyForMatchingEndpointsAndReachableResults() {
        var service = new SimulationService();
        var a = new ScenarioHistory.Entry("1", "2025-01-01", "Normal", "red-1", service.simulateScenario("H", "D", List.of()));
        var b = new ScenarioHistory.Entry("2", "2025-01-02", "Cierre", "red-1", service.simulateScenario("H", "D", List.of("T-03")));
        assertTrue(HistoryReport.compare(a,b).contains("+2.00 km"));
        var c = new ScenarioHistory.Entry("3", "2025-01-03", "Aislado", "red-1", service.simulateScenario("H", "D", List.of("T-03", "T-06", "T-08")));
        assertTrue(HistoryReport.compare(a,c).contains("no calculable"));
    }

    @Test void csvEscapesFieldsAndIncludesClosedRoads() {
        var result = new SimulationService().simulateScenario("H", "D", List.of("T-03"));
        var entry = new ScenarioHistory.Entry("1", "2025-01-01", "=prueba, \"texto\"", "red-1", result);
        String csv = HistoryReport.csv(List.of(entry));
        assertTrue(csv.contains("\"'=prueba, \"\"texto\"\"\""));
        assertTrue(csv.contains("\"T-03\""));
        assertTrue(csv.contains("\"SYNTHETIC\""));
    }
}
