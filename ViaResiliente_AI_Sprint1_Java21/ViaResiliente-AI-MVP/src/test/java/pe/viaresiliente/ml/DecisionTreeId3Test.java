package pe.viaresiliente.ml;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class DecisionTreeId3Test {
    @Test void entropyOfBalancedClassesIsOne(){
        var samples=List.of(new DecisionTreeId3.Example(Map.of("x","a"),"A"),
            new DecisionTreeId3.Example(Map.of("x","b"),"B"));
        assertEquals(1.0,DecisionTreeId3.entropy(samples),1e-9);
    }
    @Test void learnsCategoricalSplit(){
        var samples=List.of(new DecisionTreeId3.Example(Map.of("x","rain"),"BLOCKED"),
            new DecisionTreeId3.Example(Map.of("x","dry"),"OPEN"));
        DecisionTreeId3 model=new DecisionTreeId3();model.train(samples,List.of("x"));
        assertEquals("BLOCKED",model.predict(Map.of("x","rain")).predictedLabel());
        assertEquals("OPEN",model.predict(Map.of("x","dry")).predictedLabel());
    }
}
