package ar.com.dual.common.Sync;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SyncResult {
    private boolean success;
    private String errorMessage;
    private int totalItems;      // Total de ítems obtenidos de la fuente
    private int processedItems;  // Ítems que se intentaron procesar
    private int savedItems;      // Ítems guardados/actualizados exitosamente
    private int failedItems;     // Ítems que fallaron durante el procesamiento
    private long durationMillis; // Duración de la sincronización en milisegundos

    public SyncResult() {
        // Constructor por defecto
    }

    public void incrementProcessedItems() {
        this.processedItems++;
    }

    public void incrementFailedItems() {
        this.failedItems++;
    }

    @Override
    public String toString() {
        return String.format(
                "SyncResult{success=%s, totalItems=%d, processedItems=%d, savedItems=%d, failedItems=%d, durationMillis=%dms, errorMessage='%s'}",
                success, totalItems, processedItems, savedItems, failedItems, durationMillis, (errorMessage != null ? errorMessage : "")
        );
    }
}
    