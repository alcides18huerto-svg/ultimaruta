package pe.viaresiliente.roads;
import java.util.Set;
/** Prueba sin Maven ni JUnit para comprobar el motor con javac/java. */
public class RouteEngineSelfTest {
    public static void main(String[] args){
        RoadNetwork net=new RoadNetwork();RouteEngine engine=new RouteEngine();
        var base=engine.route(net,"H","D",Set.of());
        var closure=engine.route(net,"H","D",Set.of("T-03"));
        var isolated=engine.route(net,"H","D",Set.of("T-03","T-06","T-08"));
        require(base.reachable() && Math.abs(base.distanceKm()-19.3)<1e-9,"ruta base");
        require(closure.reachable() && Math.abs(closure.distanceKm()-21.3)<1e-9,"ruta alternativa");
        require(!closure.edges().contains("T-03"),"el cierre no debe aparecer en ruta");
        require(!isolated.reachable(),"nodo aislado");
        System.out.println("OK: 4 comprobaciones del motor vial Java 21 superadas.");
    }
    static void require(boolean ok,String name){if(!ok)throw new AssertionError("Fallo: "+name);}
}
