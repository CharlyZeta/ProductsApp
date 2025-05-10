package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Model.ProductImage;
import ar.com.dual.ProductsApp.Repository.ProductRepository;
import ar.com.dual.ProductsApp.Repository.CategoryRepository;
import ar.com.dual.ProductsApp.View.DTO.ProductGridItemDTO;
import ar.com.dual.ProductsApp.View.DTO.CategoryFilterDTO;
import org.hibernate.Hibernate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ProductViewService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final NumberFormat currencyFormatter;

    public ProductViewService(ProductRepository productRepository, CategoryRepository categoryRepository) {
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
            // Buscar la imagen con position == 0 y que tenga un src válido.
            // Asumimos que ProductImage tiene un método getPosition().
            Optional<ProductImage> mainImageOpt = product.getImages().stream()
                    .filter(img -> img.getPosition() != null && img.getPosition() == 0 && img.getSrc() != null && !img.getSrc().isEmpty())
                    .findFirst();

            if (mainImageOpt.isPresent()) {
                mainImageSrc = mainImageOpt.get().getSrc();
            } else {
                // Fallback opcional: si no hay imagen con position == 0,
                // podrías tomar la primera imagen válida de la lista como antes,
                // o simplemente dejar mainImageSrc como null.
                // Para ser estrictos con "posición cero", si no existe, no hay imagen principal definida por esa regla.
                // Si deseas un fallback a la "primera imagen válida de la lista si la de posición 0 no existe":
                /*
                mainImageSrc = product.getImages().stream()
                    .filter(img -> img.getSrc() != null && !img.getSrc().isEmpty())
                    .findFirst() // Toma la primera imagen válida de la lista actual
                    .map(ProductImage::getSrc)
                    .orElse(null);
                */
                // Por ahora, seremos estrictos: si no hay position 0 válida, mainImageSrc queda null.
                // Si la lista de imágenes está ordenada por posición en la entidad Product (usando @OrderBy("position ASC")),
                // podrías simplemente tomar product.getImages().get(0) si la lista no está vacía.
            }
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
                .collect(Collectors.toList());
    }
}