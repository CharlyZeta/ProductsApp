package ar.com.dual.ProductsApp.Model;

import lombok.Data;

@Data
public class CategoryDTO {
    private Long id;
    private String name;
    private String slug;
    private String description;
    private Integer displayOrder;
    private Long parentCategoryId;
}