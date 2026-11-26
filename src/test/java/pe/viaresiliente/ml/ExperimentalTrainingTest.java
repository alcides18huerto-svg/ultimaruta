package pe.viaresiliente.ml;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class ExperimentalTrainingTest {
    @TempDir Path dir;

    @Test void trainsOnlyEarlierDatesAndEvaluatesLaterObservations() throws Exception {
        StringBuilder csv = new StringBuilder("fecha,tramo,evento,lluvia,pendiente,estado\n");
        for (int i=1;i<=10;i++) {
            boolean rain=i%2==0;
            csv.append(String.format("2025-01-%02d,T-%02d,INUNDACION,%s,ALTA,%s%n", i,i,rain?"ALTA":"BAJA",rain?"INTERRUMPIDO":"OPERATIVO"));
        }
        Path file=dir.resolve("records.csv"); Files.writeString(file,csv);
        var result=new ExperimentalTraining().train(file);
        assertEquals(8,result.trainingCount()); assertEquals(2,result.testCount());
        assertTrue(result.trainingEnd().isBefore(result.testStart()));
        assertEquals(1.0,result.accuracy());
        assertEquals(1,result.matrix().get("INTERRUMPIDO").get("INTERRUMPIDO"));
        assertEquals(1,result.metrics().get("OPERATIVO").support());
    }

    @Test void rejectsConflictingObservationsAndInvalidDates() throws Exception {
        Path file=dir.resolve("invalid.csv");
        Files.writeString(file,"fecha,tramo,evento,lluvia,pendiente,estado\n2025-02-30,T-01,INUNDACION,ALTA,ALTA,OPERATIVO\n");
        assertTrue(assertThrows(IllegalArgumentException.class,() -> new ExperimentalTraining().train(file)).getMessage().contains("fecha inválida"));
        Files.writeString(file,"fecha,tramo,evento,lluvia,pendiente,estado\n2025-02-01,T-01,INUNDACION,ALTA,ALTA,OPERATIVO\n2025-02-01,T-01,INUNDACION,ALTA,ALTA,INTERRUMPIDO\n");
        assertTrue(assertThrows(IllegalArgumentException.class,() -> new ExperimentalTraining().train(file)).getMessage().contains("misma") ||
                assertThrows(IllegalArgumentException.class,() -> new ExperimentalTraining().train(file)).getMessage().contains("mismo"));
    }
}
