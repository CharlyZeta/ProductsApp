package ar.com.dual.ProductsApp.Model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class ProductImage {
    @Id
    private Long id;

    private String src;        // URL completa de la imagen
    private String name;       // Nombre del archivo de imagen
    private String alt;       // Texto alternativo

    // Relación muchos-a-uno con Product (opcional para navegación bidireccional)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    // Campos adicionales útiles
    private Integer position;  // Posición/orden de la imagen
    private Boolean isPrimary = false; // Si es la imagen principal

    // Constructor sin argumentos
    public ProductImage() {}

    // Constructor con campos básicos
    public ProductImage(Long id, String src, String alt) {
        this.id = id;
        this.src = src;
        this.alt = alt;
    }
}