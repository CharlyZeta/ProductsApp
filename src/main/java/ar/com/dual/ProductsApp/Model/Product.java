package ar.com.dual.ProductsApp.Model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Entity
@Data
@EqualsAndHashCode(exclude = "images") // Avoid circular dependency issues
@ToString(exclude = "images")
public class Product {
    @Id
    private Long id;
    private String name;

    @Column(length = 5000)
    private String description;

    @Column(length = 2000)
    private String shortDescription;
    private String sku;
    private String stockStatus;
    private Double weight;
    private String dimensions;

    @Column(precision = 19, scale = 2)
    private BigDecimal price;

    @Column(precision = 19, scale = 2)
    private BigDecimal regularPrice;

    @Column(precision = 19, scale = 2)
    private BigDecimal salePrice;

    private String status;

    @JsonProperty("stock_quantity")
    private Integer stockQuantity;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "product_attributes", joinColumns = @JoinColumn(name = "product_id"))
    @MapKeyColumn(name = "attribute_name")
    @Column(name = "attribute_value")
    private Map<String, String> attributes = new HashMap<>();

    @Column(name = "global_unique_id")
    private String global_unique_id;

    @JsonProperty("permalink")
    private String productLink;

    @Transient
    private BigDecimal costoXD;

    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
            name = "product_product_image",
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "product_image_id")
    )
    private List<ProductImage> images = new ArrayList<>();

    @ManyToMany
    private List<Category> categories = new ArrayList<>();

    @Transient
    @JsonProperty("calculatedPrices")
    private Map<String, String> calculatedPricesMap;

    @PostLoad
    private void calculateCostoXD() {
        this.costoXD = (salePrice != null) ? salePrice : price;
    }

    // Helper methods to manage the relationship
    public void addImage(ProductImage image) {
        this.images.add(image);
        image.getProducts().add(this);
    }

    public void removeImage(ProductImage image) {
        this.images.remove(image);
        image.getProducts().remove(this);
    }

}