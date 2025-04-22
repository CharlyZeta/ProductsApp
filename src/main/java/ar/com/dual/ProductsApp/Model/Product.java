package ar.com.dual.ProductsApp.Model;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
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

    @Transient
    private BigDecimal costoXD;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductImage> images = new ArrayList<>();

    @ManyToMany
    private List<Category> categories = new ArrayList<>();

    @PostLoad
    private void calculateCostoXD() {
        this.costoXD = (salePrice != null) ? salePrice : price;
    }
}
