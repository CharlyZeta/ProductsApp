package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.ProductImage;
import ar.com.dual.ProductsApp.View.DTO.ProductGridItemDTO; // Importar el nuevo DTO
import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Repository.ProductRepository;
import org.hibernate.Hibernate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.text.NumberFormat;
import java.util.List;
import java.util.Comparator;
import java.util.Locale;
import java.util.stream.Collectors;
import ar.com.dual.ProductsApp.Repository.CategoryRepository;
import ar.com.dual.ProductsApp.View.DTO.CategoryFilterDTO;

@Service
public class ProductViewService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final NumberFormat currencyFormatter;

    public ProductViewService(ProductRepository productRepository, CategoryRepository categoryRepository) { // <-- MODIFICAR CONSTRUCTOR
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;

        Locale argentinaLocale = new Locale("es", "AR");
        this.currencyFormatter = NumberFormat.getCurrencyInstance(argentinaLocale);
        this.currencyFormatter.setMaximumFractionDigits(0);
        this.currencyFormatter.setMinimumFractionDigits(0);
    }

    @Transactional(readOnly = true)
    public List<ProductGridItemDTO> findAllForGrid(Specification<Product> spec) {
        List<Product> products = productRepository.findAll(spec);
        for (Product product : products) {
            Hibernate.initialize(product.getImages());
            // No es necesario inicializar categorías aquí si la especificación hace el join
        }
        return products.stream()
                .map(this::convertToProductGridItemDTO)
                .collect(Collectors.toList());
    }

    private ProductGridItemDTO convertToProductGridItemDTO(Product product) {
        String formattedPrice = "";
        if (product.getPrice() != null) {
            formattedPrice = currencyFormatter.format(product.getPrice());
        }
        String mainImageSrc = null;
        if (product.getImages() != null && !product.getImages().isEmpty()) {
            mainImageSrc = product.getImages().stream()
                    .filter(img -> img.getSrc() != null && !img.getSrc().isEmpty())
                    .min(Comparator.comparing(ProductImage::getId))
                    .map(ProductImage::getSrc)
                    .orElse(null);
        }
        return new ProductGridItemDTO(
                // product.getId(),
                product.getName(),
                product.getSku(),
                formattedPrice,
                product.getStockQuantity(),
                product.getStockStatus(),
                mainImageSrc
        );
    }

    @Transactional(readOnly = true)
    public List<CategoryFilterDTO> getAvailableCategoriesForFilter() {
        return categoryRepository.findAllOrderByName().stream()
                .map(category -> new CategoryFilterDTO(category.getId(), category.getName()))
                // .sorted(Comparator.comparing(CategoryFilterDTO::getName)) // No necesario si se ordena en la query
                .collect(Collectors.toList());
    }
}