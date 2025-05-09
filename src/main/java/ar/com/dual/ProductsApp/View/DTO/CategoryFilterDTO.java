package ar.com.dual.ProductsApp.View.DTO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.Objects;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CategoryFilterDTO {
    private Long id;
    private String name;

    // Importante para el correcto funcionamiento del MultiSelectComboBox
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CategoryFilterDTO that = (CategoryFilterDTO) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() { // Útil para debugging y si no se usa setItemLabelGenerator
        return name;
    }
}