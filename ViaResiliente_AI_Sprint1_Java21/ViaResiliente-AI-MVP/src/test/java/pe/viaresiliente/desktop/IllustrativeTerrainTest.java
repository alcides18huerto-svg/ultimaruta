package pe.viaresiliente.desktop;

import org.junit.jupiter.api.Test;
import pe.viaresiliente.roads.RoadNetwork;
import static org.junit.jupiter.api.Assertions.*;

class IllustrativeTerrainTest {
    @Test void roadCorridorsRemainLevelWhileDistantTerrainHasRelief() {
        var terrain = new IllustrativeTerrain(new RoadNetwork().snapshot());
        assertEquals(15.0, terrain.height((105 - 450) * .7, (252 - 300) * .7), 1e-6);
        assertTrue(terrain.height(-370, -250) < 15.0);
        assertEquals(terrain.height(-370, -250), terrain.height(-370, -250), 0.0);
    }
}
