package pe.viaresiliente.desktop;

import javafx.application.Platform;
import javafx.application.ConditionalFeature;
import javafx.animation.AnimationTimer;
import javafx.embed.swing.JFXPanel;
import javafx.scene.*;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.image.WritableImage;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.Sphere;
import javafx.scene.shape.StrokeType;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.CullFace;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.transform.Rotate;
import pe.viaresiliente.roads.RoadNetwork;
import pe.viaresiliente.roads.SimulationService;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.BiConsumer;

/** Vista JavaFX 3D incrustada en Swing; el grafo sigue siendo la fuente de la geometría vial. */
final class Road3DPanel extends JPanel {
    private final RoadNetwork.Snapshot network;
    private final Map<String, MeshView> roads = new HashMap<>();
    private volatile SimulationService.ScenarioResult result;
    private volatile java.util.Set<String> pendingBlocked = java.util.Set.of();
    private final Map<String, Box> barriers = new HashMap<>();
    private volatile Consumer<String> onRoadSelected = id -> {};
    private volatile Consumer<String> onRoadHovered = id -> {};
    private volatile BiConsumer<String, Boolean> onNodeSelected = (id, destination) -> {};
    private final Map<String, Cylinder> nodeMarkers = new HashMap<>();
    private volatile String originId, destinationId;
    private volatile double playbackSpeed = 1.0;
    private final java.util.List<Group> vehicles = new java.util.ArrayList<>();
    private final java.util.List<RoutePlayback> playbacks = new java.util.ArrayList<>();
    private volatile boolean autoStart;
    private double animationTime;
    private boolean playing;
    private AnimationTimer timer;
    private final Rotate tilt = new Rotate(-48, Rotate.X_AXIS), turn = new Rotate(-12, Rotate.Z_AXIS);
    private double mouseX, mouseY;
    private PerspectiveCamera camera;

    Road3DPanel(RoadNetwork.Snapshot network) {
        super(new BorderLayout()); this.network = network;
        setPreferredSize(new Dimension(600, 390)); setMinimumSize(new Dimension(250, 200));
        if (GraphicsEnvironment.isHeadless()) { add(new JLabel("3D view requires a graphical environment"), BorderLayout.CENTER); return; }
        try {
            JFXPanel panel = new JFXPanel(); add(panel, BorderLayout.CENTER);
            Platform.runLater(() -> { try { build(panel); } catch (RuntimeException error) {
                panel.setScene(new Scene(new StackPane(new javafx.scene.text.Text("Error starting 3D view: " + error.getMessage())),600,390));
            }});
        } catch (RuntimeException | LinkageError error) {
            add(new JLabel("Could not start JavaFX 3D: " + error.getMessage()), BorderLayout.CENTER);
        }
    }

    private static PhongMaterial material(String color) { return new PhongMaterial(Color.web(color)); }
    private static double x(RoadNetwork.Node node) { return (node.x() - 450) * .7; }
    private static double y(RoadNetwork.Node node) { return (node.y() - 300) * .7; }

