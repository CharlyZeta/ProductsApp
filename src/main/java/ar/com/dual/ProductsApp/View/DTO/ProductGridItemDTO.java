// En: D:/ProyectosDual/ProductsApp/src/main/java/ar/com/dual/ProductsApp/View/DTO/ProductGridItemDTO.java
package ar.com.dual.ProductsApp.View.DTO;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ProductGridItemDTO {
    private Long id;
    private String name;
    private String sku;
    private String formattedPrice;
    private Integer stockQuantity;
    private String stockStatus;
    private String mainImageSrc;
    private String productLink;

    private String plan30Dias;
    private String plan52Dias;
    private String plan78Dias;
    private String plan104Dias;
    private String plan156Dias;
    private String plan208Dias;

    public ProductGridItemDTO(Long id, String name, String sku, String formattedPrice,
                              Integer stockQuantity, String stockStatus, String mainImageSrc, String productLink,
                              String plan30Dias, String plan52Dias, String plan78Dias,
                              String plan104Dias, String plan156Dias, String plan208Dias) {
        this.id = id;
        this.name = name;
        this.sku = sku;
        this.formattedPrice = formattedPrice;
        this.stockQuantity = stockQuantity;
        this.stockStatus = stockStatus;
        this.mainImageSrc = mainImageSrc;
        this.productLink = productLink;
        this.plan30Dias = plan30Dias;
        this.plan52Dias = plan52Dias;
        this.plan78Dias = plan78Dias;
        this.plan104Dias = plan104Dias;
        this.plan156Dias = plan156Dias;
        this.plan208Dias = plan208Dias;
    }
}
    