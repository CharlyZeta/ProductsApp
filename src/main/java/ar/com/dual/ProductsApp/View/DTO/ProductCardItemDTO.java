package ar.com.dual.ProductsApp.View.DTO;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
// Si usas @AllArgsConstructor, asegúrate de que el orden de los campos abajo sea el mismo que en la llamada al constructor.
// import lombok.AllArgsConstructor;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor // Es bueno tener un constructor sin argumentos también
// @AllArgsConstructor // Si usas esto, el orden de los campos de abajo es crucial
public class ProductCardItemDTO {

    private Long id;
    private String name;
    private String shortDescription;
    private String formattedPrice;
    private String formattedSalePrice;
    private boolean isOnSale;
    private String mainImageSrc;
    private List<String> allImageSrcs;

    // Constructor explícito que coincide con la llamada en ProductViewService
    public ProductCardItemDTO(Long id, String name, String shortDescription,
                              String formattedPrice, String formattedSalePrice,
                              boolean isOnSale, String mainImageSrc, List<String> allImageSrcs) {
        this.id = id;
        this.name = name;
        this.shortDescription = shortDescription;
        this.formattedPrice = formattedPrice;
        this.formattedSalePrice = formattedSalePrice;
        this.isOnSale = isOnSale;
        this.mainImageSrc = mainImageSrc;
        this.allImageSrcs = allImageSrcs;
    }
}