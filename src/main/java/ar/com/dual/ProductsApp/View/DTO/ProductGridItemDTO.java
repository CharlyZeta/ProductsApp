package ar.com.dual.ProductsApp.View.DTO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductGridItemDTO {
    // private Long id; // Descomentar si se necesita el ID en la grilla para futuras acciones
    private String name;
    private String sku;
    private String formattedPrice; // Precio ya formateado como String
    private Integer stockQuantity;
    private String stockStatusApi; // El stock_status original de la API
    private String mainImageSrc;   // URL de la imagen principal
}