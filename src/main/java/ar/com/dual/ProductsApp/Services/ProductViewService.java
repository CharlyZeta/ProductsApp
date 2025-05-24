package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.PriceCoefficients; // <-- AÑADIR IMPORT
import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Model.ProductImage;
import ar.com.dual.ProductsApp.Repository.CategoryRepository;
import ar.com.dual.ProductsApp.Repository.PriceCoefficientsRepository; // <-- AÑADIR IMPORT
import ar.com.dual.ProductsApp.Repository.ProductRepository;
import ar.com.dual.ProductsApp.View.DTO.CategoryFilterDTO;
import ar.com.dual.ProductsApp.View.DTO.ProductCardItemDTO;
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
    private final PriceCoefficientsRepository priceCoefficientsRepository; // <-- INYECTAR REPOSITORIO

    // Este formateador se puede mantener para otros usos o eliminar si todos los precios
    // se formatean dinámicamente. Por ahora, lo dejamos pero no lo usaremos para el PVP en la grilla.
    // private final NumberFormat currencyFormatter;

    public ProductViewService(ProductRepository productRepository,
                              CategoryRepository categoryRepository,
                              PriceCoefficientsRepository priceCoefficientsRepository) { // <-- AÑADIR AL CONSTRUCTOR
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.priceCoefficientsRepository = priceCoefficientsRepository; // <-- ASIGNAR

        // Locale argentinaLocale = new Locale("es", "AR");
        // this.currencyFormatter = NumberFormat.getCurrencyInstance(argentinaLocale);
        // this.currencyFormatter.setMaximumFractionDigits(0); // Ya no fijamos esto aquí para el PVP
        // this.currencyFormatter.setMinimumFractionDigits(0);
    }

    @Transactional(readOnly = true)
    public List<ProductGridItemDTO> findAllForGrid(Specification<Product> spec) {
        List<Product> products = productRepository.findAll(spec);
        for (Product product : products) {
            Hibernate.initialize(product.getImages());
        }
        // Obtener la configuración de coeficientes una vez si se va a pasar a convertToProductGridItemDTO
        // o si se va a usar para configurar un formateador común.
        // Por ahora, convertToProductGridItemDTO la obtendrá directamente.
        return products.stream()
                .map(this::convertToProductGridItemDTO)
                .collect(Collectors.toList());
    }

    private ProductGridItemDTO convertToProductGridItemDTO(Product product) {
        String formattedPrice = "N/D";

        // Obtener la configuración de coeficientes para determinar cómo formatear el PVP
        Optional<PriceCoefficients> coefficientsOpt = priceCoefficientsRepository.findTopByOrderByLastUpdatedDesc();
        boolean showDecimalsForPvp = true; // Valor por defecto si no hay coeficientes o el campo es null

        if (coefficientsOpt.isPresent()) {
            PriceCoefficients coeffs = coefficientsOpt.get();
            if (coeffs.getShowDecimals() != null) {
                showDecimalsForPvp = coeffs.getShowDecimals();
            }
        } else {
            log.warn("No se encontraron PriceCoefficients, el PVP se mostrará con decimales por defecto.");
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
            formattedPrice = pvpFormatter.format(product.getPrice());
        }

        String mainImageSrc = null;
        if (product.getImages() != null && !product.getImages().isEmpty()) {
            Optional<ProductImage> primaryImageOpt = product.getImages().stream()
                    .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()) && img.getSrc() != null && !img.getSrc().isEmpty())
                    .findFirst();

            if (primaryImageOpt.isPresent()) {
                mainImageSrc = primaryImageOpt.get().getSrc();
            } else {
                mainImageSrc = product.getImages().stream()
                        .filter(img -> img.getPosition() != null && img.getSrc() != null && !img.getSrc().isEmpty())
                        .min(Comparator.comparing(ProductImage::getPosition))
                        .map(ProductImage::getSrc)
                        .orElseGet(() ->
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
                product.getId(),
                product.getName(),
                product.getSku(),
                formattedPrice, // <-- PVP formateado dinámicamente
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
        // Hibernate.initialize(product.getAttributes()); // Si es una colección LAZY

        log.debug("Producto ID: {} encontrado y colecciones inicializadas para vista de detalles.", productId);
        return product;
    }


    // Método para obtener DTOs para la vista de tarjetas
    @Transactional(readOnly = true)
    public List<ProductCardItemDTO> findAllForCardView(Specification<Product> spec) {
        List<Product> products = productRepository.findAll(spec);
        // Asegurar que las colecciones necesarias estén inicializadas
        for (Product product : products) {
            Hibernate.initialize(product.getImages());
        }
        return products.stream()
                .map(this::convertToProductCardItemDTO)
                .collect(Collectors.toList());
    }

    private ProductCardItemDTO convertToProductCardItemDTO(Product product) {
        // Obtener configuración de decimales
        Optional<PriceCoefficients> coefficientsOpt = priceCoefficientsRepository.findTopByOrderByLastUpdatedDesc();
        boolean showDecimals = true; // Default
        if (coefficientsOpt.isPresent() && coefficientsOpt.get().getShowDecimals() != null) {
            showDecimals = coefficientsOpt.get().getShowDecimals();
        }

        NumberFormat priceFormatter = NumberFormat.getCurrencyInstance(new Locale("es", "AR"));
        if (showDecimals) {
            priceFormatter.setMinimumFractionDigits(2);
            priceFormatter.setMaximumFractionDigits(2);
        } else {
            priceFormatter.setMinimumFractionDigits(0);
            priceFormatter.setMaximumFractionDigits(0);
        }

        String formattedPrice = "N/D";
        String formattedSalePrice = null;
        boolean onSale = false;

        if (product.getPrice() != null) {
            formattedPrice = priceFormatter.format(product.getPrice());
            if (product.getSalePrice() != null && product.getSalePrice().compareTo(BigDecimal.ZERO) > 0 && product.getSalePrice().compareTo(product.getPrice()) < 0) {
                formattedSalePrice = priceFormatter.format(product.getSalePrice());
                // El precio principal ahora será el de oferta, y el original se tacha
                formattedPrice = formattedSalePrice; // El precio visible principal es el de oferta
                // Podrías querer guardar el precio regular formateado para tacharlo
                // String formattedRegularPriceForStrikeThrough = priceFormatter.format(product.getPrice());
                onSale = true;
            }
        }


        List<String> allImageSrcs = new ArrayList<>();
        String mainImageSrc = "images/placeholder.png"; // Placeholder por defecto

        if (product.getImages() != null && !product.getImages().isEmpty()) {
            // Ordenar imágenes por posición, luego por isPrimary (si la posición es la misma o nula)
            List<ProductImage> sortedImages = product.getImages().stream()
                    .filter(img -> img.getSrc() != null && !img.getSrc().isEmpty())
                    .sorted(Comparator.comparing(ProductImage::getPosition, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(ProductImage::getIsPrimary, Comparator.nullsLast(Comparator.reverseOrder()))) // true (primaria) primero
                    .toList();

            if (!sortedImages.isEmpty()) {
                mainImageSrc = sortedImages.get(0).getSrc(); // La primera de la lista ordenada es la principal
                allImageSrcs = sortedImages.stream().map(ProductImage::getSrc).collect(Collectors.toList());
            }
        }
        if (allImageSrcs.isEmpty() && !mainImageSrc.equals("images/placeholder.png")) {
            allImageSrcs.add(mainImageSrc); // Asegurar que la imagen principal esté en la lista si es la única
        }


        return new ProductCardItemDTO(
                product.getId(),
                product.getName(),
                product.getShortDescription(),
                formattedPrice,
                onSale ? priceFormatter.format(product.getPrice()) : null, // Precio regular para tachar si está en oferta
                onSale,
                mainImageSrc,
                allImageSrcs,
                product.getPrice() // Precio original para cálculos de PricingService
        );
    }
}