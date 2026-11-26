package pe.viaresiliente.desktop;

import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.scene.Group;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import pe.viaresiliente.roads.SimulationService;

import javax.swing.SwingUtilities;
import javax.swing.JFrame;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Prueba opcional con sesión gráfica y soporte JavaFX 3D. */
@EnabledIfSystemProperty(named = "viaresiliente.test.fx", matches = "true")
class Road3DAnimationTest {
    @Test void carsStartOnCalculatedAlternative() throws Exception {
        assumeTrue(!java.awt.GraphicsEnvironment.isHeadless(), "Se requiere una sesión gráfica");
        var service = new SimulationService();
        var result = service.simulateScenario("A", "F", List.of("T-07"));
        AtomicReference<Road3DPanel> ref = new AtomicReference<>();
        AtomicReference<JFrame> frame = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ref.set(new Road3DPanel(service.network()));
            JFrame window = new JFrame("Prueba 3D");
            window.setContentPane(ref.get()); window.pack(); window.setVisible(true);
            frame.set(window);
        });
        try {
        CountDownLatch built = new CountDownLatch(1);
        Platform.runLater(built::countDown);
        assertTrue(built.await(15, TimeUnit.SECONDS));
        assumeTrue(Platform.isSupported(ConditionalFeature.SCENE3D), "Se requiere aceleración 3D");
        ref.get().setResult(result, true);
        // En equipos lentos los pulsos 3D pueden tardar más que el tiempo de pared.
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        AtomicReference<Boolean> secondVisible = new AtomicReference<>(false);
        while (!secondVisible.get() && System.nanoTime() < deadline) {
            Thread.sleep(200);
            CountDownLatch sampled = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    var field = Road3DPanel.class.getDeclaredField("vehicles"); field.setAccessible(true);
                    var vehicles = (List<?>) field.get(ref.get());
                    secondVisible.set(vehicles.size() > 1 && ((Group) vehicles.get(1)).isVisible());
                } catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
                finally { sampled.countDown(); }
            });
            assertTrue(sampled.await(10, TimeUnit.SECONDS));
        }
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch checked = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                var vehiclesField = Road3DPanel.class.getDeclaredField("vehicles"); vehiclesField.setAccessible(true);
                var playbackField = Road3DPanel.class.getDeclaredField("playbacks"); playbackField.setAccessible(true);
                var vehicles = (List<?>) vehiclesField.get(ref.get()); var playbacks = (List<?>) playbackField.get(ref.get());
                assertEquals(3, vehicles.size()); assertEquals(3, playbacks.size());
                assertTrue(((Group) vehicles.get(0)).isVisible()); assertTrue(((Group) vehicles.get(1)).isVisible());
                var position = ((RoutePlayback) playbacks.get(0)).position();
                assertTrue(result.simulatedRoute().edges().contains(position.edgeId()));
                assertNotEquals("T-07", position.edgeId());
                assertTrue(position.x() > 294, "El primer vehículo debe haber avanzado");
            } catch (Throwable error) { failure.set(error); } finally { checked.countDown(); }
        });
        assertTrue(checked.await(10, TimeUnit.SECONDS));
        if(failure.get()!=null) throw new AssertionError(failure.get());
        ref.get().pauseAnimation();
        } finally {
            SwingUtilities.invokeAndWait(() -> frame.get().dispose());
        }
    }
}
