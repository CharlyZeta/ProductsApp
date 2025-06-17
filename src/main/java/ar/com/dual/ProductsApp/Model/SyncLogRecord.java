package ar.com.dual.ProductsApp.Model;

import ar.com.dual.common.Sync.SyncStatus;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "sync_log_records")
@Data
@NoArgsConstructor
public class SyncLogRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // ID autoincremental
    private Long id;

    @Column(nullable = false)
    private LocalDateTime startTime;

    private LocalDateTime endTime; // Nullable hasta que termine

    @Enumerated(EnumType.STRING) // Guarda el nombre del enum (STARTED, COMPLETED, FAILED)
    @Column(nullable = false, length = 20)
    private SyncStatus status;

    private int totalProductsFetched; // Productos obtenidos de WooCommerce

    private int processedProducts; // Productos procesados internamente

    private int savedProducts; // Productos guardados en BD local

    @Column(length = 1000) // Permite mensajes de error más largos
    private String errorMessage; // Nullable si no hay error

    // Constructor útil (opcional, Lombok @Data ya genera getters/setters)
    public SyncLogRecord(LocalDateTime startTime, SyncStatus status) {
        this.startTime = startTime;
        this.status = status;
    }
}