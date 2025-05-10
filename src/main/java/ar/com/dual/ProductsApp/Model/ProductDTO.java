package ar.com.dual.ProductsApp.Model;

import com.fasterxml.jackson.annotation.JacksonInject;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.CascadeType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;


@Data
public class ProductDTO {
    private Long id;
    private String name;
    private String description;
    private String short_description;
    private String sku;
    private String stock_status;
    private String status;

    @JsonProperty("stock_quantity")
    private Integer stockQuantity;

    private List<WooCommerceAttributeDTO> attributes;

    private WooCommerceLinksDTO _links;

    private String global_unique_id;

    private String permalink;

    private String weight;

    private Dimension dimensions;

    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE}) // O CascadeType.ALL
    @JoinTable(
            name = "product_product_image", // Nombre de tu tabla de unión
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "image_id")
    )
    private List<ProductImage> images = new ArrayList<>();

    @JsonProperty("categories")
    private List<CategoryDTO> categories;
    private String price;
    private String regular_price;
    private String sale_price;


    @JsonIgnore
    private BigDecimal basePercentageValue;

    @JsonIgnore
    public BigDecimal getPriceValue() {
        try {
            return new BigDecimal(this.price != null ? this.price : "0").setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            System.err.println("Error al convertir price a BigDecimal: " + e.getMessage());
            return BigDecimal.ZERO;
        }
    }

    @JsonIgnore
    public BigDecimal getRegularPriceValue() {
        try {
            return new BigDecimal(this.regular_price != null ? this.regular_price : "0").setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            System.err.println("Error al convertir regular_price a BigDecimal: " + e.getMessage());
            return BigDecimal.ZERO;
        }
    }

    @JsonIgnore
    public BigDecimal getSalePriceValue() {
        if (this.sale_price != null && !this.sale_price.isEmpty()) {
            try {
                return new BigDecimal(this.sale_price).setScale(2, RoundingMode.HALF_UP);
            } catch (NumberFormatException e) {
                System.err.println("Error al convertir sale_price a BigDecimal: " + e.getMessage());
                return null;
            }
        }
        return null;
    }

    @JsonIgnore
    public BigDecimal getDiscountPercentage() {
        BigDecimal regularPrice = getRegularPriceValue();
        BigDecimal salePrice = getSalePriceValue();
        if (salePrice != null && regularPrice.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal discount = regularPrice.subtract(salePrice);
            return discount.divide(regularPrice, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")).setScale(2, RoundingMode.HALF_UP);
        }
        return null;
    }
//    public String getProductLink() {
//        return permalink;
//    }
//
//    public void setProductLink(String permalink) {
//        this.permalink = permalink;
//    }

}