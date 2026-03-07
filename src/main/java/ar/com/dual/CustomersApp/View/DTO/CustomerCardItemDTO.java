package ar.com.dual.CustomersApp.View.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerCardItemDTO {
    private Long id;
    private String fullName;
    private String zoneAndAgent; // e.g., "Zone 1 - Alex"
    private String personalAddress;
    private String businessAddress;
    private String phone;
    private String email;
    private BigDecimal salesAmount; // Usar BigDecimal para moneda
    private String formattedSalesAmount; // e.g., "$1,250.75"
    private CustomerRating salesRating; // Enum para la calificación (Excellent, Average, Poor)
    private String productLink; // Si el cliente tiene un enlace a su perfil o similar

    // Para metadatos adicionales que se puedan mostrar en los detalles
    private Map<String, String> metaData;

    public enum CustomerRating {
        EXCELLENT, AVERAGE, POOR
    }
}