package pe.viaresiliente.desktop;

import pe.viaresiliente.ml.MlDemoService;
import pe.viaresiliente.ml.ExperimentalTraining;
import pe.viaresiliente.roads.RoadNetwork;
import pe.viaresiliente.roads.SimulationService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Line2D;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.List;
import java.nio.file.Path;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** Interfaz de escritorio Java para la red y el modelo educativos. */
public final class DesktopApplication {
    private static final Color NAVY = DesktopDesign.NAVY, TEAL = DesktopDesign.TEAL, BG = DesktopDesign.BACKGROUND;
    private final SimulationService simulations = new SimulationService();
    private final MlDemoService ml = new MlDemoService();
    private final SqliteScenarioHistory history = new SqliteScenarioHistory(Path.of(System.getProperty("user.home"), ".viaresiliente", "scenarios.db"), Path.of(System.getProperty("user.home"), ".viaresiliente", "historial.json"));
    private Runnable refreshHistory = () -> {};
    private java.util.function.Consumer<ScenarioHistory.Entry> restoreHistory = entry -> {};
    private final RoadNetwork.Snapshot network = simulations.network();
    private final JComboBox<NodeChoice> origin = new JComboBox<>(), destination = new JComboBox<>();
    private final JComboBox<EdgeChoice> blocked = new JComboBox<>();
    private final JLabel result = new JLabel("Select a scenario and calculate the route.");
    private final JLabel resultDetail = new JLabel(), resultDistance = new JLabel(), resultDisconnected = new JLabel();
    private final Graph graph = new Graph();
    private final Graph overviewGraph = new Graph();
    private final Road3DPanel overview3D = new Road3DPanel(network);
    private final Road3DPanel simulator3D = new Road3DPanel(network);
    private final JLabel dashboardDistance = new JLabel("—"), dashboardRuns = new JLabel("0");
    private final JLabel dashboardStatus = new JLabel("No simulations yet");
    private final JLabel blockageAlert = new JLabel("No blocked road segments.");
    private final JLabel dashboardAlert = new JLabel("No blocked road segments.");
    private final DefaultListModel<String> alertHistory = new DefaultListModel<>();
    private Set<String> reportedClosures = Set.of();
    private String lastAlertState = "";
    private String inspectedEdge;
    private final JLabel inspectorDetails = new JLabel("Select a road segment on the 3D map.");
    private final JLabel recoveryRecommendation = new JLabel("Recovery priority: no closed segments.");
    private final JButton closeInspected = new JButton("Block segment"), openInspected = new JButton("Reopen segment");
    private final JLabel resilienceConnectivity = new JLabel("No scenario calculated"), resilienceAvailability = new JLabel("No scenario calculated");
    private final JProgressBar connectivityBar = new JProgressBar(0, 100), availabilityBar = new JProgressBar(0, 100);
    private final CardLayout navigation = new CardLayout();
    private final JPanel views = new JPanel(navigation);
    private final Map<String, JButton> navButtons = new HashMap<>();
    private final JLabel activeModule = new JLabel("OVERVIEW");
    private SimulationService.ScenarioResult current;
    private final Set<String> closedEdges = new LinkedHashSet<>();
    private long scenarioVersion;

    private record NodeChoice(String id, String name) { @Override public String toString() { return id + " · " + english(name); } }
    private record EdgeChoice(String id, String name) { @Override public String toString() { return name; } }

    static String english(String text) {
        return text.replace("DESLIZAMIENTO", "LANDSLIDE").replace("INUNDACION", "FLOODING")
            .replace("MANTENIMIENTO", "MAINTENANCE").replace("INTERRUMPIDO", "INTERRUPTED")
            .replace("RESTRINGIDO", "RESTRICTED").replace("OPERATIVO", "OPERATIONAL")
            .replace("ALTA", "HIGH").replace("BAJA", "LOW")
            .replace("evento", "event").replace("lluvia", "rainfall").replace("pendiente", "slope")
            .replace("Base operativa", "Operations base").replace("Cruce Norte", "North junction")
            .replace("Puente del Río", "River bridge").replace("Desvío Sierra", "Mountain detour")
            .replace("Centro de Salud", "Health center").replace("Terminal Sur", "South terminal")
            .replace("Paso Alto", "High pass").replace("Acceso Norte", "North access")
            .replace("Ruta del Puente", "Bridge route").replace("Acceso Hospitalario", "Hospital access")
            .replace("Acceso Sur", "South access").replace("Corredor Alto", "High corridor")
            .replace("Vía de Servicio", "Service road").replace("Camino Sierra", "Mountain road")
            .replace("Ramal Centro", "Central branch").replace("Conector Montaña", "Mountain connector")
            .replace("Desvío Sur", "South detour").replace("Enlace Elevado", "Elevated link");
    }

