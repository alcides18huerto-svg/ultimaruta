package pe.viaresiliente.roads;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api")
public class SimulationController {
    public record ScenarioRequest(String origin, String destination, List<String> blockedEdges) {}
    private final SimulationService service;
    public SimulationController(SimulationService service) {this.service=service;}
    @GetMapping("/network")
    public RoadNetwork.Snapshot network(){return service.network();}
    @GetMapping("/simulate")
    public SimulationService.Result simulate(@RequestParam(defaultValue="H") String origin,
                                             @RequestParam(defaultValue="D") String destination,
                                             @RequestParam(required=false) String blockedEdge){
        return service.simulate(origin,destination,blockedEdge);
    }
    @PostMapping("/scenarios")
    public SimulationService.ScenarioResult scenario(@RequestBody ScenarioRequest request) {
        return service.simulateScenario(request.origin(), request.destination(), request.blockedEdges());
    }
    @GetMapping("/health")
    public Map<String,Object> health(){return Map.of("status","UP","software","ÚLTIMA RUTA","phase","SPRINT_1_DEMO","source","SYNTHETIC","simulationsExecuted",service.scenariosExecuted());}
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String,String> badRequest(IllegalArgumentException error){return Map.of("error",error.getMessage());}
}