    private void build(JFXPanel panel) {
        if (!Platform.isSupported(ConditionalFeature.SCENE3D)) {
            panel.setScene(new Scene(new StackPane(new javafx.scene.text.Text("3D graphics are not available on this computer")), 600, 390));
            return;
        }
        Group root = new Group(), world = new Group(); root.getChildren().add(world);
        world.getTransforms().addAll(tilt, turn);
        world.getChildren().add(terrain(network));
        Map<String, RoadNetwork.Node> nodes = new HashMap<>();
        for (var node : network.nodes()) nodes.put(node.id(), node);
        for (var edge : network.edges()) {
            var a = nodes.get(edge.from()); var b = nodes.get(edge.to());
            double dx=x(b)-x(a), dy=y(b)-y(a), length=Math.hypot(dx,dy);
            Box shoulder = new Box(length, 20, 2); shoulder.setTranslateX((x(a)+x(b))/2); shoulder.setTranslateY((y(a)+y(b))/2); shoulder.setTranslateZ(9.5);
            shoulder.setRotationAxis(Rotate.Z_AXIS); shoulder.setRotate(Math.toDegrees(Math.atan2(dy,dx))); shoulder.setMaterial(material("#b8b5a8")); shoulder.setMouseTransparent(true); world.getChildren().add(shoulder);
            MeshView road = roadSurface(a, b); road.setMaterial(material("#59666a"));
            road.setOnMouseClicked(event -> { if (event.isStillSincePress()) SwingUtilities.invokeLater(() -> onRoadSelected.accept(edge.id())); });
            road.setOnMouseEntered(event -> { road.setMaterial(material("#e3a447")); SwingUtilities.invokeLater(() -> onRoadHovered.accept(edge.id())); });
            road.setOnMouseExited(event -> paintResult());
            roads.put(edge.id(),road); world.getChildren().add(road);
            for (double offset=-length/2+18;offset<length/2-12;offset+=22) {
                double angle=Math.atan2(dy,dx);
                Box line = new Box(10,1,1); line.setTranslateX((x(a)+x(b))/2+Math.cos(angle)*offset); line.setTranslateY((y(a)+y(b))/2+Math.sin(angle)*offset); line.setTranslateZ(4.9);
                line.setRotationAxis(Rotate.Z_AXIS); line.setRotate(Math.toDegrees(angle)); line.setMaterial(material("#edf1e7")); line.setMouseTransparent(true); world.getChildren().add(line);
            }
            Box barrier=new Box(4,18,10); barrier.setTranslateX((x(a)+x(b))/2); barrier.setTranslateY((y(a)+y(b))/2); barrier.setTranslateZ(0); barrier.setRotationAxis(Rotate.Z_AXIS); barrier.setRotate(Math.toDegrees(Math.atan2(dy,dx))); barrier.setMaterial(material("#ffbb42")); barrier.setMouseTransparent(true); barrier.setVisible(false); barriers.put(edge.id(),barrier); world.getChildren().add(barrier);
        }
        var bridgeEdge = network.edges().stream().filter(edge -> edge.id().equals("T-02")).findFirst().orElse(null);
        if (bridgeEdge != null) world.getChildren().add(illustrativeBridge(nodes.get(bridgeEdge.from()), nodes.get(bridgeEdge.to())));
        if (nodes.containsKey("D")) world.getChildren().add(healthCenter(network, nodes.get("D")));
        for (var node : network.nodes()) {
            Cylinder marker = new Cylinder(7, 5); marker.setRotationAxis(Rotate.X_AXIS); marker.setRotate(90);
            marker.setTranslateX(x(node)); marker.setTranslateY(y(node)); marker.setTranslateZ(3); marker.setMaterial(material("#009f92"));
            marker.setOnMouseClicked(event -> { if(event.isStillSincePress()){boolean destination=event.isShiftDown(); SwingUtilities.invokeLater(() -> onNodeSelected.accept(node.id(), destination)); event.consume();} });
            nodeMarkers.put(node.id(),marker); world.getChildren().add(marker);
            javafx.scene.text.Text text = new javafx.scene.text.Text(node.id() + " · " + DesktopApplication.english(node.name()));
            text.setFont(Font.font("SansSerif", FontWeight.BOLD, 12));
            text.setFill(Color.web("#163a49")); text.setStroke(Color.web("#f5faf4"));
            text.setStrokeWidth(2.5); text.setStrokeType(StrokeType.OUTSIDE);
            text.setTranslateX(x(node)-20); text.setTranslateY(y(node)-12); text.setTranslateZ(-6); text.setMouseTransparent(true); world.getChildren().add(text);
        }
        // Volúmenes, cubiertas y vegetación generados directamente con geometría JavaFX.
        IllustrativeTerrain relief = new IllustrativeTerrain(network);
        for (int i=0;i<9;i++) {
            double bx=-320+i*80, by=i%2==0?-205:205, h=35+(i%4)*12;
            double groundZ = relief.height(bx, by);
            Box building = new Box(38, 32, h); building.setTranslateX(bx); building.setTranslateY(by); building.setTranslateZ(groundZ-h/2);
            building.setMaterial(material(i%2==0?"#d8d1bd":"#becbd0")); world.getChildren().add(building);
            Box roof = new Box(42, 36, 4); roof.setTranslateX(bx); roof.setTranslateY(by); roof.setTranslateZ(groundZ-h-2);
            roof.setMaterial(material(i%2==0?"#865f50":"#637c82")); world.getChildren().add(roof);
            for (int floor=0; floor<(int)(h/16); floor++) for (int column=-1; column<=1; column++) {
                Box window = new Box(7, 1, 8); window.setTranslateX(bx+column*11); window.setTranslateY(by-16.5); window.setTranslateZ(groundZ-9-floor*15);
                window.setMaterial(material("#789fa8")); window.setMouseTransparent(true); world.getChildren().add(window);
            }
            double tx=bx+28, ty=by*.83;
            Cylinder trunk = new Cylinder(2.5, 18); trunk.setRotationAxis(Rotate.X_AXIS); trunk.setRotate(90);
            double treeGround = relief.height(tx, ty);
            trunk.setTranslateX(tx); trunk.setTranslateY(ty); trunk.setTranslateZ(treeGround-9); trunk.setMaterial(material("#70533c")); world.getChildren().add(trunk);
            Sphere canopy = new Sphere(13); canopy.setTranslateX(tx); canopy.setTranslateY(ty); canopy.setTranslateZ(treeGround-27);
            canopy.setMaterial(material(i%2==0?"#477e50":"#5b905c")); world.getChildren().add(canopy);
        }
        for (String color : new String[]{"#f2b705", "#d63535", "#135fc5"}) {
            Group car = new Group(); Box body = new Box(17, 9, 5); body.setMaterial(material(color));
            Box cabin = new Box(8, 8, 4); cabin.setTranslateZ(-4); cabin.setMaterial(material("#315b72"));
            car.getChildren().addAll(body, cabin);
            for (double wx : new double[]{-5, 5}) for (double wy : new double[]{-4.5, 4.5}) {
                Box wheel = new Box(4, 2, 3); wheel.setMaterial(material("#15242d")); wheel.setTranslateX(wx);wheel.setTranslateY(wy);wheel.setTranslateZ(2);car.getChildren().add(wheel);
            }
            car.setTranslateZ(0); car.setVisible(false); car.setMouseTransparent(true); vehicles.add(car); world.getChildren().add(car);
        }
        AmbientLight ambient = new AmbientLight(Color.color(.72,.72,.72));
        PointLight light = new PointLight(Color.WHITE); light.setTranslateX(-200); light.setTranslateY(-250); light.setTranslateZ(-600); root.getChildren().addAll(ambient,light);
        camera = new PerspectiveCamera(true); camera.setNearClip(.1); camera.setFarClip(3000); camera.setTranslateZ(-900);
        SubScene sub = new SubScene(root, 600, 390, true, SceneAntialiasing.BALANCED); sub.setFill(Color.web("#d5e8e5")); sub.setCamera(camera);
        StackPane pane = new StackPane(sub); sub.widthProperty().bind(pane.widthProperty()); sub.heightProperty().bind(pane.heightProperty());
        sub.setOnMousePressed(event -> {mouseX=event.getSceneX(); mouseY=event.getSceneY();});
        sub.setOnMouseDragged(event -> {turn.setAngle(turn.getAngle()+(event.getSceneX()-mouseX)*.4); tilt.setAngle(Math.max(-75,Math.min(-15,tilt.getAngle()-(event.getSceneY()-mouseY)*.3))); mouseX=event.getSceneX();mouseY=event.getSceneY();});
        sub.setOnScroll(event -> camera.setTranslateZ(Math.max(-1500,Math.min(-400,camera.getTranslateZ()+event.getDeltaY()))));
        panel.setScene(new Scene(pane,600,390,true));
        timer=new AnimationTimer() { private long last;
            @Override public void handle(long now) { if(!playing || playbacks.isEmpty()) {last=0;return;} if(last==0){last=now;return;}
                double elapsed=Math.min((now-last)/1_000_000_000.0,.1)*playbackSpeed;last=now;
                double previous = animationTime; animationTime += elapsed; boolean allFinished = true;
                for (int i=0; i<vehicles.size(); i++) {
                    double delay = i * 1.2;
                    if (animationTime < delay) { allFinished=false; continue; }
                    double activeElapsed = animationTime - Math.max(previous, delay);
                    var playback = playbacks.get(i);
                    var position = playback.advance(activeElapsed * 55);
                    Group car=vehicles.get(i); car.setVisible(!position.finished()); updateVehicle(car,position);
                    if (!position.finished()) allFinished=false;
                }
                if(allFinished) playing=false;
            }
        };timer.start(); prepareResult();
    }

