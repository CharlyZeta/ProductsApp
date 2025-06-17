package ar.com.dual.Configuration; // O la nueva ubicación que elijas

import ar.com.dual.ProductsApp.Services.ProductSyncService;
import ar.com.dual.CustomersApp.Service.CustomerSyncService;
import ar.com.dual.common.Sync.SyncResult; // Importar la clase común

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Component
@Profile("!test") // No ejecutar durante tests
public class SyncRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SyncRunner.class);

    private final Optional<ProductSyncService> productSyncService;
    private final boolean runProductSyncOnStartup;
    private final int productSyncInitialDelayMillis;

    private final Optional<CustomerSyncService> customerSyncService;
    private final boolean runCustomerSyncOnStartup;
    private final int customerSyncInitialDelayMillis;

    // Aquí puedes añadir futuros servicios de sincronización (ej. OrderSyncService)
    // private final Optional<OrderSyncService> orderSyncService;
    // private final boolean runOrderSyncOnStartup;
    // private final int orderSyncInitialDelayMillis;

    @Autowired // Es buena práctica usar @Autowired en constructores con múltiples Optional
    public SyncRunner(
            Optional<ProductSyncService> productSyncService,
            @Value("${app.sync.products.on-startup:false}") boolean runProductSyncOnStartup,
            @Value("${app.sync.products.initial-delay-ms:0}") int productSyncInitialDelayMillis,

            Optional<CustomerSyncService> customerSyncService,
            @Value("${app.sync.customers.on-startup:false}") boolean runCustomerSyncOnStartup,
            @Value("${app.sync.customers.initial-delay-ms:0}") int customerSyncInitialDelayMillis
            // , Optional<OrderSyncService> orderSyncService, ...
    ) {
        this.productSyncService = productSyncService;
        this.runProductSyncOnStartup = runProductSyncOnStartup;
        this.productSyncInitialDelayMillis = productSyncInitialDelayMillis;

        this.customerSyncService = customerSyncService;
        this.runCustomerSyncOnStartup = runCustomerSyncOnStartup;
        this.customerSyncInitialDelayMillis = customerSyncInitialDelayMillis;
    }

    @Override
    public void run(String... args) {
        // Sincronización de Productos
        productSyncService.ifPresent(service -> {
            if (runProductSyncOnStartup) {
                scheduleSyncExecution(
                        "Productos",
                        service::fullSynchronization, // Referencia al método
                        productSyncInitialDelayMillis
                );
            }
        });

        // Sincronización de Clientes
        customerSyncService.ifPresent(service -> {
            if (runCustomerSyncOnStartup) {
                scheduleSyncExecution(
                        "Clientes",
                        service::fullCustomerSynchronization, // Referencia al método
                        customerSyncInitialDelayMillis
                );
            }
        });

        // Aquí llamarías a scheduleSyncExecution para otros servicios
    }

    private void scheduleSyncExecution(
            String syncName,
            Supplier<CompletableFuture<SyncResult>> syncTaskSupplier,
            int delayMillis) {

        log.info("Programando sincronización inicial de {} para ejecutarse después de {} ms.", syncName, delayMillis);

        // Usamos un ScheduledExecutorService para manejar el retraso sin bloquear el hilo principal del CommandLineRunner.
        // Creamos uno nuevo por tarea para asegurar que se cierre después.
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "SyncRunner-" + syncName + "-Scheduler");
            t.setDaemon(true); // Permite que la JVM se cierre aunque este hilo esté activo
            return t;
        });

        executor.schedule(() -> {
            try {
                log.info("Iniciando sincronización inicial de {}...", syncName);
                syncTaskSupplier.get() // Ejecuta el método de sincronización
                        .thenAccept(result -> handleSyncCompletion(syncName, result))
                        .exceptionally(ex -> handleSyncException(syncName, ex));
            } catch (Exception e) {
                log.error("Error inesperado al ejecutar la tarea de sincronización programada para {}.", syncName, e);
            } finally {
                // Es importante apagar el executor una vez que la tarea ha sido enviada (o completada si fuera síncrona)
                // En este caso, la tarea principal del schedule es lanzar la tarea asíncrona, por lo que podemos apagarlo después.
                executor.shutdown();
            }
        }, delayMillis, TimeUnit.MILLISECONDS);

        // Si no se apaga el executor aquí, y la tarea programada es la única tarea,
        // el executor.shutdown() dentro del schedule podría no ejecutarse si hay una excepción antes.
        // Sin embargo, como la tarea es asíncrona, el shutdown aquí es para el scheduler, no para la tarea en sí.
        // Una alternativa es no apagarlo aquí y confiar en que la JVM lo haga al ser daemon,
        // o usar un executor gestionado por Spring si se vuelve más complejo.
        // Para este caso simple, apagarlo después de schedule está bien.
    }

    private void handleSyncCompletion(String syncName, SyncResult result) {
        if (result.isSuccess()) {
            log.info("✅ Sincronización inicial de {} completada. Resultado: {}", syncName, result);
        } else {
            log.error("❌ Falló sincronización inicial de {}. Error: {}. Resultado: {}", syncName, result.getErrorMessage(), result);
        }
    }

    private Void handleSyncException(String syncName, Throwable ex) {
        log.error("❌ Excepción durante la sincronización inicial de {}.", syncName, ex);
        return null; // Requerido por exceptionally
    }
}