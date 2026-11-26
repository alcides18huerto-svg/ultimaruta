package pe.viaresiliente.desktop;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.Scene;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ListCell;
import javafx.scene.image.ImageView;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.transform.Rotate;
import javafx.stage.Stage;
import pe.viaresiliente.roads.RoadNetwork;
import pe.viaresiliente.roads.SimulationService;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;

/** Native JavaFX preview; the existing desktop remains the default until parity. */
public final class FxPreview {
    private final SimulationService simulations = new SimulationService();
    private final RoadNetwork.Snapshot network = simulations.network();
    private final SqliteScenarioHistory history = new SqliteScenarioHistory(Path.of(System.getProperty("user.home"), ".viaresiliente", "scenarios.db"), Path.of(System.getProperty("user.home"), ".viaresiliente", "historial.json"));
    private final Map<String, MeshView> roads = new HashMap<>();
    private final Label status = text("Select endpoints and a closure, then run the scenario.", 14, Color.LIGHTGRAY);
    private final Label original = text("—", 23, Color.WHITE), alternative = text("—", 23, Color.WHITE);
    private final Label connectivity = text("—", 23, Color.WHITE), recommendation = text("No closure selected", 13, Color.LIGHTGRAY);
    private final ComboBox<String> origin = new ComboBox<>(), destination = new ComboBox<>(), closure = new ComboBox<>();
    private final Button run = new Button("Calculate scenario");
    private final Button openHistory = new Button("Open scenario history");
    private final Set<String> selectedClosures = new LinkedHashSet<>();
    private static final String RESTORED_CLOSURES = "Multiple saved closures";
    private boolean restoring;
    private final Rotate tilt = new Rotate(-45, Rotate.X_AXIS), turn = new Rotate(-12, Rotate.Z_AXIS);
    private double mouseX, mouseY;

    private FxPreview() {}

    public static void launch() { Platform.startup(() -> new FxPreview().show()); }

    private static Label text(String value, double size, Color color) {
        Label label = new Label(value); label.setTextFill(color); label.setFont(Font.font("System", FontWeight.NORMAL, size));
        label.setWrapText(true); return label;
    }

    private void show() {
        Stage stage = new Stage(); stage.setTitle("ÚLTIMA RUTA | Centro de Ingeniería Vial");
        BorderPane root = new BorderPane(); root.setStyle("-fx-background-color: #091a28;");
        VBox navigation = new VBox(14); navigation.setPadding(new Insets(24)); navigation.setPrefWidth(230);
        navigation.setStyle("-fx-background-color: #0d2737;");
        java.awt.image.BufferedImage logo = LogoAsset.whiteOnTransparent();
        javafx.scene.Node brand;
        if (logo != null) {
            ImageView image = new ImageView(SwingFXUtils.toFXImage(logo, null)); image.setFitWidth(190); image.setPreserveRatio(true); brand = image;
        } else brand = text("◈  ÚLTIMA RUTA", 21, Color.web("#70edda"));
        Label subtitle = text("Intelligent road resilience", 12, Color.LIGHTGRAY);
        Label scope = text("NATIVE JAVAFX PREVIEW\nSynthetic demonstration", 12, Color.web("#8cb2bd"));
        navigation.getChildren().addAll(brand, subtitle, scope); root.setLeft(navigation);

        VBox content = new VBox(14); content.setPadding(new Insets(20));
        Label title = text("Road simulation", 25, Color.WHITE);
        Label description = text("Synthetic network · illustrative relief · not for navigation", 13, Color.web("#e9bd6a"));
        HBox metrics = new HBox(12, card("ORIGINAL ROUTE", original), card("SCENARIO ROUTE", alternative), card("ACCESSIBLE NODES", connectivity));
        metrics.getChildren().forEach(node -> HBox.setHgrow(node, Priority.ALWAYS));
        StackPane visual = createVisual(); VBox.setVgrow(visual, Priority.ALWAYS);
        content.getChildren().addAll(title, description, metrics, visual, status); root.setCenter(content);

        VBox controls = new VBox(12); controls.setPadding(new Insets(22)); controls.setPrefWidth(240);
        controls.setStyle("-fx-background-color: #102d3e;");
        network.nodes().forEach(node -> { origin.getItems().add(node.id()); destination.getItems().add(node.id()); });
        origin.setValue("H"); destination.setValue("D"); closure.getItems().add("None");
        network.edges().forEach(edge -> closure.getItems().add(edge.id())); closure.setValue("None");
        origin.setMaxWidth(Double.MAX_VALUE); destination.setMaxWidth(Double.MAX_VALUE); closure.setMaxWidth(Double.MAX_VALUE);
        run.setMaxWidth(Double.MAX_VALUE); run.setStyle("-fx-background-color: #1a9f93; -fx-text-fill: white; -fx-font-weight: bold;");
        closure.valueProperty().addListener((o, old, value) -> {
            if (restoring) return;
            if (!RESTORED_CLOSURES.equals(value)) {
                selectedClosures.clear();
                if (value != null && !"None".equals(value)) selectedClosures.add(value);
                closure.getItems().remove(RESTORED_CLOSURES);
            }
            clearResult();
        });
        origin.valueProperty().addListener((o, old, value) -> clearResult());
        destination.valueProperty().addListener((o, old, value) -> clearResult());
        run.setOnAction(event -> calculate());
        openHistory.setMaxWidth(Double.MAX_VALUE); openHistory.setOnAction(event -> showHistory(stage));
        controls.getChildren().addAll(text("SCENARIO CONTROLS", 14, Color.web("#70edda")),
            text("Origin", 12, Color.WHITE), origin, text("Destination", 12, Color.WHITE), destination,
            text("Closed road", 12, Color.WHITE), closure, run, openHistory, text("RECOVERY PRIORITY", 12, Color.web("#70edda")), recommendation,
            text("Recovery priority is illustrative and does not assess repair feasibility.", 11, Color.LIGHTGRAY));
        root.setRight(controls);
        stage.setScene(new Scene(root, 1280, 780)); stage.setMinWidth(900); stage.setMinHeight(600); stage.show();
    }

