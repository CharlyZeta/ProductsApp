package ar.com.dual.ProductsApp.View.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
public class ProductCardItemDTO {

    private Long id;
    private String name;
    private String shortDescription;
    private String formattedPrice;
    private String formattedSalePrice;
    private boolean isOnSale;
    private String mainImageSrc;
    private List<String> allImageSrcs;
    private String sku;
    private Integer stockQuantity;
    private String productLink;

    // Constructor explícito que coincide con la llamada en ProductViewService
    public ProductCardItemDTO(Long id, String name, String shortDescription,
                              String formattedPrice, String formattedSalePrice,
                              boolean isOnSale, String mainImageSrc, List<String> allImageSrcs,
                              String sku, Integer stockQuantity, String productLink
    ) {
        this.id = id;
        this.name = name;
        this.shortDescription = shortDescription;
        this.formattedPrice = formattedPrice;
        this.formattedSalePrice = formattedSalePrice;
        this.isOnSale = isOnSale;
        this.mainImageSrc = mainImageSrc;
        this.allImageSrcs = allImageSrcs;
        this.sku = sku;
        this.stockQuantity = stockQuantity;
        this.productLink = productLink;
        // ---------------------------------
    }

}