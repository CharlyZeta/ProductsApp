package ar.com.dual.ProductsApp.Model;

import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import ar.com.dual.ProductsApp.Model.PriceCoefficients;
import org.springframework.beans.factory.annotation.Autowired;

@Data
public class ProductDTO {
    private Long id;
    private String name;
    private String description;
    private String short_description;
    private String sku;
    private String stock_status;
    private String weight;
    private Dimension dimensions; // Ahora el tipo es Dimension
    private List<ProductImage> images;
    private List<CategoryDTO> categories; // Usaremos un DTO para Category para evitar la recursión
    private String price;
    private String regular_price;
    private String sale_price;



    private BigDecimal basePercentageValue; // Necesitas tener este valor disponible

    public BigDecimal getPriceValue() {
        try {
            return new BigDecimal(this.price != null ? this.price : "0").setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            System.err.println("Error al convertir price a BigDecimal: " + e.getMessage());
            return BigDecimal.ZERO;
        }
    }

    public BigDecimal getRegularPriceValue() {
        try {
            return new BigDecimal(this.regular_price != null ? this.regular_price : "0").setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            System.err.println("Error al convertir regular_price a BigDecimal: " + e.getMessage());
            return BigDecimal.ZERO;
        }
    }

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

    public BigDecimal getDiscountPercentage() {
        BigDecimal regularPrice = getRegularPriceValue();
        BigDecimal salePrice = getSalePriceValue();
        if (salePrice != null && regularPrice.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal discount = regularPrice.subtract(salePrice);
            return discount.divide(regularPrice, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")).setScale(2, RoundingMode.HALF_UP);
        }
        return null;
    }

}