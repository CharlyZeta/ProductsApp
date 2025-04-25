package ar.com.dual.ProductsApp.Model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@EqualsAndHashCode(exclude = "products") // Avoid circular dependency issues
@ToString(exclude = "products")
public class ProductImage {
    @Id
    private Long id;

    private String src;  // URL completa de la imagen
    private String name;  // Nombre del archivo de imagen
    private String alt;  // Texto alternativo

    @ManyToMany(mappedBy = "images")
    @JsonIgnore
    private List<Product> products = new ArrayList<>();

    // Campos adicionales útiles
    private Integer position;  // Posición/orden de la imagen utilizada a futuro para el front
    private Boolean isPrimary = false; // Si es la imagen principal

    public ProductImage() {}

    public ProductImage(Long id, String src, String alt) {
        this.id = id;
        this.src = src;
        this.alt = alt;
    }
}