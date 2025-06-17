// En: D:/ProyectosDual/ProductsApp/src/main/java/ar/com/dual/ProductsApp/Services/ProductViewService.java
package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.PriceCoefficients;
import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Model.ProductImage;
import ar.com.dual.ProductsApp.Repository.CategoryRepository;
import ar.com.dual.ProductsApp.Repository.PriceCoefficientsRepository;
import ar.com.dual.ProductsApp.Repository.ProductRepository;
import ar.com.dual.ProductsApp.View.DTO.CategoryFilterDTO;
import ar.com.dual.ProductsApp.View.DTO.ProductCardItemDTO; // Asegúrate de tener este import
import ar.com.dual.ProductsApp.View.DTO.ProductGridItemDTO;
import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProductViewService {

    private static final Logger log = LoggerFactory.getLogger(ProductViewService.class);
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final PriceCoefficientsRepository priceCoefficientsRepository;
    private final PricingService pricingService;

    public ProductViewService(ProductRepository productRepository,
                              CategoryRepository categoryRepository,
                              PriceCoefficientsRepository priceCoefficientsRepository,
                              PricingService pricingService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.priceCoefficientsRepository = priceCoefficientsRepository;
        this.pricingService = pricingService;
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

    // --- MÉTODO NUEVO ---
    @Transactional(readOnly = true)
    public List<ProductCardItemDTO> findAllForCardView(Specification<Product> spec) {
        List<Product> products = productRepository.findAll(spec);
        // Es importante inicializar las imágenes aquí si se van a usar en convertToProductCardItemDTO
        // y la transacción podría cerrarse antes de acceder a ellas.
        for (Product product : products) {
            Hibernate.initialize(product.getImages());
        }
        return products.stream()
                .map(this::convertToProductCardItemDTO)
                .collect(Collectors.toList());
    }
    // --- FIN MÉTODO NUEVO ---

    // En: D:/ProyectosDual/ProductsApp/src/main/java/ar/com/dual/ProductsApp/Services/ProductViewService.java
    // ... (otros imports y código)

    private ProductGridItemDTO convertToProductGridItemDTO(Product product) {
        // ... (código existente para formattedPvpForGrid y mainImageSrc) ...
        String formattedPvpForGrid; // Precio de venta al público para la grilla
        Optional<PriceCoefficients> coefficientsOpt = priceCoefficientsRepository.findTopByOrderByLastUpdatedDesc();
        boolean showDecimalsForPvp = true;

        if (coefficientsOpt.isPresent() && coefficientsOpt.get().getShowDecimals() != null) {
            showDecimalsForPvp = coefficientsOpt.get().getShowDecimals();
        }

        if (product.getPrice() != null) {
            NumberFormat pvpFormatter = NumberFormat.getCurrencyInstance(new Locale("es", "AR"));
            if (showDecimalsForPvp) {
                pvpFormatter.setMinimumFractionDigits(2);
                pvpFormatter.setMaximumFractionDigits(2);
            } else {
                pvpFormatter.setMinimumFractionDigits(0);
                pvpFormatter.setMaximumFractionDigits(0);
            }
            formattedPvpForGrid = pvpFormatter.format(product.getPrice());
        } else {
            formattedPvpForGrid = ""; // Vacío si no hay precio
        }

        String mainImageSrc = getMainImageSrcFromProduct(product); // Asumiendo que tienes este método auxiliar

        Map<String, String> dailyPlanPrices = Collections.emptyMap();
        if (product.getPrice() != null && product.getPrice().compareTo(BigDecimal.ZERO) > 0) {
            try {
                Map<String, String> allCalculatedPrices = pricingService.calculateAllPrices(product);
                dailyPlanPrices = allCalculatedPrices.entrySet().stream()
                        .filter(entry -> entry.getKey().toLowerCase().contains("diaria"))
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            } catch (IllegalStateException e) {
                log.warn("No se pudieron calcular los precios para el producto ID {}: {}", product.getId(), e.getMessage());
            } catch (Exception e) {
                log.error("Error inesperado al calcular precios para producto ID {}: {}", product.getId(), e.getMessage(), e);
            }
        }


        String plan30 = dailyPlanPrices.getOrDefault("30 cuotas diarias de", "");
        String plan52 = dailyPlanPrices.getOrDefault("52 cuotas diarias de", "");
        String plan78 = dailyPlanPrices.getOrDefault("78 cuotas diarias de", "");
        String plan104 = dailyPlanPrices.getOrDefault("104 cuotas diarias de", "");
        String plan156 = dailyPlanPrices.getOrDefault("156 cuotas diarias de", "");
        String plan208 = dailyPlanPrices.getOrDefault("208 cuotas diarias de", "");

        return new ProductGridItemDTO(
                product.getId(),
                product.getName(),
                product.getSku(),
                formattedPvpForGrid,
                product.getStockQuantity(),
                product.getStockStatus(),
                mainImageSrc,
                product.getProductLink(), // Añadir el enlace del producto
                plan30,
                plan52,
                plan78,
                plan104,
                plan156,
                plan208
        );
    }



    // --- MÉTODO DE CONVERSIÓN NUEVO ---
    // En: D:/ProyectosDual/ProductsApp/src/main/java/ar/com/dual/ProductsApp/Services/ProductViewService.java
// ... (otros imports y código) ...

    // --- MÉTODO DE CONVERSIÓN NUEVO ---
    private ProductCardItemDTO convertToProductCardItemDTO(Product product) {
        NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(new Locale("es", "AR"));
        Optional<PriceCoefficients> coefficientsOpt = priceCoefficientsRepository.findTopByOrderByLastUpdatedDesc();
        boolean showDecimals = true; // Por defecto mostrar decimales

        if (coefficientsOpt.isPresent() && coefficientsOpt.get().getShowDecimals() != null) {
            showDecimals = coefficientsOpt.get().getShowDecimals();
        }

        if (showDecimals) {
            currencyFormatter.setMinimumFractionDigits(2);
            currencyFormatter.setMaximumFractionDigits(2);
        } else {
            currencyFormatter.setMinimumFractionDigits(0);
            currencyFormatter.setMaximumFractionDigits(0);
        }

        String formattedPrice = "N/D";
        if (product.getPrice() != null) {
            formattedPrice = currencyFormatter.format(product.getPrice());
        }

        String formattedSalePrice = null;
        boolean isOnSale = false;
        if (product.getSalePrice() != null && product.getSalePrice().compareTo(BigDecimal.ZERO) > 0) {
            if (product.getPrice() != null && product.getSalePrice().compareTo(product.getPrice()) < 0) {
                formattedSalePrice = formattedPrice; // El precio original se convierte en el "precio de oferta tachado"
                formattedPrice = currencyFormatter.format(product.getSalePrice()); // El precio de oferta es el nuevo precio principal
                isOnSale = true;
            } else if (product.getPrice() == null) { // Si no hay precio regular pero sí de oferta
                formattedPrice = currencyFormatter.format(product.getSalePrice());
                // isOnSale podría ser true aquí también, dependiendo de la lógica de negocio
            }
        }


        String mainImageSrc = getMainImageSrcFromProduct(product);
        List<String> allImageSrcs = getAllImageSrcsFromProduct(product);

        String sku = product.getSku();
        Integer stockQuantity = product.getStockQuantity();
        String productLink = product.getProductLink(); // Asumiendo que la entidad Product tiene este campo

        return new ProductCardItemDTO(
                product.getId(),
                product.getName(),
                product.getShortDescription(),
                formattedPrice,
                formattedSalePrice,
                isOnSale,
                mainImageSrc,
                allImageSrcs,
                // --- PASAR LOS NUEVOS VALORES AL CONSTRUCTOR ---
                sku,
                stockQuantity,
                productLink
                // ---------------------------------------------
        );
    }

    // Método auxiliar para obtener la imagen principal (reutilizable)
    private String getMainImageSrcFromProduct(Product product) {
        if (product.getImages() != null && !product.getImages().isEmpty()) {
            return product.getImages().stream()
                    .filter(img -> img.getSrc() != null && !img.getSrc().isEmpty())
                    .sorted(Comparator.comparing(ProductImage::getIsPrimary, Comparator.nullsLast(Comparator.reverseOrder()))
                            .thenComparing(ProductImage::getPosition, Comparator.nullsLast(Comparator.naturalOrder())))
                    .map(ProductImage::getSrc)
                    .findFirst()
                    .orElse("images/placeholder.png");
        }
        return "images/placeholder.png";
    }

    // ... (resto de ProductViewService.java)

    // Método auxiliar para obtener todas las URLs de imágenes (reutilizable)
    private List<String> getAllImageSrcsFromProduct(Product product) {
        if (product.getImages() != null && !product.getImages().isEmpty()) {
            return product.getImages().stream()
                    .filter(img -> img.getSrc() != null && !img.getSrc().isEmpty())
                    .sorted(Comparator.comparing(ProductImage::getPosition, Comparator.nullsLast(Comparator.naturalOrder())))
                    .map(ProductImage::getSrc)
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
    // --- FIN MÉTODO DE CONVERSIÓN NUEVO ---


    @Transactional(readOnly = true)
    public List<CategoryFilterDTO> getAvailableCategoriesForFilter() {
        return categoryRepository.findAllOrderByName().stream()
                .map(category -> new CategoryFilterDTO(category.getId(), category.getName()))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Product findProductByIdForDetailView(Long productId) {
        log.debug("Buscando producto con ID: {} para vista de detalles.", productId);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> {
                    log.warn("Producto no encontrado con ID: {}", productId);
                    return new NoSuchElementException("Producto no encontrado con ID: " + productId);
                });

        log.trace("Inicializando colecciones para producto ID: {}", productId);
        Hibernate.initialize(product.getImages());
        Hibernate.initialize(product.getCategories());
        if (product.getAttributes() != null) {
            Hibernate.initialize(product.getAttributes());
        }
        log.debug("Producto ID: {} encontrado y colecciones inicializadas para vista de detalles.", productId);
        return product;
    }
}