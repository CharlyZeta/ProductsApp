package ar.com.dual.ProductsApp.Model;


import lombok.Data;
import java.util.List;

@Data
public class WooCommerceAttributeDTO {
    private Long id;
    private String name;
    private String slug;
    private Integer position;
    private Boolean visible;
    private Boolean variation;
    private List<String> options;
}