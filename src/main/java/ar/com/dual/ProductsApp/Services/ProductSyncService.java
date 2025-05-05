package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.*;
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
                    //log.info("Procesando producto con ID: {}", dto.getId());
                    //log.info("Categorías del producto {}: {}", dto.getId(), dto.getCategories());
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
        product.setStatus(dto.getStatus());
        product.setGlobal_unique_id(dto.getGlobal_unique_id());
        log.info("Gtin-DTO: " + product.getGlobal_unique_id());

        //  CORRECCIÓN DEFINITIVA PARA PERMALINK
        product.setProductLink(dto.getPermalink());

        // Procesar atributos
        if (dto.getAttributes() != null) {
            Map<String, String> productAttributesMap = new HashMap<>();
            for (WooCommerceAttributeDTO attributeDTO : dto.getAttributes()) {
                productAttributesMap.put(attributeDTO.getName(), String.join(", ", attributeDTO.getOptions()));
            }
            product.setAttributes(productAttributesMap);
        }

        log.info("Mapeando globalUniqueId: {}", dto.getGlobal_unique_id());
        //log.info("Mapeando productLink: {}", dto.getPermalink());
        log.info("Mapeando atributos: {}", dto.getAttributes());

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

        //log.info("Producto ID {}: {} imágenes encontradas en DTO", dto.getId(), dto.getImages().size());
        for (Object imgObj : dto.getImages()) {
            try {
                //log.info("Producto ID {}: Procesando imagen: {}", dto.getId(), imgObj);
                ProductImage image = convertToProductImage(imgObj);
                if (image != null && !product.getImages().contains(image)) {
                    //log.info("Producto ID {}: Imagen convertida: {}", dto.getId(), image);
                    product.getImages().add(image);
                } else {
                    //log.warn("Producto ID {}: No se pudo convertir la imagen o ya existe", dto.getId(), imgObj);
                }
            } catch (Exception e) {
                //log.error("Error procesando imagen para producto {}: {}", dto.getId(), e.getMessage());
            }
        }
        //log.info("Producto ID {}: Lista de imágenes asociadas: {}", dto.getId(), product.getImages());
    }

    private ProductImage convertToProductImage(Object imageObj) {
        if (imageObj instanceof ProductImage existingImage) {
            //log.info("Imagen ya es instancia de ProductImage: {}", existingImage);
            // Buscar si ya existe en la base por su src
            return productImageRepository.findBySrc(existingImage.getSrc())
                    .orElseGet(() -> {
                        // Si no existe, guardar la instancia recibida
                        //log.info("Guardando nueva imagen desde instancia recibida: {}", existingImage);
                        return productImageRepository.save(existingImage);
                    });
        }

        if (imageObj instanceof Map<?, ?> imageMap) {
            Long id = parseSafeLong(imageMap.get("id"));
            String src = getSafeString(imageMap, "src");
            String alt = getSafeString(imageMap, "alt");
            if (src == null) return null;

            //log.info("Buscando imagen por src desde Map: {}", src);
            return productImageRepository.findBySrc(src)
                    .orElseGet(() -> {
                        ProductImage newImage = new ProductImage();
                        newImage.setId(id); // Keep the id from WooCommerce
                        newImage.setSrc(src);
                        newImage.setName(getSafeString(imageMap, "name"));
                        newImage.setAlt(alt);
                        //log.info("Guardando nueva imagen desde Map: {}", newImage);
                        return productImageRepository.save(newImage);
                    });
        }

        log.warn("Tipo de imagen no soportado: {}", imageObj.getClass());
        return null;
    }

    private void processProductCategories(ProductDTO dto, Product product) {
        if (dto.getCategories() == null || dto.getCategories().isEmpty()) {
            return;
        }

        List<Category> categories = new ArrayList<>();
        for (Object catObj : dto.getCategories()) {
            try {
                //log.info("Procesando categoría: {}", catObj);
                Category category = convertToCategory(catObj);
                if (category != null && !categories.contains(category)) {
                    categories.add(category);
                }
            } catch (Exception e) {
                log.error("Error procesando categoría para producto {}: {}", dto.getId(), e.getMessage());
            }
        }
        product.setCategories(categories);
    }

    private Category convertToCategory(Object categoryObj) {
        if (categoryObj instanceof Category) {
            return (Category) categoryObj;
        }

        if (categoryObj instanceof CategoryDTO dto) {
            Long id = dto.getId();
            if (id == null) return null;

            String name = dto.getName();
            String slug = dto.getSlug();
            if (name == null || slug == null) return null;

            Category existingCategory = categoryRepository.findById(id).orElse(null);
            if (existingCategory != null) {
                if (!existingCategory.getName().equals(name) || !existingCategory.getSlug().equals(slug)) {
                    existingCategory.setName(name);
                    existingCategory.setSlug(slug);
                    return categoryRepository.save(existingCategory);
                }
                return existingCategory;
            } else {
                Category newCategory = new Category();
                newCategory.setId(id);
                newCategory.setName(name);
                newCategory.setSlug(slug);
                return newCategory; // No guardar aquí, se guarda en batch después
            }
        }

        if (categoryObj instanceof Map<?, ?> categoryMap) {
            Long id = parseSafeLong(categoryMap.get("id"));
            if (id == null) return null;

            String name = getSafeString(categoryMap, "name");
            String slug = getSafeString(categoryMap, "slug");
            if (name == null || slug == null) return null;

            Category existingCategory = categoryRepository.findById(id).orElse(null);
            if (existingCategory != null) {
                if (!existingCategory.getName().equals(name) || !existingCategory.getSlug().equals(slug)) {
                    existingCategory.setName(name);
                    existingCategory.setSlug(slug);
                    return categoryRepository.save(existingCategory);
                }
                return existingCategory;
            } else {
                Category newCategory = new Category();
                newCategory.setId(id);
                newCategory.setName(name);
                newCategory.setSlug(slug);
                return newCategory; // No guardar aquí, se guarda en batch después
            }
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
            //log.info("Número de categorías a guardar: {}", allCategories.size());
            categoryRepository.saveAll(allCategories);

            // Guardar o actualizar imágenes
            Set<ProductImage> allImages = products.stream()
                    .filter(p -> p.getImages() != null)
                    .flatMap(p -> p.getImages().stream())
                    .collect(Collectors.toSet());
            //log.info("Número de imágenes a guardar/actualizar: {}", allImages.size());
            productImageRepository.saveAll(allImages);

            // Guardar productos (JPA will handle the ManyToMany relationships)
            productRepository.deleteAllInBatch();
            for (Product product : products) {
                log.info("Verificando antes de guardar - Producto ID: {}, Global Unique ID: {}", product.getId(), product.getGlobal_unique_id());
                // Esto dentro del bucle donde preparas cada 'product' antes de añadirlo a la lista 'products'
            }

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

    // Métodos para manejo de resultados (sin cambios)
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

    // Clases internas (sin cambios)
    @Getter
    public static class SyncResult {
        @Setter
        private boolean success;
        @Setter
        private String errorMessage;
        @Setter
        private int totalProducts;
        private int processed;
        @Setter
        private int savedProducts;
        @Setter
        private long duration;

        public void incrementProcessed() { this.processed++; }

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