package ar.com.dual.ProductsApp.Model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

@Data
public class CategoryDTO {
    private Long id;
    private String name;
    private String slug;
    private String description;

    @JsonIgnore
    private Integer displayOrder;

    @JsonIgnore
    private Long parentCategoryId;
}