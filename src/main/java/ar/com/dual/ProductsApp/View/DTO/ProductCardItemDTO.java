package ar.com.dual.ProductsApp.View.DTO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductCardItemDTO {
    private Long id;
    private String name;
    private String shortDescription;
    private String formattedPrice; // Precio principal a mostrar
    private String formattedSalePrice; // Precio de oferta, si aplica
    private boolean onSale;
    private String mainImageSrc; // Para la imagen de portada
    private List<String> allImageSrcs; // Para el carrusel dentro de la tarjeta
    private BigDecimal originalPrice; // Para pasar al servicio de precios
}