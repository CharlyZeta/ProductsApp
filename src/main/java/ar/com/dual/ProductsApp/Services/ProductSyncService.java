package ar.com.dual.ProductsApp.Services;


import ar.com.dual.ProductsApp.Exceptions.SyncFailedException;
import ar.com.dual.ProductsApp.Model.Category;
import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Model.ProductDTO;
import ar.com.dual.ProductsApp.Model.ProductImage;
import ar.com.dual.ProductsApp.Repository.CategoryRepository;
import ar.com.dual.ProductsApp.Repository.ProductImageRepository;
import ar.com.dual.ProductsApp.Repository.ProductRepository;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductSyncService {

    private final WooCommerceService wooCommerceService;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductImageRepository productImageRepository;

    @Async
    @Transactional
    public CompletableFuture<SyncResult> fullSynchronization() {
        log.info("Iniciando sincronización completa de productos...");
        SyncResult result = new SyncResult();
        long startTime = System.currentTimeMillis();

        try {
            // 1. Obtener productos de WooCommerce
            List<ProductDTO> productDTOs = wooCommerceService.getAllProducts()
                    .collectList()
                    .blockOptional()
                    .orElseThrow(() -> new SyncFailedException("No se pudieron obtener productos de WooCommerce"));
            result.setTotalProducts(productDTOs.size());

            // 2. Procesar y convertir productos
            List<Product> productsToSave = new ArrayList<>();
            for (ProductDTO dto : productDTOs) {
                try {
                    Product product = convertProductDTOToEntity(dto);
                    productsToSave.add(product);
                    result.incrementProcessed();
                } catch (Exception e) {
                    log.error("Error procesando producto {}: {}", dto.getId(), e.getMessage());
                }
            }

            // 3. Guardar en base de datos
            saveProductsAndRelations(productsToSave, result);

            // 4. Resultado exitoso
            return prepareSuccessfulResult(result, startTime);
        } catch (Exception e) {
            return handleSyncError(result, e);
        }
    }

    private Product convertProductDTOToEntity(ProductDTO dto) {
        Product product = new Product();

        // Información básica
        product.setId(dto.getId());
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setShortDescription(dto.getShort_description());
        product.setSku(dto.getSku());

        // Precios
        product.setPrice(parseSafeBigDecimal(dto.getPrice()));
        product.setRegularPrice(parseSafeBigDecimal(dto.getRegular_price()));
        product.setSalePrice(parseSafeBigDecimal(dto.getSale_price()));

        // Inventario
        product.setStockStatus(dto.getStock_status());
        product.setWeight(parseSafeDouble(dto.getWeight()));

        // Dimensiones
        if (dto.getDimensions() != null) {
            product.setDimensions(dto.getDimensions().getFormattedDimensions());
        }

        // Procesar imágenes
        processProductImages(dto, product);

        // Procesar categorías
        processProductCategories(dto, product);

        return product;
    }

    private void processProductImages(ProductDTO dto, Product product) {
        if (dto.getImages() == null || dto.getImages().isEmpty()) {
            return;
        }

        List<ProductImage> images = new ArrayList<>();
        for (Object imgObj : dto.getImages()) {
            try {
                ProductImage image = convertToProductImage(imgObj);
                if (image != null && !images.contains(image)) {
                    images.add(image);
                }
            } catch (Exception e) {
                log.error("Error procesando imagen para producto {}: {}", dto.getId(), e.getMessage());
            }
        }
        product.setImages(images);
    }

    private ProductImage convertToProductImage(Object imageObj) {
        if (imageObj instanceof ProductImage) {
            return (ProductImage) imageObj;
        }

        if (imageObj instanceof Map) {
            Map<?, ?> imageMap = (Map<?, ?>) imageObj;
            Long id = parseSafeLong(imageMap.get("id"));
            if (id == null) return null;

            return productImageRepository.findById(id)
                    .orElseGet(() -> {
                        ProductImage newImage = new ProductImage();
                        newImage.setId(id);
                        newImage.setSrc(getSafeString(imageMap, "src"));
                        newImage.setName(getSafeString(imageMap, "name"));
                        newImage.setAlt(getSafeString(imageMap, "alt"));
                        // NO GUARDAR AQUÍ: return productImageRepository.save(newImage);
                        return newImage; // Devolver la instancia sin guardar
                    });
        }

        log.warn("Tipo de imagen no soportado: {}", imageObj.getClass());
        return null;
    }

    private void processProductCategories(ProductDTO dto, Product product) {
        if (dto.getCategories() == null || dto.getCategories().isEmpty()) {
            return;
        }

        Set<Category> categories = new HashSet<>();
        for (Object catObj : dto.getCategories()) {
            try {
                Category category = convertToCategory(catObj);
                if (category != null) {
                    categories.add(category);
                }
            } catch (Exception e) {
                log.error("Error procesando categoría para producto {}: {}", dto.getId(), e.getMessage());
            }
        }
        product.setCategories(new ArrayList<>(categories));
    }

    private Category convertToCategory(Object categoryObj) {
        if (categoryObj instanceof Category) {
            return (Category) categoryObj;
        }

        if (categoryObj instanceof Map) {
            Map<?, ?> categoryMap = (Map<?, ?>) categoryObj;
            Long id = parseSafeLong(categoryMap.get("id"));
            if (id == null) return null;

            String name = getSafeString(categoryMap, "name");
            String slug = getSafeString(categoryMap, "slug");
            if (name == null || slug == null) return null;

            return categoryRepository.findById(id)
                    .map(existing -> {
                        if (!existing.getName().equals(name) || !existing.getSlug().equals(slug)) {
                            existing.setName(name);
                            existing.setSlug(slug);
                            return categoryRepository.save(existing);
                        }
                        return existing;
                    })
                    .orElseGet(() -> {
                        Category newCategory = new Category();
                        newCategory.setId(id);
                        newCategory.setName(name);
                        newCategory.setSlug(slug);
                        return categoryRepository.save(newCategory);
                    });
        }

        log.warn("Tipo de categoría no soportado: {}", categoryObj.getClass());
        return null;
    }

    private void saveProductsAndRelations(List<Product> products, SyncResult result) {
        try {
            // Primero guardar categorías
            Set<Category> allCategories = products.stream()
                    .filter(p -> p.getCategories() != null)
                    .flatMap(p -> p.getCategories().stream())
                    .collect(Collectors.toSet());
            categoryRepository.saveAll(allCategories);

            // Luego guardar imágenes
            Set<ProductImage> allImages = products.stream()
                    .filter(p -> p.getImages() != null)
                    .flatMap(p -> p.getImages().stream())
                    .collect(Collectors.toSet());
            productImageRepository.saveAll(allImages);

            // Finalmente guardar productos
            productRepository.deleteAllInBatch();
            List<Product> savedProducts = productRepository.saveAll(products);
            result.setSavedProducts(savedProducts.size());

        } catch (Exception e) {
            log.error("Error al guardar productos: {}", e.getMessage());
            throw new SyncFailedException("Error al guardar productos", e);
        }
    }

    // Métodos auxiliares de parseo seguro
    private String getSafeString(Map<?, ?> map, String key) {
        Object value = map.get(key);
        return value != null ? value.toString() : null;
    }

    private BigDecimal parseSafeBigDecimal(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            log.warn("Valor BigDecimal inválido: '{}'", value);
            return null;
        }
    }

    private Double parseSafeDouble(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            log.warn("Valor Double inválido: '{}'", value);
            return null;
        }
    }

    private Long parseSafeLong(Object value) {
        if (value == null) return null;
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Métodos para manejo de resultados
    private CompletableFuture<SyncResult> prepareSuccessfulResult(SyncResult result, long startTime) {
        long duration = System.currentTimeMillis() - startTime;
        result.setSuccess(true);
        result.setDuration(duration);
        log.info("Sincronización completada en {} ms. Productos: {}", duration, result);
        return CompletableFuture.completedFuture(result);
    }

    private CompletableFuture<SyncResult> handleSyncError(SyncResult result, Exception e) {
        log.error("Error en sincronización completa", e);
        result.setSuccess(false);
        result.setErrorMessage(e.getMessage());
        return CompletableFuture.failedFuture(e);
    }

    // Clases internas
    @Getter
    public static class SyncResult {
        private boolean success;
        private String errorMessage;
        private int totalProducts;
        private int processed;
        private int savedProducts;
        private long duration;

        public void incrementProcessed() { this.processed++; }
        public void setSuccess(boolean success) { this.success = success; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
        public void setTotalProducts(int totalProducts) { this.totalProducts = totalProducts; }
        public void setSavedProducts(int savedProducts) { this.savedProducts = savedProducts; }
        public void setDuration(long duration) { this.duration = duration; }

        @Override
        public String toString() {
            return String.format(
                    "SyncResult{total=%d, processed=%d, saved=%d, success=%s, duration=%dms}",
                    totalProducts, processed, savedProducts, success, duration);
        }
    }

    public static class SyncFailedException extends RuntimeException {
        public SyncFailedException(String message) { super(message); }
        public SyncFailedException(String message, Throwable cause) { super(message, cause); }
    }
}