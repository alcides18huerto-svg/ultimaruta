package pe.viaresiliente.desktop;

import org.junit.jupiter.api.Test;
import javax.swing.*;
import java.awt.*;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class DesktopApplicationTest {
    @Test void sectionsBuildAndControlsInvokeTheirServices() throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                Constructor<DesktopApplication> constructor = DesktopApplication.class.getDeclaredConstructor();
                constructor.setAccessible(true);
                DesktopApplication app = constructor.newInstance();
                for (String section : new String[]{"overview", "simulator", "laboratory", "data", "resiliencePage", "alertsPage"}) {
                    Method method = DesktopApplication.class.getDeclaredMethod(section);
                    method.setAccessible(true);
                    JPanel panel = (JPanel) method.invoke(app);
                    assertTrue(panel.getComponentCount() > 0, section);
                    if (section.equals("laboratory")) {
                        JButton classify = findButton(panel, "Run ID3 classification");
                        assertNotNull(classify); classify.doClick();
                        assertTrue(containsText(panel, "INTERRUPTED"));
                    }
                }
            } catch (Throwable error) { failure.set(error); }
        });
        if (failure.get() != null) throw new AssertionError(failure.get());
    }

    @Test void choosingAnEdgeActivatesItsClosure() throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                Constructor<DesktopApplication> constructor = DesktopApplication.class.getDeclaredConstructor();
                constructor.setAccessible(true);
                DesktopApplication app = constructor.newInstance();
                Method method = DesktopApplication.class.getDeclaredMethod("simulator"); method.setAccessible(true); method.invoke(app);
                var blockedField = DesktopApplication.class.getDeclaredField("blocked"); blockedField.setAccessible(true);
                JComboBox<?> blocked = (JComboBox<?>) blockedField.get(app);
                for (int i=0;i<blocked.getItemCount();i++) if (blocked.getItemAt(i).toString().startsWith("T-07")) blocked.setSelectedIndex(i);
                var closedField = DesktopApplication.class.getDeclaredField("closedEdges"); closedField.setAccessible(true);
                assertEquals(java.util.Set.of("T-07"), closedField.get(app));
                var alertField = DesktopApplication.class.getDeclaredField("blockageAlert"); alertField.setAccessible(true);
                JLabel alert = (JLabel) alertField.get(app);
                assertTrue(alert.getText().contains("ALERT"));
                assertTrue(alert.getText().contains("T-07"));
                blocked.setSelectedIndex(0);
                assertEquals("No blocked road segments.", alert.getText());
            } catch (Throwable error) { failure.set(error); }
        });
        if (failure.get() != null) throw new AssertionError(failure.get());
    }

    @Test void inspectorClosesAndReopensRoadAndRecordsAlerts() throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                var constructor = DesktopApplication.class.getDeclaredConstructor(); constructor.setAccessible(true);
                var app = constructor.newInstance();
                var simulator = DesktopApplication.class.getDeclaredMethod("simulator"); simulator.setAccessible(true); simulator.invoke(app);
                var selected = DesktopApplication.class.getDeclaredField("inspectedEdge"); selected.setAccessible(true); selected.set(app, "T-07");
                var refresh = DesktopApplication.class.getDeclaredMethod("refreshInspector"); refresh.setAccessible(true); refresh.invoke(app);
                var close = DesktopApplication.class.getDeclaredField("closeInspected"); close.setAccessible(true);
                var open = DesktopApplication.class.getDeclaredField("openInspected"); open.setAccessible(true);
                var closures = DesktopApplication.class.getDeclaredField("closedEdges"); closures.setAccessible(true);
                var history = DesktopApplication.class.getDeclaredField("alertHistory"); history.setAccessible(true);
                ((JButton)close.get(app)).doClick();
                assertEquals(java.util.Set.of("T-07"), closures.get(app));
                ((JButton)open.get(app)).doClick();
                assertTrue(((java.util.Set<?>) closures.get(app)).isEmpty());
                var entries = (DefaultListModel<?>)history.get(app);
                assertTrue(entries.get(0).toString().contains("REOPENING"));
                assertTrue(entries.get(1).toString().contains("BLOCKAGE"));
            } catch (Throwable error) { failure.set(error); }
        });
        if (failure.get()!=null) throw new AssertionError(failure.get());
    }

    private static JButton findButton(Container container, String text) {
        for (Component c : container.getComponents()) {
            if (c instanceof JButton b && text.equals(b.getText())) return b;
            if (c instanceof Container child) { JButton found = findButton(child, text); if (found != null) return found; }
        }
        return null;
    }

    private static boolean containsText(Container container, String text) {
        for (Component c : container.getComponents()) {
            if (c instanceof JLabel label && label.getText().contains(text)) return true;
            if (c instanceof Container child && containsText(child, text)) return true;
        }
        return false;
    }
}
