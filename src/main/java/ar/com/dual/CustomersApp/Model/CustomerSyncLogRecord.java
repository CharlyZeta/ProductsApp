package ar.com.dual.CustomersApp.Model;

import ar.com.dual.common.Sync.SyncStatus; // Puedes reutilizar el Enum SyncStatus
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "customer_sync_log_records") // Nombre de tabla específico para logs de clientes
@Data
@NoArgsConstructor
public class CustomerSyncLogRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    private LocalDateTime startTime;
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    private SyncStatus status; // Reutilizamos el enum SyncStatus

    @Column(length = 1000) // Para mensajes de error largos
    private String errorMessage;

    // Campos específicos para el conteo de la sincronización de clientes
    private Integer totalItemsFetched;
    private Integer processedItems;
    private Integer savedItems;
    // No necesitamos 'syncType' aquí porque esta entidad es específica para clientes

    public CustomerSyncLogRecord(LocalDateTime startTime, SyncStatus status) {
        this.startTime = startTime;
        this.status = status;
    }
}