    /** Illustrative bridge and stream; visual geometry is not a geographic survey. */
    static Group illustrativeBridge(RoadNetwork.Node a, RoadNetwork.Node b) {
        Group bridge = new Group(); double ax=x(a), ay=y(a), bx=x(b), by=y(b);
        double dx=bx-ax, dy=by-ay, length=Math.hypot(dx,dy), ux=dx/length, uy=dy/length;
        double nx=-uy, ny=ux, cx=(ax+bx)/2, cy=(ay+by)/2;
        TriangleMesh water = new TriangleMesh();
        for (double[] p : new double[][]{{-23,-100},{23,-100},{-23,100},{23,100}})
            water.getPoints().addAll((float)(cx+ux*p[0]+nx*p[1]), (float)(cy+uy*p[0]+ny*p[1]), 13f);
        water.getTexCoords().addAll(0,0); water.getFaces().addAll(0,0,1,0,2,0,1,0,3,0,2,0);
        MeshView stream = new MeshView(water); stream.setCullFace(CullFace.NONE); stream.setMaterial(material("#4b8a99")); bridge.getChildren().add(stream);
        for (int side : new int[]{-1,1}) {
            Box rail = new Box(52, 1.5, 2); rail.setTranslateX(cx+nx*side*10); rail.setTranslateY(cy+ny*side*10); rail.setTranslateZ(-2);
            rail.setRotationAxis(Rotate.Z_AXIS); rail.setRotate(Math.toDegrees(Math.atan2(dy,dx))); rail.setMaterial(material("#d9ded9")); bridge.getChildren().add(rail);
            for (int step=-24;step<=24;step+=8) {
                Box post=new Box(1.5,1.5,10); post.setTranslateX(cx+ux*step+nx*side*10); post.setTranslateY(cy+uy*step+ny*side*10); post.setTranslateZ(2);
                post.setMaterial(material("#c4cdca")); bridge.getChildren().add(post);
            }
            Box beam = new Box(52, 2, 4); beam.setTranslateX(cx+nx*side*7); beam.setTranslateY(cy+ny*side*7); beam.setTranslateZ(11);
            beam.setRotationAxis(Rotate.Z_AXIS); beam.setRotate(Math.toDegrees(Math.atan2(dy,dx))); beam.setMaterial(material("#9a9f99")); bridge.getChildren().add(beam);
        }
        bridge.setMouseTransparent(true); return bridge;
    }

