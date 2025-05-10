package ar.com.dual.ProductsApp.Model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Data
//@EqualsAndHashCode(exclude = "products") // Avoid circular dependency issues
//@ToString(exclude = "products")
public class ProductImage {
    @Id
    private Long id;

    private String src;  // URL completa de la imagen
    private String name;  // Nombre del archivo de imagen
    private String alt;  // Texto alternativo

    @ManyToMany(mappedBy = "images") // Lado INVERSO (no dueño) de la relación
    @JsonIgnore
    private List<Product> products = new ArrayList<>();

    // Campos adicionales útiles
    @JsonProperty("position")
    private Integer position;  // Posición/orden de la imagen utilizada a futuro para el front

    private Boolean isPrimary = false; // Si es la imagen principal

    public ProductImage() {}

    public ProductImage(Long id, String src, String alt) {
        this.id = id;
        this.src = src;
        this.alt = alt;
    }
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ProductImage that = (ProductImage) o;
        // Si el ID es null, las entidades no persistidas solo son iguales si son la misma instancia.
        // Si el ID no es null, la igualdad se basa solo en el ID.
        if (id == null) return false; // O podrías comparar otros campos si id es null
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        // Si el ID es null, usa el hashCode del objeto.
        // Si el ID no es null, usa el hashCode del ID.
        return Objects.hash(id); // O Objects.hashCode(id) si id puede ser null y quieres 0 para null
    }
}