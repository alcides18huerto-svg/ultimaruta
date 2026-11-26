package pe.viaresiliente.ml;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Entrenamiento experimental categórico con separación cronológica por fecha. */
public final class ExperimentalTraining {
    private static final List<String> FEATURES = List.of("evento", "lluvia", "pendiente");
    public static final List<String> LABELS = List.of("OPERATIVO", "RESTRINGIDO", "INTERRUMPIDO");
    private record Row(LocalDate date, String segment, DecisionTreeId3.Example example) {}
    public record Metrics(int support, int correct, int predicted, double precision, double recall, double f1) {}
    public record Result(DecisionTreeId3 model, int total, int duplicates, int trainingCount, int testCount,
                         LocalDate trainingEnd, LocalDate testStart, double accuracy,
                         Map<String, Map<String, Integer>> matrix, Map<String, Metrics> metrics) {}

    public Result train(Path csv) throws IOException {
        List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
        if (lines.isEmpty()) throw new IllegalArgumentException("El CSV está vacío.");
        List<String> header = parse(lines.get(0).replaceFirst("^\uFEFF", ""));
        List<String> required = List.of("fecha", "tramo", "evento", "lluvia", "pendiente", "estado");
        if (!header.stream().map(s -> s.trim().toLowerCase(Locale.ROOT)).toList().equals(required))
            throw new IllegalArgumentException("Cabecera requerida: fecha,tramo,evento,lluvia,pendiente,estado");
        List<Row> rows = new ArrayList<>(); Set<Row> unique = new HashSet<>(); int duplicates = 0;
        Map<String, String> observed = new HashMap<>();
        for (int i=1; i<lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            try {
                List<String> cells = parse(lines.get(i));
                if (cells.size()!=6) throw new IllegalArgumentException("se esperan seis columnas");
                LocalDate date = LocalDate.parse(cells.get(0).trim());
                String segment = cells.get(1).trim();
                String event = normalize(cells.get(2)), rain = normalize(cells.get(3)), slope = normalize(cells.get(4)), label = normalize(cells.get(5));
                if (segment.isBlank() || !Set.of("DESLIZAMIENTO", "INUNDACION", "MANTENIMIENTO").contains(event)
                        || !Set.of("ALTA", "BAJA").contains(rain) || !Set.of("ALTA", "BAJA").contains(slope) || !LABELS.contains(label))
                    throw new IllegalArgumentException("tramo vacío o categoría no admitida");
                Row row = new Row(date, segment, new DecisionTreeId3.Example(Map.of("evento",event,"lluvia",rain,"pendiente",slope),label));
                if (!unique.add(row)) { duplicates++; continue; }
                String key = date + "\u0000" + segment;
                if (observed.putIfAbsent(key, label) != null) throw new IllegalArgumentException("más de una observación para el mismo tramo y fecha");
                rows.add(row);
            } catch (DateTimeParseException ex) { throw new IllegalArgumentException("Línea " + (i+1) + ": fecha inválida (use AAAA-MM-DD).", ex); }
            catch (IllegalArgumentException ex) { throw new IllegalArgumentException("Línea " + (i+1) + ": " + ex.getMessage(), ex); }
        }
        if (rows.size()<10) throw new IllegalArgumentException("Se necesitan al menos 10 observaciones únicas.");
        rows.sort(Comparator.comparing(Row::date));
        List<LocalDate> dates = rows.stream().map(Row::date).distinct().toList();
        if (dates.size()<2) throw new IllegalArgumentException("Se requieren al menos dos fechas distintas para la prueba temporal.");
        LocalDate cutoff = dates.get(Math.min(dates.size()-1, Math.max(1, (int)Math.floor(dates.size()*.8))));
        List<Row> training = rows.stream().filter(r -> r.date().isBefore(cutoff)).toList();
        List<Row> test = rows.stream().filter(r -> !r.date().isBefore(cutoff)).toList();
        if (training.stream().map(r -> r.example().label()).distinct().count()<2)
            throw new IllegalArgumentException("El periodo de entrenamiento debe contener al menos dos clases observadas.");
        DecisionTreeId3 model = new DecisionTreeId3(); model.train(training.stream().map(Row::example).toList(), FEATURES);
        Map<String, Map<String,Integer>> matrix = new LinkedHashMap<>();
        for (String label : LABELS) { Map<String,Integer> row = new LinkedHashMap<>(); for (String predicted : LABELS) row.put(predicted, 0); matrix.put(label,row); }
        for (Row row : test) matrix.get(row.example().label()).merge(model.predict(row.example().features()).predictedLabel(),1,Integer::sum);
        Map<String,Metrics> metrics = new LinkedHashMap<>(); int totalCorrect=0;
        for (String label : LABELS) {
            int correct=matrix.get(label).get(label), support=matrix.get(label).values().stream().mapToInt(Integer::intValue).sum();
            int predicted=LABELS.stream().mapToInt(actual -> matrix.get(actual).get(label)).sum();
            double precision=predicted==0?0:(double)correct/predicted, recall=support==0?0:(double)correct/support;
            double f1=precision+recall==0?0:2*precision*recall/(precision+recall);
            metrics.put(label,new Metrics(support,correct,predicted,precision,recall,f1)); totalCorrect+=correct;
        }
        return new Result(model,rows.size(),duplicates,training.size(),test.size(),training.get(training.size()-1).date(),cutoff,
                (double)totalCorrect/test.size(),matrix,metrics);
    }

    private static String normalize(String value) { return value.trim().toUpperCase(Locale.ROOT); }
    private static List<String> parse(String line) {
        List<String> cells = new ArrayList<>(); StringBuilder cell = new StringBuilder(); boolean quoted=false, closed=false;
        for (int i=0;i<line.length();i++) {
            char c=line.charAt(i);
            if (quoted) { if (c=='"') { if (i+1<line.length() && line.charAt(i+1)=='"') { cell.append('"'); i++; } else { quoted=false; closed=true; } } else cell.append(c); }
            else if (c==',') { cells.add(cell.toString()); cell.setLength(0); closed=false; }
            else if (c=='"' && cell.length()==0 && !closed) quoted=true;
            else if (closed || c=='"') throw new IllegalArgumentException("CSV mal formado");
            else cell.append(c);
        }
        if (quoted) throw new IllegalArgumentException("CSV con comillas sin cerrar o campo multilínea");
        cells.add(cell.toString()); return cells;
    }
}