    static MeshView roadSurface(RoadNetwork.Node a, RoadNetwork.Node b) {
        double ax=x(a), ay=y(a), bx=x(b), by=y(b), length=Math.hypot(bx-ax,by-ay);
        double nx=-(by-ay)/length*7, ny=(bx-ax)/length*7;
        TriangleMesh mesh=new TriangleMesh();
        mesh.getPoints().addAll((float)(ax+nx),(float)(ay+ny),5.5f,(float)(ax-nx),(float)(ay-ny),5.5f,
            (float)(bx+nx),(float)(by+ny),5.5f,(float)(bx-nx),(float)(by-ny),5.5f);
        mesh.getTexCoords().addAll(0,0); mesh.getFaces().addAll(0,0,1,0,2,0,1,0,3,0,2,0);
        MeshView road=new MeshView(mesh); road.setCullFace(CullFace.NONE); return road;
    }

    static Group healthCenter(RoadNetwork.Snapshot network, RoadNetwork.Node destination) {
        double hx=x(destination)+35, hy=y(destination)+35;
        double base=new IllustrativeTerrain(network).height(hx,hy);
        Group group=new Group();
        Box building=new Box(38,30,24); building.setTranslateX(hx);building.setTranslateY(hy);building.setTranslateZ(base-12);building.setMaterial(material("#e7e5db")); group.getChildren().add(building);
        Box roof=new Box(40,32,2);roof.setTranslateX(hx);roof.setTranslateY(hy);roof.setTranslateZ(base-25);roof.setMaterial(material("#abb9bb"));group.getChildren().add(roof);
        Box cross1=new Box(15,4,1);cross1.setTranslateX(hx);cross1.setTranslateY(hy);cross1.setTranslateZ(base-26.5);cross1.setMaterial(material("#d95353"));
        Box cross2=new Box(4,15,1);cross2.setTranslateX(hx);cross2.setTranslateY(hy);cross2.setTranslateZ(base-26.5);cross2.setMaterial(material("#d95353"));group.getChildren().addAll(cross1,cross2);
        for(int i=-1;i<=1;i++){Box window=new Box(6,1,7);window.setTranslateX(hx+i*11);window.setTranslateY(hy-15.5);window.setTranslateZ(base-14);window.setMaterial(material("#6d9bab"));group.getChildren().add(window);}
        group.setMouseTransparent(true); return group;
    }

