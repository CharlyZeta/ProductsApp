package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Model.ProductImage;
import ar.com.dual.ProductsApp.Repository.ProductRepository;
import ar.com.dual.ProductsApp.Repository.CategoryRepository;
import ar.com.dual.ProductsApp.View.DTO.ProductGridItemDTO;
import ar.com.dual.ProductsApp.View.DTO.CategoryFilterDTO;
import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.NumberFormat;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ProductViewService {

    private static final Logger log = LoggerFactory.getLogger(ProductViewService.class);
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final NumberFormat currencyFormatter;

    public ProductViewService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;

        Locale argentinaLocale = new Locale("es", "AR");
        this.currencyFormatter = NumberFormat.getCurrencyInstance(argentinaLocale);
        // Configuración del formateador para la grilla (ej. sin decimales si así lo prefieres para la grilla)
        this.currencyFormatter.setMaximumFractionDigits(0);
        this.currencyFormatter.setMinimumFractionDigits(0);
    }

    @Transactional(readOnly = true)
    public List<ProductGridItemDTO> findAllForGrid(Specification<Product> spec) {
        List<Product> products = productRepository.findAll(spec);
        // No es estrictamente necesario inicializar imágenes aquí si convertToProductGridItemDTO
        // solo necesita la URL de la imagen principal y la lógica dentro de ese método
        // ya maneja la carga si es LAZY.
        // Sin embargo, si la relación Product->ProductImage es LAZY, es una buena práctica
        // asegurarse de que estén disponibles si se van a acceder.
        for (Product product : products) {
            Hibernate.initialize(product.getImages()); // Asegura que las imágenes estén cargadas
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
            // Prioridad 1: Imagen marcada como isPrimary = true
            Optional<ProductImage> primaryImageOpt = product.getImages().stream()
                    .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()) && img.getSrc() != null && !img.getSrc().isEmpty())
                    .findFirst();

            if (primaryImageOpt.isPresent()) {
                mainImageSrc = primaryImageOpt.get().getSrc();
            } else {
                // Prioridad 2: Imagen con position = 0 (o la menor posición válida)
                mainImageSrc = product.getImages().stream()
                        .filter(img -> img.getPosition() != null && img.getSrc() != null && !img.getSrc().isEmpty())
                        .min(Comparator.comparing(ProductImage::getPosition)) // Toma la de menor posición
                        .map(ProductImage::getSrc)
                        .orElseGet(() ->
                                // Fallback final: primera imagen válida de la lista si ninguna cumple criterios anteriores
                                product.getImages().stream()
                                        .filter(img -> img.getSrc() != null && !img.getSrc().isEmpty())
                                        .findFirst()
                                        .map(ProductImage::getSrc)
                                        .orElse(null)
                        );

                if (mainImageSrc != null && product.getId() != null) {
                    log.trace("Producto ID {}: No se encontró imagen con isPrimary=true. Usando imagen por posición o primera disponible.", product.getId());
                } else if (mainImageSrc == null && product.getId() != null) {
                    log.trace("Producto ID {}: No tiene imágenes válidas para mostrar en la grilla.", product.getId());
                }
            }
        }

        return new ProductGridItemDTO(
                product.getId(), // <-- ID del producto para la funcionalidad de "Detalles"
                product.getName(),
                product.getSku(),
                formattedPrice,
                product.getStockQuantity(),
                product.getStockStatus(), // El campo de estado de stock de tu entidad Product
                mainImageSrc
        );
    }

    @Transactional(readOnly = true)
    public List<CategoryFilterDTO> getAvailableCategoriesForFilter() {
        return categoryRepository.findAllOrderByName().stream()
                .map(category -> new CategoryFilterDTO(category.getId(), category.getName()))
                .collect(Collectors.toList());
    }

    // --- MÉTODO NECESARIO PARA LA VISTA DE DETALLES ---
    @Transactional(readOnly = true)
    public Product findProductByIdForDetailView(Long productId) {
        log.debug("Buscando producto con ID: {} para vista de detalles.", productId);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> {
                    log.warn("Producto no encontrado con ID: {}", productId);
                    return new NoSuchElementException("Producto no encontrado con ID: " + productId);
                });

        // Inicializar colecciones LAZY que se usarán en el componente Details
        log.trace("Inicializando colecciones para producto ID: {}", productId);
        Hibernate.initialize(product.getImages());
        Hibernate.initialize(product.getCategories());

        // Si 'attributes' es una colección mapeada (ej. @ElementCollection o @OneToMany/@ManyToMany)
        // y es LAZY, también necesita inicialización.
        // Si 'attributes' es un Map<String, String> y no es una relación LAZY, no necesita esto.
        // Hibernate.initialize(product.getAttributes()); // Descomentar si attributes es una colección LAZY

        log.debug("Producto ID: {} encontrado y colecciones inicializadas para vista de detalles.", productId);
        return product;
    }
    // --- FIN MÉTODO NECESARIO ---
}