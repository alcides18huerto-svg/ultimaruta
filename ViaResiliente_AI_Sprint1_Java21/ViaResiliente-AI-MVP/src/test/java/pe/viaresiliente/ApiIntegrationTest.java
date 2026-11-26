package pe.viaresiliente;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {
    @Autowired MockMvc mvc;

    @Test void scenarioApiReportsDisconnectedDestination() throws Exception {
        mvc.perform(post("/api/scenarios").contentType(MediaType.APPLICATION_JSON)
                .content("{\"origin\":\"H\",\"destination\":\"D\",\"blockedEdges\":[\"T-03\",\"T-06\",\"T-08\"]}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.simulatedRoute.reachable").value(false))
            .andExpect(jsonPath("$.disconnectedNodes[0]").value("D"));
    }

    @Test void simulationAndValidationAreExposedAsJson() throws Exception {
        mvc.perform(get("/api/simulate").param("origin", "H").param("destination", "D").param("blockedEdge", "T-03"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.normalRoute.distanceKm").value(19.3))
            .andExpect(jsonPath("$.simulatedRoute.distanceKm").value(21.3))
            .andExpect(jsonPath("$.additionalKm").value(2.0));
        mvc.perform(get("/api/simulate").param("origin", "H").param("destination", "H"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").exists());
    }

    @Test void syntheticEvaluationAndClassifierAreAvailable() throws Exception {
        mvc.perform(get("/api/ml/evaluation")).andExpect(status().isOk())
            .andExpect(jsonPath("$.dataOrigin").value("SYNTHETIC"))
            .andExpect(jsonPath("$.evaluatedExamples").value(12))
            .andExpect(jsonPath("$.confusionMatrix.INTERRUMPIDO").exists());
        mvc.perform(post("/api/ml/classify").contentType(MediaType.APPLICATION_JSON)
                .content("{\"evento\":\"DESLIZAMIENTO\",\"lluvia\":\"ALTA\",\"pendiente\":\"ALTA\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.predictedClass").value("INTERRUMPIDO"));
        mvc.perform(post("/api/ml/classify").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").exists());
    }
}
