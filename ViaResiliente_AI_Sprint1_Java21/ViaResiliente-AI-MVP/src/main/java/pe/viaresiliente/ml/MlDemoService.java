package pe.viaresiliente.ml;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class MlDemoService {
    public record MlStatus(String stage, String dataOrigin, int syntheticTrainingExamples,
                           String algorithm, boolean externallyValidated, String warning) {}
    public record Classification(String stage,String predictedClass,List<String> decisionPath,
                                 String dataOrigin,boolean externallyValidated,String warning) {}
    public record Evaluation(String method, String dataOrigin, int evaluatedExamples, int correct,
                             double accuracy, Map<String,Map<String,Integer>> confusionMatrix, String warning) {}
    private final DecisionTreeId3 id3 = new DecisionTreeId3();
    private final int examples;
    private final List<DecisionTreeId3.Example> uniqueExamples;
    private final List<DecisionTreeId3.Example> trainingExamples;
    public MlDemoService(){
        // Combinaciones DIDÁCTICAS creadas para mostrar ID3, NO datos del MTC.
        String[][] rows={
            {"DESLIZAMIENTO","ALTA","ALTA","INTERRUMPIDO"},
            {"DESLIZAMIENTO","ALTA","BAJA","INTERRUMPIDO"},
            {"DESLIZAMIENTO","BAJA","ALTA","RESTRINGIDO"},
            {"DESLIZAMIENTO","BAJA","BAJA","RESTRINGIDO"},
            {"INUNDACION","ALTA","ALTA","INTERRUMPIDO"},
            {"INUNDACION","ALTA","BAJA","RESTRINGIDO"},
            {"INUNDACION","BAJA","ALTA","RESTRINGIDO"},
            {"INUNDACION","BAJA","BAJA","OPERATIVO"},
            {"MANTENIMIENTO","ALTA","ALTA","RESTRINGIDO"},
            {"MANTENIMIENTO","ALTA","BAJA","RESTRINGIDO"},
            {"MANTENIMIENTO","BAJA","ALTA","OPERATIVO"},
            {"MANTENIMIENTO","BAJA","BAJA","OPERATIVO"},
            {"DESLIZAMIENTO","ALTA","ALTA","INTERRUMPIDO"},
            {"INUNDACION","BAJA","BAJA","OPERATIVO"},
            {"MANTENIMIENTO","BAJA","BAJA","OPERATIVO"},
            {"DESLIZAMIENTO","BAJA","ALTA","RESTRINGIDO"}
        };
        List<DecisionTreeId3.Example> training = new ArrayList<>();
        for(String[] r:rows)training.add(new DecisionTreeId3.Example(Map.of("evento",r[0],"lluvia",r[1],"pendiente",r[2]),r[3]));
        examples=training.size();trainingExamples=List.copyOf(training);uniqueExamples=training.stream().distinct().toList();id3.train(training,List.of("evento","lluvia","pendiente"));
    }
    public List<DecisionTreeId3.Example> trainingExamples(){return trainingExamples;}
    public Evaluation evaluate(){
        List<String> labels=List.of("INTERRUMPIDO","OPERATIVO","RESTRINGIDO");
        Map<String,Map<String,Integer>> matrix=new LinkedHashMap<>();
        for(String label:labels){Map<String,Integer> row=new LinkedHashMap<>();for(String predicted:labels)row.put(predicted,0);matrix.put(label,row);}
        int correct=0;
        for(int i=0;i<uniqueExamples.size();i++){
            var heldOut=uniqueExamples.get(i);
            var training=new ArrayList<>(uniqueExamples);training.remove(i);
            var model=new DecisionTreeId3();model.train(training,List.of("evento","lluvia","pendiente"));
            String predicted=model.predict(heldOut.features()).predictedLabel();
            matrix.get(heldOut.label()).merge(predicted,1,Integer::sum);
            if(heldOut.label().equals(predicted))correct++;
        }
        return new Evaluation("Leave-one-out sobre combinaciones únicas", "SYNTHETIC",uniqueExamples.size(),correct,
            (double)correct/uniqueExamples.size(),matrix,"Evaluación educativa en datos inventados; no mide desempeño en carreteras reales.");
    }
    public MlStatus info(){return new MlStatus("EDUCATIONAL_DEMO","SYNTHETIC",examples,"ID3 (Java puro)",false,
            "Solo demuestra el algoritmo. No ha sido evaluado con registros reales ni predice emergencias futuras.");}
    public Classification classify(String evento,String lluvia,String pendiente){
        String e=normalize(evento),l=normalize(lluvia),p=normalize(pendiente);
        if(!Set.of("DESLIZAMIENTO","INUNDACION","MANTENIMIENTO").contains(e)
            || !Set.of("ALTA","BAJA").contains(l) || !Set.of("ALTA","BAJA").contains(p))
            throw new IllegalArgumentException("Valores válidos: evento DESLIZAMIENTO/INUNDACION/MANTENIMIENTO, lluvia y pendiente ALTA/BAJA.");
        DecisionTreeId3.Prediction pred=id3.predict(Map.of("evento",e,"lluvia",l,"pendiente",p));
        return new Classification("EDUCATIONAL_DEMO",pred.predictedLabel(),pred.decisions(),"SYNTHETIC",false,
            "Clasificación educativa con datos inventados; NO es una estimación de seguridad vial real.");
    }
    private String normalize(String s){return s==null?"":s.trim().toUpperCase(Locale.ROOT);}
}