    static MeshView terrain(RoadNetwork.Snapshot network) {
        int columns = 100, rows = 70;
        TriangleMesh mesh = new TriangleMesh();
        IllustrativeTerrain relief = new IllustrativeTerrain(network);
        for (int row = 0; row <= rows; row++) {
            double y = -250 + 500.0 * row / rows;
            for (int column = 0; column <= columns; column++) {
                double x = -370 + 740.0 * column / columns;
                mesh.getPoints().addAll((float)x, (float)y, (float)relief.height(x, y));
                mesh.getTexCoords().addAll((float)column / columns, (float)row / rows);
            }
        }
        for (int row = 0; row < rows; row++) for (int column = 0; column < columns; column++) {
            int a = row * (columns + 1) + column, b = a + 1, c = a + columns + 1, d = c + 1;
            mesh.getFaces().addAll(a, a, b, b, c, c, b, b, d, d, c, c);
        }
        MeshView view = new MeshView(mesh);
        WritableImage texture = new WritableImage(columns + 1, rows + 1);
        for (int row=0; row<=rows; row++) for (int column=0; column<=columns; column++) {
            double x=-370+740.0*column/columns, y=-250+500.0*row/rows;
            double height=15-relief.height(x,y), variation=(Math.sin(column*12.9+row*7.1)+1)*.025;
            Color base=height>55?Color.web("#787d69"):height>25?Color.web("#73856d"):Color.web("#8aa17c");
            texture.getPixelWriter().setColor(column,row,base.interpolate(Color.web("#b1ad91"),variation));
        }
        PhongMaterial terrainMaterial = new PhongMaterial(Color.WHITE); terrainMaterial.setDiffuseMap(texture);
        view.setCullFace(CullFace.NONE); view.setMaterial(terrainMaterial); view.setMouseTransparent(true);
        return view;
    }

