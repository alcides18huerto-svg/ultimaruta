package pe.viaresiliente;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import pe.viaresiliente.desktop.DesktopApplication;
@SpringBootApplication
public class ViaResilienteApplication {
    public static void main(String[] args) {
        if (java.util.Arrays.asList(args).contains("--fx-preview")) {
            pe.viaresiliente.desktop.FxPreview.launch();
            return;
        }
        if (java.util.Arrays.asList(args).contains("--api")) {
            String[] apiArgs = java.util.Arrays.stream(args)
                    .filter(arg -> !arg.equals("--api"))
                    .toArray(String[]::new);
            SpringApplication.run(ViaResilienteApplication.class, apiArgs);
            return;
        }
        DesktopApplication.launch();
    }
}