    public static void launch() {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("La interfaz de escritorio requiere un entorno gráfico.");
            return;
        }
        SwingUtilities.invokeLater(() -> new DesktopApplication().show());
    }

    private void show() {
        JFrame frame = new JFrame("ÚLTIMA RUTA | Centro de Ingeniería Vial");
        var icon = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D iconGraphics = icon.createGraphics(); new BrandMark(64).paintIcon(null, iconGraphics, 0, 0); iconGraphics.dispose(); frame.setIconImage(icon);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setSize(1200, 800); frame.setMinimumSize(new Dimension(800, 600));
        frame.setLocationRelativeTo(null);
        JPanel root = new JPanel(new BorderLayout()); root.setBackground(BG);
        views.add(scroll(overview()), "Overview");
        views.add(scroll(simulator()), "Road simulator");
        views.add(scroll(laboratory()), "AI laboratory");
        views.add(scroll(data()), "Data and scope");
        views.add(scroll(historyPage()), "History");
        views.add(scroll(resiliencePage()), "4R resilience");
        views.add(scroll(alertsPage()), "Alerts");
        root.add(sidebar(), BorderLayout.WEST);
        JPanel content = new JPanel(new BorderLayout()); content.setBackground(BG);
        JPanel header = new JPanel(new BorderLayout()); header.setBackground(new Color(12, 35, 50)); header.setBorder(new EmptyBorder(15, 28, 15, 28));
        JLabel breadcrumb = operationsLabel("ÚLTIMA RUTA   /   ROAD ENGINEERING CENTER", 10, new Color(135, 171, 184), true);
        activeModule.setForeground(new Color(91, 228, 207)); activeModule.setFont(new Font("SansSerif", Font.BOLD, 11));
        header.add(breadcrumb, BorderLayout.WEST); header.add(activeModule, BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH); content.add(views, BorderLayout.CENTER);
        JLabel footer = new JLabel("  ●  SYNTHETIC DATA   /   Illustrative network · Not intended for navigation");
        footer.setOpaque(true); footer.setForeground(new Color(239, 195, 117)); footer.setFont(new Font("SansSerif", Font.BOLD, 11));
        footer.setBackground(new Color(40, 42, 38)); footer.setBorder(new EmptyBorder(10, 18, 10, 18));
        content.add(footer, BorderLayout.SOUTH); root.add(content, BorderLayout.CENTER);
        selectView("Overview"); frame.setContentPane(root); frame.setVisible(true);
    }

    private JScrollPane scroll(JPanel page) {
        JScrollPane scroll = new JScrollPane(page); scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(20); return scroll;
    }

    private JPanel sidebar() {
        JPanel sidebar = new JPanel(); sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(NAVY); sidebar.setBorder(new EmptyBorder(30, 16, 24, 16));
        sidebar.setPreferredSize(new Dimension(235, 600));
        java.awt.image.BufferedImage logo = LogoAsset.whiteOnTransparent();
        JLabel brand;
        if (logo != null) {
            Image image = logo.getScaledInstance(198, 50, Image.SCALE_SMOOTH);
            brand = new JLabel(new ImageIcon(image));
        } else {
            brand = new JLabel("ÚLTIMA RUTA", new BrandMark(40), SwingConstants.LEFT); brand.setForeground(Color.WHITE);
            brand.setIconTextGap(10); brand.setFont(new Font("SansSerif", Font.BOLD, 18));
        }
        brand.setAlignmentX(Component.LEFT_ALIGNMENT); sidebar.add(brand);
        JLabel subtitle = new JLabel("INTELLIGENT ROAD RESILIENCE"); subtitle.setForeground(new Color(139, 176, 187));
        subtitle.setFont(new Font("SansSerif", Font.BOLD, 9)); subtitle.setAlignmentX(Component.LEFT_ALIGNMENT); sidebar.add(subtitle);
        sidebar.add(Box.createVerticalStrut(48));
        JLabel menu = new JLabel("WORKSPACE  /  MODULES"); menu.setForeground(new Color(124, 160, 173));
        menu.setFont(new Font("SansSerif", Font.BOLD, 10)); menu.setAlignmentX(Component.LEFT_ALIGNMENT); sidebar.add(menu);
        sidebar.add(Box.createVerticalStrut(12));
        for (String name : new String[]{"Overview", "Road simulator", "AI laboratory", "4R resilience", "Alerts", "History", "Data and scope"}) {
            String symbol = switch (name) { case "Overview" -> "◈"; case "Road simulator" -> "◇"; case "AI laboratory" -> "✦"; case "4R resilience" -> "◉"; case "Alerts" -> "△"; case "History" -> "◷"; default -> "▤"; };
            JButton button = new JButton("  " + symbol + "   " + name); button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setAlignmentX(Component.LEFT_ALIGNMENT); button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
            button.setFont(new Font("SansSerif", Font.BOLD, 14)); button.setBorderPainted(false); button.setFocusPainted(false);
            DesktopDesign.roundedButton(button); button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            button.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { if (!name.equals(activeView)) button.setBackground(new Color(22, 61, 72)); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { if (!name.equals(activeView)) button.setBackground(NAVY); }
            });
            button.addActionListener(e -> selectView(name)); navButtons.put(name, button); sidebar.add(button);
            sidebar.add(Box.createVerticalStrut(6));
        }
        JButton open3d = new JButton("  ◇   Open 3D simulator ↗");
        open3d.setAlignmentX(Component.LEFT_ALIGNMENT); open3d.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        open3d.setHorizontalAlignment(SwingConstants.LEFT); stylePrimary(open3d);
        open3d.addActionListener(e -> selectView("Road simulator")); sidebar.add(Box.createVerticalStrut(12)); sidebar.add(open3d);
        sidebar.add(Box.createVerticalGlue());
        JLabel tech = new JLabel("●  JAVA 21  ·  SPRING BOOT"); tech.setForeground(new Color(137, 194, 185));
        tech.setFont(new Font("SansSerif", Font.BOLD, 10)); tech.setAlignmentX(Component.LEFT_ALIGNMENT); sidebar.add(tech);
        return sidebar;
    }

    private void selectView(String name) {
        activeView = name;
        activeModule.setText(name.toUpperCase(java.util.Locale.ROOT));
        navigation.show(views, name);
        navButtons.forEach((key, button) -> { boolean selected = key.equals(name);
            button.setBackground(selected ? new Color(24, 74, 81) : NAVY);
            button.setForeground(selected ? new Color(120, 238, 216) : new Color(194, 214, 222)); });
    }
    private String activeView = "";

    private JPanel page() {
        JPanel p = new JPanel(); p.setBackground(BG); p.setBorder(new EmptyBorder(24, 28, 24, 28));
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); return p;
    }
    private JLabel title(String text) {
        return DesktopDesign.title(text);
    }
    private JLabel line(String text) {
        return DesktopDesign.line(text);
    }
    private void space(JPanel panel) { panel.add(Box.createVerticalStrut(16)); }

    private JPanel overview() {
        JPanel p = new JPanel(new BorderLayout(0, 18)); p.setBackground(new Color(8, 24, 37)); p.setBorder(new EmptyBorder(26, 28, 28, 28));
        JPanel heading = new JPanel(new BorderLayout(10, 8)); heading.setOpaque(false);
        JPanel headingText = new JPanel(); headingText.setLayout(new BoxLayout(headingText, BoxLayout.Y_AXIS)); headingText.setOpaque(false);
        JLabel eyebrow = operationsLabel("CHALLENGE 4   /   ROAD RESILIENCE INTELLIGENCE", 10, new Color(70, 215, 201), true);
        headingText.add(eyebrow); headingText.add(Box.createVerticalStrut(7)); headingText.add(operationsLabel("ÚLTIMA RUTA", 30, new Color(235, 246, 250), true));
        headingText.add(Box.createVerticalStrut(6)); headingText.add(operationsLabel("Sistema Inteligente de Simulación y Resiliencia Vial", 14, new Color(177, 203, 212), false));
        headingText.add(Box.createVerticalStrut(6)); headingText.add(operationsLabel("Explore hypothetical scenarios and alternatives on a test network.", 12, new Color(139, 169, 183), false));
        heading.add(headingText, BorderLayout.CENTER);
        JButton open = new JButton("+  New simulation"); stylePrimary(open); open.addActionListener(e -> selectView("Road simulator"));
        JPanel action = new JPanel(new FlowLayout(FlowLayout.RIGHT)); action.setOpaque(false); action.add(open); heading.add(action, BorderLayout.EAST);
        p.add(heading, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 18)); body.setOpaque(false);
        JPanel indicators = new JPanel(new GridLayout(1, 4, 14, 0)); indicators.setOpaque(false);
        indicators.add(alertMetric("SEGMENTS", operationsLabel(String.valueOf(network.edges().size()), 24, Color.WHITE, true), "Educational graph", new Color(72, 217, 200)));
        indicators.add(alertMetric("NODES", operationsLabel(String.valueOf(network.nodes().size()), 24, Color.WHITE, true), "Synthetic topology", new Color(112, 171, 255)));
        indicators.add(alertMetric("ROUTE ENGINE", operationsLabel("Dijkstra", 22, Color.WHITE, true), "Deterministic calculation", new Color(177, 151, 235)));
        indicators.add(alertMetric("AI LABORATORY", operationsLabel("ID3", 24, Color.WHITE, true), "Educational model", new Color(241, 181, 92)));
        body.add(indicators, BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(16, 0)); content.setOpaque(false);
        JPanel networkCard = operationsCard(); networkCard.setLayout(new BorderLayout(0, 8));
        JPanel networkTitle = new JPanel(); networkTitle.setLayout(new BoxLayout(networkTitle, BoxLayout.Y_AXIS)); networkTitle.setOpaque(false);
        JLabel graphTitle = operationsLabel("Demonstration road network", 17, new Color(235, 246, 250), true);
        networkTitle.add(graphTitle); networkTitle.add(Box.createVerticalStrut(4)); networkTitle.add(operationsLabel("Synthetic network · drag to rotate · scroll to zoom", 12, new Color(147, 174, 187), false));
        networkCard.add(networkTitle, BorderLayout.NORTH); overviewGraph.setBackground(new Color(244, 249, 249));
        overviewGraph.setPreferredSize(new Dimension(500, 340)); networkCard.add(visualTabs(overview3D, overviewGraph), BorderLayout.CENTER);
        JLabel legend = operationsLabel("Green: resulting route   ·   Blue: original   ·   Red: closure", 12, new Color(170, 195, 205), false);
        networkCard.add(legend, BorderLayout.SOUTH); content.add(networkCard, BorderLayout.CENTER);
        JPanel statusCard = operationsCard(); statusCard.setPreferredSize(new Dimension(245, 330)); statusCard.setLayout(new BoxLayout(statusCard, BoxLayout.Y_AXIS));
        JLabel statusTitle = operationsLabel("SCENARIO STATUS", 12, new Color(70, 215, 201), true); statusCard.add(statusTitle);
        statusCard.add(Box.createVerticalStrut(20)); dashboardStatus.setAlignmentX(Component.LEFT_ALIGNMENT); statusCard.add(dashboardStatus);
        statusCard.add(Box.createVerticalStrut(10)); dashboardAlert.setAlignmentX(Component.LEFT_ALIGNMENT); statusCard.add(dashboardAlert);
        dashboardStatus.setForeground(new Color(220, 239, 242)); dashboardAlert.setForeground(new Color(97, 220, 198)); dashboardDistance.setForeground(Color.WHITE); dashboardRuns.setForeground(Color.WHITE);
        statusCard.add(Box.createVerticalStrut(22)); statusCard.add(operationsLabel("LAST ROUTE", 10, new Color(147, 174, 187), true)); dashboardDistance.setAlignmentX(Component.LEFT_ALIGNMENT); statusCard.add(dashboardDistance);
        statusCard.add(Box.createVerticalStrut(12)); statusCard.add(operationsLabel("SIMULATIONS", 10, new Color(147, 174, 187), true)); dashboardRuns.setAlignmentX(Component.LEFT_ALIGNMENT); statusCard.add(dashboardRuns);
        statusCard.add(Box.createVerticalGlue()); JButton go = new JButton("Open simulator  →"); stylePrimary(go); go.setAlignmentX(Component.LEFT_ALIGNMENT);
        go.addActionListener(e -> selectView("Road simulator")); statusCard.add(go); statusCard.add(Box.createVerticalStrut(10));
        JButton launch3D = new JButton("Open 3D simulator  ↗"); stylePrimary(launch3D); launch3D.setAlignmentX(Component.LEFT_ALIGNMENT);
        launch3D.addActionListener(e -> selectView("Road simulator")); statusCard.add(launch3D); statusCard.add(Box.createVerticalStrut(10));
        JButton ai = new JButton("Classify with ML (ID3)  →"); stylePrimary(ai); ai.setAlignmentX(Component.LEFT_ALIGNMENT);
        ai.addActionListener(e -> selectView("AI laboratory")); statusCard.add(ai); content.add(statusCard, BorderLayout.EAST);
        body.add(content, BorderLayout.CENTER); p.add(body, BorderLayout.CENTER); return p;
    }

    private JPanel card() {
        return DesktopDesign.card();
    }

    private void stylePrimary(JButton button) {
        DesktopDesign.primaryButton(button);
    }

    private JPanel simulator() {
        JPanel p = page(); p.add(title("Road simulator")); space(p);
        p.add(line("Compare the original route with the route after a hypothetical closure.")); space(p);
        for (var n : network.nodes()) { origin.addItem(new NodeChoice(n.id(), n.name())); destination.addItem(new NodeChoice(n.id(), n.name())); }
        for (int i = 0; i < destination.getItemCount(); i++) if (destination.getItemAt(i).id().equals("D")) destination.setSelectedIndex(i);
        blocked.addItem(new EdgeChoice("", "No blockage"));
        for (var e : network.edges()) blocked.addItem(new EdgeChoice(e.id(), e.id() + " · " + english(e.name())));
        JComboBox<String> scenario = new JComboBox<>(new String[]{"Normal operation", "Selected closure", "Simulated flooding", "Critical disruption of D", "Recovery", "Custom or restored closures"});
        JPanel controls = card(); controls.setLayout(new GridLayout(3, 2, 12, 12)); controls.setAlignmentX(Component.LEFT_ALIGNMENT);
        controls.add(field("ORIGIN", origin)); controls.add(field("DESTINATION", destination));
        controls.add(field("SEGMENT TO BLOCK", blocked)); controls.add(field("SYNTHETIC SCENARIO", scenario));
        JButton recover = new JButton("Reopen recommended segment"); controls.add(field("PROGRESSIVE RECOVERY", recover));
        JButton run = new JButton("Calculate routes"); stylePrimary(run); controls.add(field("RUN SCENARIO", run));
        controls.setMaximumSize(new Dimension(Integer.MAX_VALUE, 250));
        p.add(controls); space(p);
        blockageAlert.setAlignmentX(Component.LEFT_ALIGNMENT); p.add(blockageAlert);
        recoveryRecommendation.setAlignmentX(Component.LEFT_ALIGNMENT); p.add(recoveryRecommendation); space(p);
        JPanel resultPanel = new JPanel(); resultPanel.setOpaque(false); resultPanel.setLayout(new BoxLayout(resultPanel, BoxLayout.Y_AXIS));
        resultPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        resultPanel.add(result); resultPanel.add(resultDetail); resultPanel.add(resultDistance); resultPanel.add(resultDisconnected);
        p.add(resultPanel); space(p);
        JPanel playback = new JPanel(new FlowLayout(FlowLayout.LEFT,8,0)); playback.setOpaque(false); playback.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton play = new JButton("Start / resume vehicles"), pause = new JButton("Pause"), reset = new JButton("Reset scenario"), camera = new JButton("Reset camera"), top = new JButton("Top view");
        playback.add(play);playback.add(pause);playback.add(reset);playback.add(camera);playback.add(top);playback.setMaximumSize(new Dimension(Integer.MAX_VALUE,80));p.add(playback);
        JPanel animationControls = new JPanel(new FlowLayout(FlowLayout.LEFT,8,0)); animationControls.setOpaque(false); animationControls.setAlignmentX(Component.LEFT_ALIGNMENT);
        JComboBox<String> speed = new JComboBox<>(new String[]{"0,5×", "1×", "2×"}); speed.setSelectedIndex(1);
        animationControls.add(new JLabel("Illustrative speed:")); animationControls.add(speed);
        animationControls.setMaximumSize(new Dimension(Integer.MAX_VALUE,45)); p.add(animationControls);
        JLabel selectedInfo = new JLabel("Click segment: inspect · Click node: origin · Shift + click node: destination");
        selectedInfo.setFont(new Font("SansSerif", Font.PLAIN, 12));selectedInfo.setForeground(new Color(73, 104, 115));selectedInfo.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(selectedInfo);space(p);
        JPanel inspector = card(); inspector.setLayout(new BoxLayout(inspector, BoxLayout.Y_AXIS)); inspector.setAlignmentX(Component.LEFT_ALIGNMENT);
        inspector.add(line("Segment inspector · synthetic network")); inspector.add(inspectorDetails);
        JPanel inspectorActions = new JPanel(new FlowLayout(FlowLayout.LEFT)); inspectorActions.setOpaque(false);
        closeInspected.setEnabled(false); openInspected.setEnabled(false);
        inspectorActions.add(closeInspected); inspectorActions.add(openInspected); inspector.add(inspectorActions);
        inspector.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140)); p.add(inspector); space(p);
        p.add(line("Green: resulting route · Dashed blue: original route · Red: closed segment")); space(p);
        JTabbedPane visual = visualTabs(simulator3D, graph); visual.setAlignmentX(Component.LEFT_ALIGNMENT);
        visual.setPreferredSize(new Dimension(700, 420)); p.add(visual);
        Runnable invalidate = () -> { scenarioVersion++; current=null; updateBlockageAlert(null); updateRecoveryRecommendation(); result.setForeground(NAVY); result.setText("Scenario changed: calculate again. Closures: " + (closedEdges.isEmpty()?"none":String.join(", ",closedEdges)));
            resultDetail.setText(""); resultDistance.setText(""); resultDisconnected.setText("");
            dashboardStatus.setText("Calculation pending"); dashboardDistance.setText("—"); updateResilience(null); overview3D.setPendingBlocked(closedEdges);simulator3D.setPendingBlocked(closedEdges);overview3D.setResult(null);simulator3D.setResult(null); refreshInspector();graph.repaint();overviewGraph.repaint(); };
        Runnable updateEndpoints = () -> {String from=((NodeChoice)origin.getSelectedItem()).id(),to=((NodeChoice)destination.getSelectedItem()).id();
            simulator3D.setEndpoints(from,to);overview3D.setEndpoints(from,to);};
        updateEndpoints.run();
        origin.addActionListener(e -> {updateEndpoints.run();invalidate.run();}); destination.addActionListener(e -> {updateEndpoints.run();invalidate.run();});
        blocked.addActionListener(e -> {String id=((EdgeChoice)blocked.getSelectedItem()).id();
            if(!id.isBlank() && scenario.getSelectedIndex()!=1)scenario.setSelectedIndex(1);
            if(scenario.getSelectedIndex()==1){closedEdges.clear();if(!id.isBlank())closedEdges.add(id);}invalidate.run();});
        scenario.addActionListener(e -> {switch(scenario.getSelectedIndex()) {
            case 0 -> closedEdges.clear();
            case 1 -> {closedEdges.clear();String id=((EdgeChoice)blocked.getSelectedItem()).id();if(!id.isBlank())closedEdges.add(id);}
            case 2 -> {closedEdges.clear();closedEdges.addAll(List.of("T-02","T-09"));}
            case 3 -> {closedEdges.clear();closedEdges.addAll(List.of("T-03","T-06","T-08"));}
            case 4 -> {var options = recoveryOptions(); if(!options.isEmpty())closedEdges.remove(options.get(0).edgeId());}
            default -> { }
        }invalidate.run();});
        recover.addActionListener(e -> { var options = recoveryOptions(); if(!options.isEmpty())closedEdges.remove(options.get(0).edgeId()); invalidate.run(); });
        simulator3D.onRoadSelected(id -> { inspectedEdge=id; refreshInspector(); selectedInfo.setText("Selected segment: " + id + ". Use the inspector buttons."); });
        closeInspected.addActionListener(e -> { if(inspectedEdge!=null && !closedEdges.contains(inspectedEdge)) { scenario.setSelectedIndex(5); closedEdges.add(inspectedEdge); invalidate.run(); } });
        openInspected.addActionListener(e -> { if(inspectedEdge!=null && closedEdges.contains(inspectedEdge)) { scenario.setSelectedIndex(5); closedEdges.remove(inspectedEdge); invalidate.run(); } });
        simulator3D.onRoadHovered(id -> network.edges().stream().filter(edge -> edge.id().equals(id)).findFirst().ifPresent(edge ->
            selectedInfo.setText(edge.id()+" · "+english(edge.name())+" · "+edge.distanceKm()+" km · Click to inspect")));
        simulator3D.onNodeSelected((id, asDestination) -> {JComboBox<NodeChoice> select=asDestination?destination:origin;
            for(int i=0;i<select.getItemCount();i++)if(select.getItemAt(i).id().equals(id)){select.setSelectedIndex(i);selectedInfo.setText((asDestination?"Destination: ":"Origin: ")+select.getSelectedItem()+" · Calculate the route");break;} });
        speed.addActionListener(e -> simulator3D.setPlaybackSpeed(speed.getSelectedIndex()==0?.5:speed.getSelectedIndex()==2?2:1));
        play.addActionListener(e -> {if(current!=null && current.simulatedRoute().reachable())simulator3D.startAnimation();else result.setText("First calculate an available route to animate.");});
        pause.addActionListener(e -> simulator3D.pauseAnimation()); camera.addActionListener(e -> simulator3D.resetCamera()); top.addActionListener(e -> simulator3D.topView());
        reset.addActionListener(e -> {closedEdges.clear();scenario.setSelectedIndex(0);blocked.setSelectedIndex(0);simulator3D.resetAnimation();invalidate.run();});
        restoreHistory = entry -> {
            var saved = entry.result();
            for (int i=0;i<origin.getItemCount();i++) if (origin.getItemAt(i).id().equals(saved.origin())) origin.setSelectedIndex(i);
            for (int i=0;i<destination.getItemCount();i++) if (destination.getItemAt(i).id().equals(saved.destination())) destination.setSelectedIndex(i);
            scenario.setSelectedIndex(0); blocked.setSelectedIndex(0); scenario.setSelectedIndex(5);
            closedEdges.clear(); closedEdges.addAll(saved.blockedEdges());
            invalidate.run();
            if (!"red-sintetica-1".equals(entry.networkVersion())) {
                result.setText("The saved network version does not match. Calculate again.");
                selectView("Road simulator"); return;
            }
            current = saved; result.setForeground(NAVY); refreshInspector();
            updateBlockageAlert(saved);
            result.setText("Original: " + routeText(saved.normalRoute()));
            resultDetail.setText("Saved result: " + routeText(saved.simulatedRoute()));
            resultDistance.setText("Additional distance: " + (saved.additionalKm() == null ? "not calculable" : saved.additionalKm() + " km"));
            resultDisconnected.setText("Nodes disconnected from origin: " + (saved.disconnectedNodes().isEmpty() ? "none" : String.join(", ", saved.disconnectedNodes())));
            dashboardStatus.setText(saved.simulatedRoute().reachable() ? "Route restored" : "No route available");
            dashboardDistance.setText(saved.simulatedRoute().reachable() ? saved.simulatedRoute().distanceKm() + " km" : "No route");
            updateResilience(saved);
            graph.repaint(); overviewGraph.repaint(); overview3D.setResult(saved); simulator3D.setResult(saved);
            selectView("Road simulator");
        };
        run.addActionListener(event -> {
            String from = ((NodeChoice) origin.getSelectedItem()).id(), to = ((NodeChoice) destination.getSelectedItem()).id();
            List<String> edges = List.copyOf(closedEdges); long version=scenarioVersion;
            String scenarioName = (String) scenario.getSelectedItem();
            run.setEnabled(false); result.setForeground(TEAL); result.setText("Calculating scenario…");
            resultDetail.setText(""); resultDistance.setText(""); resultDisconnected.setText("");
            new SwingWorker<SimulationService.ScenarioResult, Void>() {
              @Override protected SimulationService.ScenarioResult doInBackground() { return simulations.simulateScenario(from, to, edges); }
              @Override protected void done() {
               try {
                if(version!=scenarioVersion)return;
                current = get(); result.setForeground(NAVY); refreshInspector();
                updateBlockageAlert(current);
                var before = current.normalRoute(); var after = current.simulatedRoute();
                result.setText("Original: " + routeText(before));
                 resultDetail.setText("Result: " + routeText(after));
                 resultDistance.setText("Additional distance: " + (current.additionalKm() == null ? "not calculable" : current.additionalKm() + " km"));
                 resultDisconnected.setText("Nodes disconnected from origin: " + (current.disconnectedNodes().isEmpty()?"none":String.join(", ",current.disconnectedNodes())));
                 dashboardDistance.setText(after.reachable() ? after.distanceKm() + " km" : "No route");
                dashboardRuns.setText(String.valueOf(current.scenariosExecuted()));
                 dashboardStatus.setText(after.reachable() ? "Route calculated" : "No route available");
                updateResilience(current);
                graph.repaint(); overviewGraph.repaint(); overview3D.setResult(current); simulator3D.setResult(current, true);
                try { history.save(scenarioName, current); refreshHistory.run(); }
                 catch (java.io.IOException ex) { JOptionPane.showMessageDialog(p, "Could not save history: " + ex.getMessage(), "History", JOptionPane.ERROR_MESSAGE); }
               } catch (Exception ex) {
                   Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                   result.setForeground(new Color(174, 57, 57)); result.setText("Calculation failed: " + cause.getMessage());
               } finally { run.setEnabled(true); }
              }
            }.execute();
        });
        return p;
    }

    private JPanel field(String name, JComponent component) {
        JPanel panel = new JPanel(new BorderLayout(0, 6)); panel.setOpaque(false);
        JLabel label = new JLabel(name); label.setForeground(new Color(99, 123, 135)); label.setFont(new Font("SansSerif", Font.BOLD, 10));
        panel.add(label, BorderLayout.NORTH); panel.add(component, BorderLayout.CENTER); return panel;
    }

    private List<pe.viaresiliente.roads.RecoveryPlanner.Option> recoveryOptions() {
        if (origin.getSelectedItem() == null || destination.getSelectedItem() == null) return List.of();
        return simulations.recoveryOptions(((NodeChoice) origin.getSelectedItem()).id(),
            ((NodeChoice) destination.getSelectedItem()).id(), Set.copyOf(closedEdges));
    }

    private void updateRecoveryRecommendation() {
        var options = recoveryOptions();
        if (options.isEmpty()) { recoveryRecommendation.setText("Recovery priority: no closed segments."); return; }
        var best = options.get(0);
        recoveryRecommendation.setText("Illustrative recovery priority: " + best.edgeId()
            + " · reachable nodes: " + best.reachableNodes()
            + " · destination: " + (best.destinationReachable() ? best.distanceKm() + " km" : "unreachable")
            + " · repair feasibility not assessed");
    }

    private JTabbedPane visualTabs(Road3DPanel view3D, Graph view2D) {
        JTabbedPane tabs = new JTabbedPane(); tabs.addTab("3D view", view3D); tabs.addTab("2D diagram", view2D); return tabs;
    }

    private String routeText(pe.viaresiliente.roads.RouteEngine.Route route) {
        return route.reachable() ? route.distanceKm() + " km · " + String.join(" → ", route.nodes()) : "no route";
    }

    private JPanel laboratory() {
        JPanel p = page(); p.add(title("Artificial intelligence and ML laboratory")); space(p);
        p.add(line("Educational ID3 in Java · trained on 16 fictional examples")); space(p);
        JComboBox<String> event = new JComboBox<>(new String[]{"DESLIZAMIENTO", "INUNDACION", "MANTENIMIENTO"});
        JComboBox<String> rain = new JComboBox<>(new String[]{"ALTA", "BAJA"});
        JComboBox<String> slope = new JComboBox<>(new String[]{"ALTA", "BAJA"});
        DefaultListCellRenderer renderer = new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, value == null ? null : english(value.toString()), index, selected, focus);
            }
        };
        event.setRenderer(renderer); rain.setRenderer(renderer); slope.setRenderer(renderer);
        JPanel controls = card(); controls.setLayout(new GridLayout(2, 2, 12, 12)); controls.setAlignmentX(Component.LEFT_ALIGNMENT);
        controls.add(field("EVENT TYPE", event)); controls.add(field("RAINFALL", rain)); controls.add(field("SLOPE", slope));
        JButton classify = new JButton("Run ID3 classification"); stylePrimary(classify); controls.add(field("EDUCATIONAL MODEL", classify));
        controls.setMaximumSize(new Dimension(Integer.MAX_VALUE, 190)); p.add(controls); space(p);
        JLabel output = line("Not classified. Select the variables and run ID3."); p.add(output);
        JLabel decisionPath = line(""); p.add(decisionPath); space(p);
        p.add(title("Experimental training with CSV")); space(p);
        p.add(line("UNVALIDATED MODEL · user-provided observations · temporal evaluation")); space(p);
        JPanel experimentalControls = new JPanel(new FlowLayout(FlowLayout.LEFT)); experimentalControls.setOpaque(false); experimentalControls.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton train = new JButton("Import CSV and train"), predict = new JButton("Classify with imported model");
        predict.setEnabled(false); experimentalControls.add(train); experimentalControls.add(predict); p.add(experimentalControls);
        JTextArea report = new JTextArea("Select a CSV with verifiable observations. No experimental model has been trained.");
        report.setEditable(false); report.setLineWrap(true); report.setWrapStyleWord(true); report.setRows(9);
        JScrollPane reportScroll = new JScrollPane(report); reportScroll.setPreferredSize(new Dimension(650, 170)); reportScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220)); reportScroll.setAlignmentX(Component.LEFT_ALIGNMENT); p.add(reportScroll); space(p);
        ExperimentalTraining.Result[] trained = new ExperimentalTraining.Result[1];
        train.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(); chooser.setDialogTitle("Select CSV observations");
            if (chooser.showOpenDialog(p) != JFileChooser.APPROVE_OPTION) return;
            Path path = chooser.getSelectedFile().toPath(); train.setEnabled(false); predict.setEnabled(false); trained[0]=null;
            report.setText("Training and evaluating: " + path.getFileName());
            new SwingWorker<ExperimentalTraining.Result, Void>() {
                @Override protected ExperimentalTraining.Result doInBackground() throws Exception { return new ExperimentalTraining().train(path); }
                @Override protected void done() {
                    try {
                        var r=get(); trained[0]=r; predict.setEnabled(true);
                        StringBuilder text=new StringBuilder("UNVALIDATED MODEL · experimental ID3\nFile: ").append(path.getFileName())
                            .append("\nUnique records: ").append(r.total()).append(" · duplicates ignored: ").append(r.duplicates())
                            .append("\nTraining: ").append(r.trainingCount()).append(" until ").append(r.trainingEnd())
                            .append(" · test: ").append(r.testCount()).append(" from ").append(r.testStart())
                            .append(String.format(java.util.Locale.ROOT,"\nTemporal test accuracy: %.1f%%\n",100*r.accuracy()))
                            .append("Matrix: actual rows, predicted columns [OPERATIONAL, RESTRICTED, INTERRUPTED]\n");
                        for(String label:ExperimentalTraining.LABELS) {
                            var m=r.metrics().get(label); text.append(english(label)).append(": ").append(r.matrix().get(label).values())
                                .append(String.format(java.util.Locale.ROOT," · n=%d · P=%.2f R=%.2f F1=%.2f%n",m.support(),m.precision(),m.recall(),m.f1()));
                        }
                        text.append("P/R/F1 are shown as 0 when their denominator is zero. The model remains in memory only; check the origin and quality of the CSV.");
                        report.setText(text.toString()); report.setCaretPosition(0);
                    } catch (Exception ex) { Throwable cause=ex.getCause()==null?ex:ex.getCause(); report.setText("Training failed: " + cause.getMessage()); }
                    finally { train.setEnabled(true); }
                }
            }.execute();
        });
        predict.addActionListener(e -> {
            var prediction=trained[0].model().predict(Map.of("evento",(String)event.getSelectedItem(),"lluvia",(String)rain.getSelectedItem(),"pendiente",(String)slope.getSelectedItem()));
            output.setText("Unvalidated experimental model · Class: " + english(prediction.predictedLabel()));
            decisionPath.setText("Decision path: " + english(String.join(" → ", prediction.decisions())));
        });
        var evaluation = ml.evaluate();
        p.add(line("Synthetic leave-one-out evaluation: " + evaluation.correct() + "/" + evaluation.evaluatedExamples() + " correct · " + String.format(java.util.Locale.ROOT, "%.1f", evaluation.accuracy()*100) + "%")); space(p);
        p.add(line("This result does not measure performance on real roads.")); space(p);
        JLabel heading = line("Training examples · synthetic data"); heading.setFont(new Font("SansSerif", Font.BOLD, 16)); p.add(heading); space(p);
        String[] columns = {"Event", "Rainfall", "Slope", "Label"};
        Object[][] rows = ml.trainingExamples().stream().map(example -> new Object[]{english(example.features().get("evento")), english(example.features().get("lluvia")), english(example.features().get("pendiente")), english(example.label())}).toArray(Object[][]::new);
        JTable table = new JTable(rows, columns); table.setEnabled(false); table.setRowHeight(25); table.setFillsViewportHeight(true);
        JScrollPane examples = new JScrollPane(table); examples.setPreferredSize(new Dimension(650, 200)); examples.setMaximumSize(new Dimension(Integer.MAX_VALUE, 250)); examples.setAlignmentX(Component.LEFT_ALIGNMENT); p.add(examples); space(p);
        JLabel matrixTitle = line("Confusion matrix · rows: actual label / columns: prediction"); matrixTitle.setFont(new Font("SansSerif", Font.BOLD, 14)); p.add(matrixTitle); space(p);
        String[] labels = {"INTERRUMPIDO", "OPERATIVO", "RESTRINGIDO"}; Object[][] matrix = new Object[labels.length][4];
        for (int i=0; i<labels.length; i++) { matrix[i][0]=english(labels[i]); for (int j=0; j<labels.length; j++) matrix[i][j+1]=evaluation.confusionMatrix().get(labels[i]).get(labels[j]); }
        JTable confusion = new JTable(matrix, new String[]{"Actual / Prediction", english(labels[0]), english(labels[1]), english(labels[2])}); confusion.setEnabled(false); confusion.setRowHeight(24);
        JScrollPane confusionScroll = new JScrollPane(confusion); confusionScroll.setPreferredSize(new Dimension(650, 100)); confusionScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 105)); confusionScroll.setAlignmentX(Component.LEFT_ALIGNMENT); p.add(confusionScroll); space(p);
        p.add(line("Variables: event, rainfall and slope are fictional categories."));
        classify.addActionListener(e -> { var prediction = ml.classify((String)event.getSelectedItem(), (String)rain.getSelectedItem(), (String)slope.getSelectedItem());
            output.setText("Class: " + english(prediction.predictedClass())); output.setFont(new Font("SansSerif", Font.BOLD, 15));
            decisionPath.setText("Decision path: " + english(String.join(" → ", prediction.decisionPath()))); });
        return p;
    }

    private JPanel data() {
        JPanel p = page(); p.add(title("Data and scope")); space(p);
        p.add(line("Road network and distances: synthetic; they do not represent real roads.")); space(p);
        p.add(line("Training data: 16 fictional examples; 12 unique combinations.")); space(p);
        p.add(line("Official MTC data, geographic map and database: pending.")); space(p);
        p.add(line("Graph source: " + network.source() + " · " + network.nodes().size() + " nodes · " + network.edges().size() + " segments")); space(p);
        p.add(line("Route calculation is deterministic; ID3 classification is independent.")); return p;
    }

    private JPanel historyPage() {
        JPanel p = page(); p.add(title("Simulation history")); space(p);
        p.add(line("Local file · synthetic results · select a record to restore its parameters")); space(p);
        DefaultTableModel model = new DefaultTableModel(new String[]{"UTC date", "Scenario", "Origin", "Destination", "Closures", "Result", "Network"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable table = new JTable(model); table.setRowHeight(26);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model); table.setRowSorter(sorter);
        java.util.List<ScenarioHistory.Entry> entries = new java.util.ArrayList<>();
        JLabel status = line("");
        refreshHistory = () -> {
            try {
                entries.clear(); entries.addAll(history.list()); model.setRowCount(0);
                for (var entry : entries) { var r = entry.result(); model.addRow(new Object[]{entry.date(), entry.scenario(), r.origin(), r.destination(), String.join(", ", r.blockedEdges()), r.simulatedRoute().reachable() ? r.simulatedRoute().distanceKm() + " km" : "No route", entry.networkVersion()}); }
                status.setText(entries.size() + " local records");
            } catch (java.io.IOException ex) { status.setText("Error reading history: " + ex.getMessage()); }
        };
        JTextField search = new JTextField(25);
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void filter() { sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(search.getText()))); }
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filter(); }
        });
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT)); controls.setOpaque(false); controls.setAlignmentX(Component.LEFT_ALIGNMENT);
        controls.add(new JLabel("Search:")); controls.add(search);
        JButton open = new JButton("Open scenario"), compare = new JButton("Compare two"), export = new JButton("Export CSV");
        controls.add(open); controls.add(compare); controls.add(export); p.add(controls);
        open.addActionListener(e -> { int row=table.getSelectedRow(); if(row>=0) restoreHistory.accept(entries.get(table.convertRowIndexToModel(row))); });
        compare.addActionListener(e -> {
            int[] selected=table.getSelectedRows();
            if (selected.length!=2) { status.setText("Select exactly two scenarios to compare."); return; }
            String comparison=HistoryReport.compare(entries.get(table.convertRowIndexToModel(selected[0])), entries.get(table.convertRowIndexToModel(selected[1])));
            JTextArea details=new JTextArea(comparison, 18, 65); details.setEditable(false); details.setCaretPosition(0);
            JOptionPane.showMessageDialog(p, new JScrollPane(details), "Scenario comparison", JOptionPane.INFORMATION_MESSAGE);
        });
        export.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(); chooser.setSelectedFile(new java.io.File("simulaciones.csv"));
            if (chooser.showSaveDialog(p)!=JFileChooser.APPROVE_OPTION) return;
            Path target=chooser.getSelectedFile().toPath();
            if (java.nio.file.Files.exists(target) && JOptionPane.showConfirmDialog(p, "The file already exists. Replace it?", "Export CSV", JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
            java.util.List<ScenarioHistory.Entry> visible=new java.util.ArrayList<>();
            for(int i=0;i<table.getRowCount();i++) visible.add(entries.get(table.convertRowIndexToModel(i)));
            try { java.nio.file.Files.writeString(target, HistoryReport.csv(visible), java.nio.charset.StandardCharsets.UTF_8); status.setText("Exported " + visible.size() + " records to " + target.getFileName()); }
            catch (java.io.IOException ex) { JOptionPane.showMessageDialog(p, "Export failed: " + ex.getMessage(), "Export CSV", JOptionPane.ERROR_MESSAGE); }
        });
        JScrollPane scroll = new JScrollPane(table); scroll.setPreferredSize(new Dimension(750, 350)); scroll.setAlignmentX(Component.LEFT_ALIGNMENT); p.add(scroll);
        status.setAlignmentX(Component.LEFT_ALIGNMENT); p.add(status); refreshHistory.run(); return p;
    }

    private JPanel resiliencePage() {
        JPanel p = operationsPage();
        p.add(operationsHeading("RESILIENCE INTELLIGENCE  /  4R FRAMEWORK", "4R resilience",
                "A connected view of network performance and recovery readiness."));
        p.add(Box.createVerticalStrut(22));
        JPanel grid = new JPanel(new GridLayout(2, 2, 16, 16)); grid.setOpaque(false); grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        grid.add(resilienceCard("01  /  ROBUSTNESS", "Connectivity", resilienceConnectivity, connectivityBar,
                "Reachable nodes from the selected origin, including the origin.", new Color(58, 218, 192)));
        grid.add(resilienceCard("02  /  REDUNDANCY", "Road availability", resilienceAvailability, availabilityBar,
                "Open segments; this is not a measure of independent routes.", new Color(100, 169, 255)));
        grid.add(resilienceCard("03  /  RESOURCEFULNESS", "Response capacity", new JLabel("Data unavailable"), null,
                "Resource and response-time data are not available.", new Color(236, 181, 92)));
        grid.add(resilienceCard("04  /  RAPIDITY", "Recovery speed", new JLabel("Data unavailable"), null,
                "Observed repair times are required to measure recovery.", new Color(177, 151, 235)));
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 440)); grid.setPreferredSize(new Dimension(800, 400)); p.add(grid);
        p.add(Box.createVerticalStrut(18));
        JPanel note = operationsCard(); note.setLayout(new BorderLayout(16, 0)); note.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel marker = operationsLabel("◈", 24, new Color(75, 216, 201), true); note.add(marker, BorderLayout.WEST);
        JPanel words = new JPanel(); words.setOpaque(false); words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.add(operationsLabel("SYNTHETIC NETWORK  /  CALCULATED INDICATORS", 11, new Color(92, 210, 200), true));
        words.add(Box.createVerticalStrut(6)); words.add(operationsLabel("These indicators are illustrative and do not form a comprehensive resilience score.", 13, new Color(175, 195, 207), false));
        note.add(words, BorderLayout.CENTER);
        JButton open = new JButton("OPEN SIMULATOR  →"); stylePrimary(open); open.addActionListener(e -> selectView("Road simulator")); note.add(open, BorderLayout.EAST);
        note.setMaximumSize(new Dimension(Integer.MAX_VALUE, 105)); p.add(note);
        return p;
    }

    private JPanel operationsPage() {
        JPanel p = new JPanel(); p.setBackground(new Color(8, 24, 37)); p.setBorder(new EmptyBorder(28, 32, 28, 32));
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); return p;
    }

    private JLabel operationsLabel(String text, int size, Color color, boolean bold) {
        JLabel label = new JLabel(text); label.setForeground(color);
        label.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size)); label.setAlignmentX(Component.LEFT_ALIGNMENT); return label;
    }

    private JPanel operationsHeading(String eyebrow, String heading, String description) {
        JPanel panel = new JPanel(); panel.setOpaque(false); panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.add(operationsLabel(eyebrow, 10, new Color(70, 215, 201), true)); panel.add(Box.createVerticalStrut(9));
        panel.add(operationsLabel(heading, 30, new Color(235, 246, 250), true)); panel.add(Box.createVerticalStrut(7));
        panel.add(operationsLabel(description, 14, new Color(146, 173, 186), false)); return panel;
    }

    private JPanel operationsCard() {
        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(17, 43, 59)); g.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, 18, 18);
                g.setColor(new Color(39, 76, 91)); g.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 18, 18); g.dispose(); super.paintComponent(graphics);
            }
        };
        panel.setOpaque(false); panel.setBorder(new EmptyBorder(20, 22, 20, 22)); return panel;
    }

    private JPanel resilienceCard(String eyebrow, String title, JLabel value, JProgressBar progress, String detail, Color accent) {
        JPanel card = operationsCard(); card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(operationsLabel("●   " + eyebrow, 10, accent, true)); card.add(Box.createVerticalStrut(12));
        card.add(operationsLabel(title, 19, new Color(235, 246, 250), true)); card.add(Box.createVerticalStrut(14));
        value.setForeground(new Color(202, 224, 230)); value.setFont(new Font("SansSerif", Font.BOLD, 14)); value.setAlignmentX(Component.LEFT_ALIGNMENT); card.add(value);
        card.add(Box.createVerticalStrut(12));
        if (progress != null) {
            progress.setForeground(accent); progress.setBackground(new Color(35, 66, 81)); progress.setBorderPainted(false);
            progress.setAlignmentX(Component.LEFT_ALIGNMENT); progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 6));
            progress.setPreferredSize(new Dimension(200, 6)); card.add(progress); card.add(Box.createVerticalStrut(12));
        }
        JLabel description = operationsLabel("<html>" + detail + "</html>", 12, new Color(147, 174, 187), false); card.add(description);
        return card;
    }

    private void updateResilience(SimulationService.ScenarioResult value) {
        if (value == null) { resilienceConnectivity.setText("No scenario calculated"); resilienceAvailability.setText("No scenario calculated"); connectivityBar.setValue(0); availabilityBar.setValue(0); return; }
        int total = network.nodes().size(), reached = total - value.disconnectedNodes().size();
        resilienceConnectivity.setText(reached + " of " + total + " nodes reachable (including origin) · " + String.format(java.util.Locale.ROOT, "%.1f%%", 100.0 * reached / total));
        int available = network.edges().size() - value.blockedEdges().size();
        resilienceAvailability.setText(available + " of " + network.edges().size() + " segments open");
        connectivityBar.setValue((int)Math.round(100.0 * reached / total)); availabilityBar.setValue((int)Math.round(100.0 * available / network.edges().size()));
    }

    private void updateBlockageAlert(SimulationService.ScenarioResult value) {
        boolean blocked = !closedEdges.isEmpty();
        for (String id : closedEdges) if (!reportedClosures.contains(id)) addAlert("BLOCKAGE", id + " closed in the synthetic scenario");
        for (String id : reportedClosures) if (!closedEdges.contains(id)) addAlert("REOPENING", id + " reopened in the synthetic scenario");
        reportedClosures = Set.copyOf(closedEdges);
        String state = value == null || !blocked ? "" : value.simulatedRoute().reachable() ? "ALTERNATIVE" : "CRITICAL";
        if (!state.isEmpty() && !state.equals(lastAlertState)) addAlert(state, state.equals("CRITICAL") ? "No route to destination from " + value.origin() : "Alternative route calculated");
        lastAlertState = state;
        String text = !blocked ? "No blocked road segments."
                : value == null ? "ALERT: blockage on " + String.join(", ", closedEdges) + ". Calculate the route."
                : value.simulatedRoute().reachable() ? "ALERT: blockage on " + String.join(", ", closedEdges) + ". Alternative route available."
                : "CRITICAL ALERT: blockage on " + String.join(", ", closedEdges) + ". No route to destination.";
        Color color = blocked ? new Color(174, 57, 57) : TEAL;
        blockageAlert.setText(text); blockageAlert.setForeground(color); blockageAlert.setFont(new Font("SansSerif", Font.BOLD, 13));
        dashboardAlert.setText(!blocked ? "No blocked road segments." : value == null ? "ALERT: closure pending calculation" : value.simulatedRoute().reachable() ? "ALERT: alternative route" : "CRITICAL ALERT: destination isolated");
        dashboardAlert.setForeground(blocked ? new Color(255, 145, 126) : new Color(97, 220, 198)); dashboardAlert.setFont(new Font("SansSerif", Font.BOLD, 12));
    }

    private void addAlert(String level, String message) {
        String time = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        alertHistory.add(0, time + "  ·  " + level + "  ·  " + message);
    }

    private JPanel alertsPage() {
        JPanel p = operationsPage();
        p.add(operationsHeading("OPERATIONS  /  SESSION EVENT LOG", "Alert history", "Track synthetic closures, reopenings and route changes in this session."));
        p.add(Box.createVerticalStrut(22));
        JLabel count = operationsLabel("0", 26, Color.WHITE, true), active = operationsLabel("0", 26, Color.WHITE, true);
        JPanel summary = new JPanel(new GridLayout(1, 3, 14, 0)); summary.setOpaque(false); summary.setAlignmentX(Component.LEFT_ALIGNMENT);
        summary.add(alertMetric("SESSION EVENTS", count, "Recorded during this session", new Color(72, 217, 200)));
        summary.add(alertMetric("CURRENT CLOSURES", active, "Segments currently blocked", new Color(241, 165, 91)));
        summary.add(alertMetric("DATA SOURCE", operationsLabel("SYNTHETIC", 18, Color.WHITE, true), "Demonstration network", new Color(112, 171, 255)));
        summary.setMaximumSize(new Dimension(Integer.MAX_VALUE, 135)); p.add(summary); p.add(Box.createVerticalStrut(18));
        JPanel log = operationsCard(); log.setLayout(new BorderLayout(0, 14)); log.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel logHeader = new JPanel(new BorderLayout()); logHeader.setOpaque(false);
        logHeader.add(operationsLabel("EVENT FEED", 13, new Color(230, 244, 248), true), BorderLayout.WEST);
        logHeader.add(operationsLabel("●  CURRENT SESSION", 10, new Color(71, 216, 193), true), BorderLayout.EAST); log.add(logHeader, BorderLayout.NORTH);
        JList<String> list = new JList<>(alertHistory); list.setFixedCellHeight(58); list.setBackground(new Color(17, 43, 59));
        list.setCellRenderer((source, value, index, selected, focus) -> {
            String[] parts = value.split("  ·  ", 3); String level = parts.length > 1 ? parts[1] : "EVENT";
            Color accent = level.equals("CRITICAL") || level.equals("BLOCKAGE") ? new Color(255, 142, 120) : level.equals("REOPENING") ? new Color(83, 221, 186) : new Color(117, 181, 255);
            JPanel row = new JPanel(new BorderLayout(16, 0)); row.setOpaque(true); row.setBackground(selected ? new Color(30, 72, 88) : new Color(17, 43, 59));
            row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(37, 69, 83)), new EmptyBorder(8, 10, 8, 10)));
            JLabel badge = operationsLabel("●  " + level, 11, accent, true); badge.setPreferredSize(new Dimension(120, 30)); row.add(badge, BorderLayout.WEST);
            row.add(operationsLabel(parts.length > 2 ? parts[2] : value, 13, new Color(222, 238, 242), false), BorderLayout.CENTER);
            row.add(operationsLabel(parts[0], 11, new Color(131, 159, 173), false), BorderLayout.EAST); return row;
        });
        JLabel empty = operationsLabel("No events yet. Run a scenario to populate the session feed.", 13, new Color(147, 174, 187), false);
        JPanel feed = new JPanel(new BorderLayout()); feed.setOpaque(false); feed.add(empty, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(list); scroll.setBorder(null); scroll.getViewport().setBackground(new Color(17, 43, 59)); feed.add(scroll, BorderLayout.CENTER);
        Runnable refresh = () -> { count.setText(String.valueOf(alertHistory.size())); active.setText(String.valueOf(closedEdges.size())); empty.setVisible(alertHistory.isEmpty()); };
        alertHistory.addListDataListener(new javax.swing.event.ListDataListener() {
            public void intervalAdded(javax.swing.event.ListDataEvent e) { refresh.run(); }
            public void intervalRemoved(javax.swing.event.ListDataEvent e) { refresh.run(); }
            public void contentsChanged(javax.swing.event.ListDataEvent e) { refresh.run(); }
        }); refresh.run();
        log.add(feed, BorderLayout.CENTER); log.setPreferredSize(new Dimension(750, 400)); log.setMaximumSize(new Dimension(Integer.MAX_VALUE, 600)); p.add(log); return p;
    }

    private JPanel alertMetric(String caption, JLabel value, String description, Color accent) {
        JPanel card = operationsCard(); card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(operationsLabel("●  " + caption, 10, accent, true)); card.add(Box.createVerticalStrut(8)); card.add(value);
        card.add(Box.createVerticalStrut(4)); card.add(operationsLabel(description, 11, new Color(147, 174, 187), false)); return card;
    }

    private void refreshInspector() {
        var edge = network.edges().stream().filter(e -> e.id().equals(inspectedEdge)).findFirst().orElse(null);
        if (edge == null) { inspectorDetails.setText("Select a road segment on the 3D map."); closeInspected.setEnabled(false); openInspected.setEnabled(false); return; }
        boolean closed = closedEdges.contains(edge.id());
        String route = current == null ? "calculation pending" : current.simulatedRoute().edges().contains(edge.id()) ? "resulting route" : current.normalRoute().edges().contains(edge.id()) ? "original route" : "outside routes";
        inspectorDetails.setText(edge.id() + " · " + english(edge.name()) + " · " + edge.from() + "–" + edge.to() + " · " + edge.distanceKm() + " km · " + (closed ? "BLOCKED" : "available") + " · " + route + " · synthetic source");
        closeInspected.setEnabled(!closed); openInspected.setEnabled(closed);
    }

    private final class Graph extends JPanel {
        Graph() { setBackground(Color.WHITE); setPreferredSize(new Dimension(700, 400)); setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE)); }
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics); Graphics2D g = (Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double scale = Math.min((getWidth()-80.0)/900.0, (getHeight()-60.0)/585.0);
            if (scale <= 0) { g.dispose(); return; }
            g.translate((getWidth()-900.0*scale)/2, (getHeight()-585.0*scale)/2); g.scale(scale, scale);
            Map<String,RoadNetwork.Node> nodes = new HashMap<>(); network.nodes().forEach(n -> nodes.put(n.id(), n));
            for (var edge : network.edges()) {
                var a = nodes.get(edge.from()); var b = nodes.get(edge.to());
                boolean closed = closedEdges.contains(edge.id());
                boolean selected = current != null && current.simulatedRoute().edges().contains(edge.id());
                boolean original = current != null && current.normalRoute().edges().contains(edge.id()) && !selected;
                g.setColor(closed ? new Color(198, 70, 70) : selected ? TEAL : original ? new Color(60, 110, 170) : new Color(180, 197, 205));
                g.setStroke(new BasicStroke(selected || closed || original ? 9 : 5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10, closed || original ? new float[]{14, 9} : null, 0));
                g.draw(new Line2D.Double(a.x(), a.y(), b.x(), b.y()));
                g.setFont(new Font("SansSerif", Font.PLAIN, 14)); g.setColor(NAVY); g.drawString(edge.id(), (a.x()+b.x())/2, (a.y()+b.y())/2-10);
            }
            for (var node : network.nodes()) { g.setColor(Color.WHITE); g.fillOval(node.x()-15,node.y()-15,30,30); g.setColor(TEAL); g.setStroke(new BasicStroke(4)); g.drawOval(node.x()-15,node.y()-15,30,30); g.setColor(NAVY); g.setFont(new Font("SansSerif",Font.BOLD,15)); g.drawString(node.id(),node.x()-5,node.y()+5); g.drawString(english(node.name()),node.x()-30,node.y()+38); }
            g.dispose();
        }
    }
}
