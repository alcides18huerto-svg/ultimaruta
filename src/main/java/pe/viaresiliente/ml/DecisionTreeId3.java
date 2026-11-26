package pe.viaresiliente.ml;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Implementación educativa de ID3, con atributos categóricos. Sin dependencias externas. */
public final class DecisionTreeId3 {
    public record Example(Map<String,String> features, String label) {}
    public record Prediction(String predictedLabel,List<String> decisions) {}
    private static final class Node {
        final String majority;
        final String label;
        final String splitFeature;
        final Map<String,Node> children;
        Node(String majority,String label,String splitFeature,Map<String,Node> children){
            this.majority=majority;this.label=label;this.splitFeature=splitFeature;this.children=children;
        }
    }
    private Node root;
    private int trainingCount;
    public void train(List<Example> samples, List<String> attributes){
        if (samples.isEmpty()) throw new IllegalArgumentException("Faltan muestras de entrenamiento.");
        trainingCount=samples.size();
        root=build(samples,List.copyOf(attributes));
    }
    private Node build(List<Example> samples,List<String> remaining){
        String majority = samples.stream().collect(Collectors.groupingBy(Example::label,Collectors.counting()))
            .entrySet().stream().sorted(Comparator.<Map.Entry<String,Long>>comparingLong(Map.Entry::getValue).reversed().thenComparing(Map.Entry::getKey))
            .findFirst().orElseThrow().getKey();
        long unique=samples.stream().map(Example::label).distinct().count();
        if (unique==1 || remaining.isEmpty()) return new Node(majority,majority,null,Map.of());
        double base=entropy(samples);
        String best=null;double bestGain=0.0;
        for(String feature:remaining){
            double after=samples.stream().collect(Collectors.groupingBy(s->s.features().get(feature))).values().stream()
              .mapToDouble(part->((double)part.size()/samples.size())*entropy(part)).sum();
            double gain=base-after;
            if(gain>bestGain+1e-9){best=feature;bestGain=gain;}
        }
        if(best==null)return new Node(majority,majority,null,Map.of());
        final String selected=best;
        Map<String,Node> branches=new TreeMap<>();
        Map<String,List<Example>> groups=samples.stream().collect(Collectors.groupingBy(s->s.features().get(selected)));
        List<String> next=remaining.stream().filter(a->!a.equals(selected)).toList();
        groups.forEach((value,group)->branches.put(value,build(group,next)));
        return new Node(majority,null,selected,branches);
    }
    public Prediction predict(Map<String,String> features){
        if(root==null)throw new IllegalStateException("Árbol no entrenado.");
        List<String> trace=new ArrayList<>(); Node n=root;
        while(n.splitFeature!=null){
            String value=features.get(n.splitFeature);
            trace.add(n.splitFeature+" = "+value);
            Node next=n.children.get(value);
            if(next==null){trace.add("Valor no visto: se utiliza la clase mayoritaria del nodo.");break;}
            n=next;
        }
        return new Prediction(n.label==null?n.majority:n.label,trace);
    }
    public int trainingCount(){return trainingCount;}
    public static double entropy(List<Example> samples){
        Map<String,Long> count=samples.stream().collect(Collectors.groupingBy(Example::label,Collectors.counting()));
        return count.values().stream().mapToDouble(n->{double p=(double)n/samples.size();return -p*(Math.log(p)/Math.log(2));}).sum();
    }
}