    private VBox card(String caption, Label value) {
        VBox box = new VBox(8, text(caption, 11, Color.web("#9bbbc5")), value); box.setPadding(new Insets(14));
        box.setMaxWidth(Double.MAX_VALUE); box.setStyle("-fx-background-color: #123446; -fx-background-radius: 10;"); return box;
    }

    private void clearResult() {
        original.setText("—"); alternative.setText("—"); connectivity.setText("—");
        status.setText("Scenario changed. Calculate to update the results."); recommendation.setText("Calculate a scenario first.");
        paint(null);
    }

    private void calculate() {
        String from = origin.getValue(), to = destination.getValue();
        if (from == null || to == null || from.equals(to)) { status.setText("Choose different origin and destination nodes."); return; }
        List<String> closures = List.copyOf(selectedClosures);
        setBusy(true);
        status.setText("Calculating and saving scenario…");
        Task<SimulationService.ScenarioResult> task = new Task<>() {
            @Override protected SimulationService.ScenarioResult call() throws Exception {
                var result = simulations.simulateScenario(from, to, closures);
                history.save("JavaFX preview", result); return result;
            }
        };
        task.setOnSucceeded(event -> {
            displayResult(task.getValue(), "Scenario saved to local history"); setBusy(false);
        });
        task.setOnFailed(event -> { status.setText("Calculation or save failed: " + task.getException().getMessage());
            setBusy(false); });
        Thread worker = new Thread(task, "scenario-preview"); worker.setDaemon(true); worker.start();
    }

    private void setBusy(boolean busy) {
        run.setDisable(busy); openHistory.setDisable(busy); origin.setDisable(busy); destination.setDisable(busy); closure.setDisable(busy);
    }

    private void displayResult(SimulationService.ScenarioResult result, String message) {
        original.setText(result.normalRoute().reachable() ? result.normalRoute().distanceKm() + " km" : "No route");
        alternative.setText(result.simulatedRoute().reachable() ? result.simulatedRoute().distanceKm() + " km" : "No route");
        connectivity.setText((network.nodes().size() - result.disconnectedNodes().size()) + " / " + network.nodes().size());
        var options = simulations.recoveryOptions(result.origin(), result.destination(), Set.copyOf(result.blockedEdges()));
        recommendation.setText(options.isEmpty() ? "No closure selected" : "Reopen " + options.get(0).edgeId());
        status.setText(message + " · " + (result.simulatedRoute().reachable() ? String.join(" → ", result.simulatedRoute().nodes()) : "No route available"));
        paint(result);
    }

