package pe.viaresiliente.ml;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.Map;

@RestController
@RequestMapping("/api/ml")
public class MlController {
    public record ClassifyRequest(String evento,String lluvia,String pendiente) {}
    private final MlDemoService service;
    public MlController(MlDemoService service){this.service=service;}
    @GetMapping("/status") public MlDemoService.MlStatus status(){return service.info();}
    @GetMapping("/evaluation") public MlDemoService.Evaluation evaluation(){return service.evaluate();}
    @PostMapping("/classify")
    public MlDemoService.Classification classify(@RequestBody ClassifyRequest request){
        return service.classify(request.evento(),request.lluvia(),request.pendiente());
    }
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String,String> badRequest(IllegalArgumentException error){return Map.of("error",error.getMessage());}
}