    void setResult(SimulationService.ScenarioResult result) {
        setResult(result, false);
    }
    void setResult(SimulationService.ScenarioResult result, boolean autoStart) {
        this.result = result; this.autoStart = autoStart;
        if (!GraphicsEnvironment.isHeadless()) Platform.runLater(() -> { if(this.result==result) prepareResult(); });
    }

    void setPendingBlocked(java.util.Set<String> blocked) {
        pendingBlocked = java.util.Set.copyOf(blocked);
        if (!GraphicsEnvironment.isHeadless()) Platform.runLater(this::paintResult);
    }

    private void prepareResult() {
        playing=false; animationTime=0; playbacks.clear(); vehicles.forEach(car -> car.setVisible(false)); paintResult();
        var current=result;
        if(current!=null && current.simulatedRoute().reachable() && !vehicles.isEmpty()) {
            for(int i=0;i<vehicles.size();i++)playbacks.add(new RoutePlayback(network,current));
            if(autoStart) { vehicles.get(0).setVisible(true);updateVehicle(vehicles.get(0),playbacks.get(0).position());playing=true; }
        }
    }

    void onRoadSelected(Consumer<String> callback) { this.onRoadSelected=callback; }
    void onRoadHovered(Consumer<String> callback) { this.onRoadHovered=callback; }
    void onNodeSelected(BiConsumer<String, Boolean> callback) { this.onNodeSelected=callback; }
    void setEndpoints(String origin, String destination) {
        originId=origin; destinationId=destination;
        if (!GraphicsEnvironment.isHeadless()) Platform.runLater(this::paintEndpoints);
    }
    private void paintEndpoints() {
        nodeMarkers.forEach((id, marker) -> marker.setMaterial(material(id.equals(originId)?"#16a765":id.equals(destinationId)?"#f0a529":"#009f92")));
    }
    void setPlaybackSpeed(double speed) { playbackSpeed=Math.max(.5,Math.min(2.0,speed)); }
    void startAnimation() { if (!GraphicsEnvironment.isHeadless()) Platform.runLater(() -> {
        if(result==null || !result.simulatedRoute().reachable() || vehicles.isEmpty()) return;
        if(playbacks.isEmpty() || playbacks.stream().allMatch(p -> p.position().finished())) prepareResult();
        playing=true;
    }); }
    void pauseAnimation() { if (!GraphicsEnvironment.isHeadless()) Platform.runLater(() -> playing=false); }
    void resetAnimation() { if (!GraphicsEnvironment.isHeadless()) Platform.runLater(() -> {playing=false;animationTime=0;playbacks.clear();vehicles.forEach(car -> car.setVisible(false));}); }
    void resetCamera() { if (!GraphicsEnvironment.isHeadless()) Platform.runLater(() -> {tilt.setAngle(-48);turn.setAngle(-12);if(camera!=null)camera.setTranslateZ(-900);}); }
    void topView() { if (!GraphicsEnvironment.isHeadless()) Platform.runLater(() -> {tilt.setAngle(0);turn.setAngle(0);if(camera!=null)camera.setTranslateZ(-1100);}); }
    private void updateVehicle(Group vehicle, RoutePlayback.Position pos) {vehicle.setTranslateX((pos.x()-450)*.7);vehicle.setTranslateY((pos.y()-300)*.7);vehicle.setRotationAxis(Rotate.Z_AXIS);vehicle.setRotate(pos.angle());}

    private void paintResult() {
        var current = result;
        paintEndpoints();
        for (var entry : roads.entrySet()) {
            String id = entry.getKey();
            boolean closed = current == null ? pendingBlocked.contains(id) : current.blockedEdges().contains(id);
            String color = closed ? "#cf5454" : current == null ? "#59666a"
                : current.simulatedRoute().edges().contains(id) ? "#00b6a5"
                : current.normalRoute().edges().contains(id) ? "#6487c6" : "#59666a";
            entry.getValue().setMaterial(material(color));
            barriers.get(id).setVisible(closed);
        }
    }
}