    private void showHistory(Stage owner) {
        Stage dialog = new Stage(); dialog.initOwner(owner); dialog.setTitle("ÚLTIMA RUTA | Scenario history");
        Label info = text("Loading saved scenarios…", 13, Color.LIGHTGRAY);
        ListView<ScenarioHistory.Entry> list = new ListView<>();
        list.setCellFactory(view -> new ListCell<>() {
            @Override protected void updateItem(ScenarioHistory.Entry entry, boolean empty) {
                super.updateItem(entry, empty);
                if (empty || entry == null) { setText(null); return; }
                var result = entry.result();
                setText(entry.date() + "  ·  " + entry.scenario() + "  ·  " + result.origin() + " → " + result.destination()
                    + "  ·  " + (result.blockedEdges().isEmpty() ? "No closures" : String.join(", ", result.blockedEdges())));
            }
        });
        Button restore = new Button("Restore selected scenario"); restore.setDisable(true);
        list.getSelectionModel().selectedItemProperty().addListener((o, old, value) -> restore.setDisable(value == null));
        restore.setOnAction(e -> {
            var entry = list.getSelectionModel().getSelectedItem();
            if (entry == null) return;
            var saved = entry.result();
            if (!"red-sintetica-1".equals(entry.networkVersion()) || !origin.getItems().contains(saved.origin())
                    || !destination.getItems().contains(saved.destination())
                    || saved.blockedEdges().stream().anyMatch(id -> !roads.containsKey(id))) {
                info.setText("This scenario is incompatible with the current network."); return;
            }
            restoring = true;
            try {
                origin.setValue(saved.origin()); destination.setValue(saved.destination());
                selectedClosures.clear(); selectedClosures.addAll(saved.blockedEdges());
                if (selectedClosures.size() > 1) {
                    if (!closure.getItems().contains(RESTORED_CLOSURES)) closure.getItems().add(RESTORED_CLOSURES);
                    closure.setValue(RESTORED_CLOSURES);
                } else closure.setValue(selectedClosures.isEmpty() ? "None" : selectedClosures.iterator().next());
            } finally { restoring = false; }
            displayResult(saved, "Restored saved scenario"); dialog.close();
        });
        VBox layout = new VBox(12, info, list, restore); layout.setPadding(new Insets(20)); layout.setStyle("-fx-background-color: #102d3e;");
        VBox.setVgrow(list, Priority.ALWAYS); dialog.setScene(new Scene(layout, 800, 450)); dialog.show();
        Task<List<ScenarioHistory.Entry>> task = new Task<>() { @Override protected List<ScenarioHistory.Entry> call() throws Exception { return history.list(); } };
        task.setOnSucceeded(e -> { list.getItems().setAll(task.getValue()); info.setText(task.getValue().size() + " saved scenarios · synthetic network"); });
        task.setOnFailed(e -> info.setText("Could not load history: " + task.getException().getMessage()));
        Thread worker = new Thread(task, "history-preview"); worker.setDaemon(true); worker.start();
    }

    private StackPane createVisual() {
        Group world = new Group(); world.getTransforms().addAll(tilt, turn);
        world.getChildren().add(Road3DPanel.terrain(network));
        Map<String,RoadNetwork.Node> nodes=new HashMap<>(); network.nodes().forEach(n -> nodes.put(n.id(),n));
        for(var edge:network.edges()) {
            var a=nodes.get(edge.from()); var b=nodes.get(edge.to());
            MeshView road=Road3DPanel.roadSurface(a,b); road.setOnMouseClicked(e -> { if (!run.isDisabled() && e.isStillSincePress()) closure.setValue(edge.id()); e.consume(); });
            roads.put(edge.id(),road); world.getChildren().add(road);
        }
        network.edges().stream().filter(edge -> edge.id().equals("T-02")).findFirst()
            .ifPresent(edge -> world.getChildren().add(Road3DPanel.illustrativeBridge(nodes.get(edge.from()),nodes.get(edge.to()))));
        if(nodes.containsKey("D")) world.getChildren().add(Road3DPanel.healthCenter(network,nodes.get("D")));
        paint(null); Group root=new Group(world,new AmbientLight(Color.WHITE));
        PerspectiveCamera camera=new PerspectiveCamera(true); camera.setNearClip(.1);camera.setFarClip(3000);camera.setTranslateZ(-900);
        SubScene scene=new SubScene(root,700,480,true,SceneAntialiasing.BALANCED); scene.setFill(Color.web("#b8d4d2"));scene.setCamera(camera);
        scene.setOnMousePressed(e -> {mouseX=e.getSceneX();mouseY=e.getSceneY();});
        scene.setOnMouseDragged(e -> {turn.setAngle(turn.getAngle()+(e.getSceneX()-mouseX)*.4);tilt.setAngle(Math.max(-75,Math.min(-15,tilt.getAngle()-(e.getSceneY()-mouseY)*.3)));mouseX=e.getSceneX();mouseY=e.getSceneY();});
        scene.setOnScroll(e -> camera.setTranslateZ(Math.max(-1500,Math.min(-400,camera.getTranslateZ()+e.getDeltaY()))));
        StackPane pane=new StackPane(scene); pane.setAlignment(Pos.CENTER); scene.widthProperty().bind(pane.widthProperty());scene.heightProperty().bind(pane.heightProperty());return pane;
    }

    private void paint(SimulationService.ScenarioResult result) {
        roads.forEach((id, road) -> {
            boolean blocked = result == null ? selectedClosures.contains(id) : result.blockedEdges().contains(id);
            Color color = blocked ? Color.INDIANRED : result != null && result.simulatedRoute().edges().contains(id) ? Color.TURQUOISE : Color.web("#59666a");
            road.setMaterial(new PhongMaterial(color));
        });
    }
}
