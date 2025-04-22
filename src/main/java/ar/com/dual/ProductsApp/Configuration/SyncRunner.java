package ar.com.dual.ProductsApp.Configuration;
import ar.com.dual.ProductsApp.Services.ProductSyncService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!test") // No ejecutar durante tests
public class SyncRunner implements CommandLineRunner {

    private final ProductSyncService syncService;
    private final boolean runOnStartup;
    private final int initialDelay;

    public SyncRunner(ProductSyncService syncService,
                      @Value("${app.sync.on-startup:false}") boolean runOnStartup,
                      @Value("${app.sync.initial-delay:0}") int initialDelay) {
        this.syncService = syncService;
        this.runOnStartup = runOnStartup;
        this.initialDelay = initialDelay;
    }

    @Override
    public void run(String... args) throws Exception {
        if (runOnStartup) {
            Thread.sleep(initialDelay);
            syncService.fullSynchronization()
                    .thenAccept(result -> {
                        if (result.isSuccess()) {
                            System.out.println("✅ Sincronización inicial completada");
                        } else {
                            System.err.println("❌ Falló sincronización: " + result.getErrorMessage());
                        }
                    });
        }
    }
}
