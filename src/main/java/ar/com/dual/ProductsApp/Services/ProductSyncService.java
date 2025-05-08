package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.*;
import ar.com.dual.ProductsApp.Repository.*; // Importar el nuevo repositorio
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled; // Importar
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional; // Mantener para saveProductsAndRelations

import java.math.BigDecimal;
import java.time.LocalDateTime; // Usar LocalDateTime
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
    private final SyncLogRecordRepository syncLogRecordRepository; // Inyectar el nuevo repositorio

    /**
     * Ejecuta la sincronización completa de productos de forma programada.
     * El intervalo y el retraso inicial son configurables.
     */
    @Scheduled(
            fixedRateString = "${app.sync.full.scheduled.fixed-rate:86400000}", // 24 horas por defecto (24 * 60 * 60 * 1000)
            initialDelayString = "${app.sync.full.scheduled.initial-delay:300000}" // 5 minutos por defecto después del inicio
    )
    public void scheduledFullSynchronization() {
        log.info("INICIANDO Sincronización COMPLETA PROGRAMADA de productos...");
        fullSynchronization() // Llama a tu método de sincronización completa existente
                .thenAccept(result -> {
                    if (result.isSuccess()) {
                        log.info("✅ Sincronización COMPLETA PROGRAMADA finalizada exitosamente. Resultado: {}", result);
                    } else {
                        log.error("❌ Falló la sincronización COMPLETA PROGRAMADA. Error: {}", result.getErrorMessage());
                    }
                })
                .exceptionally(ex -> {
                    log.error("❌ Excepción no controlada durante la sincronización COMPLETA PROGRAMADA.", ex);
                    // Aquí podrías querer actualizar el SyncLogRecord a FAILED si tienes acceso a él
                    // o si fullSynchronization() ya lo hace en su propio exceptionally.
                    return null; // Necesario para el exceptionally
                });
    }

    @Async
    public CompletableFuture<SyncResult> fullSynchronization() {
        log.info("Iniciando sincronización completa de productos...");
        SyncResult result = new SyncResult(); // Sigue siendo útil para el resultado inmediato
        long startTimeMillis = System.currentTimeMillis();

        // --- Inicio: Crear y guardar registro de log inicial ---
        SyncLogRecord currentSyncRecord = new SyncLogRecord(LocalDateTime.now(), SyncStatus.STARTED);
        try {
            // Guardamos inmediatamente para tener registro del intento
            currentSyncRecord = syncLogRecordRepository.save(currentSyncRecord);
            log.info("Registro de sincronización iniciado con ID: {}", currentSyncRecord.getId());
        } catch (Exception logEx) {
            log.error("¡Error CRÍTICO! No se pudo guardar el registro inicial de sincronización.", logEx);
            // Decidir si continuar o fallar inmediatamente. Fallar es más seguro.
            result.setSuccess(false);
            result.setErrorMessage("Error al iniciar el log de sincronización: " + logEx.getMessage());
            return CompletableFuture.failedFuture(new SyncFailedException("Error al iniciar log", logEx));
        }
        // --- Fin: Crear y guardar registro de log inicial ---

        try {
            // 1. Obtener productos de WooCommerce
            List<ProductDTO> productDTOs = wooCommerceService.getAllProducts()
                    .collectList()
                    .blockOptional()
                    .orElseThrow(() -> new SyncFailedException("No se pudieron obtener productos de WooCommerce"));
            result.setTotalProducts(productDTOs.size());
            currentSyncRecord.setTotalProductsFetched(productDTOs.size()); // Actualizar log record

            // 2. Procesar y convertir productos
            List<Product> productsToSave = new ArrayList<>();
            for (ProductDTO dto : productDTOs) {
                try {
                    Product product = convertProductDTOToEntity(dto);
                    productsToSave.add(product);
                    result.incrementProcessed();
                } catch (Exception e) {
                    log.error("Error procesando producto {}: {}", dto.getId(), e.getMessage());
                    // No incrementar 'processed' si falla la conversión
                }
            }
            currentSyncRecord.setProcessedProducts(result.getProcessed()); // Actualizar log record

            // 3. Guardar en base de datos (este método sigue siendo transaccional)
            saveProductsAndRelations(productsToSave, result);
            currentSyncRecord.setSavedProducts(result.getSavedProducts()); // Actualizar log record

            // 4. Resultado exitoso
            return prepareSuccessfulResult(result, currentSyncRecord, startTimeMillis); // Pasar el log record
        } catch (Exception e) {
            // Pasar el log record para actualizarlo con el error
            return handleSyncError(result, currentSyncRecord, e);
        }
    }

    // --- Métodos convertProductDTOToEntity, processProductImages, etc. (SIN CAMBIOS) ---
    // ... (tu código existente para estos métodos) ...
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
        //log.info("Gtin-DTO: " + product.getGlobal_unique_id());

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

        //log.info("Mapeando globalUniqueId: {}", dto.getGlobal_unique_id());
        //log.info("Mapeando productLink: {}", dto.getPermalink());
        //log.info("Mapeando atributos: {}", dto.getAttributes());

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
    // --- Fin Métodos sin cambios ---

    @Transactional // Mantenemos la transacción para el guardado en bloque
    protected void saveProductsAndRelations(List<Product> products, SyncResult result) {
        try {
            // Guardar categorías e imágenes primero (sin cambios)
            Set<Category> allCategories = products.stream()
                    .filter(p -> p.getCategories() != null)
                    .flatMap(p -> p.getCategories().stream())
                    .collect(Collectors.toSet());
            categoryRepository.saveAll(allCategories);

            Set<ProductImage> allImages = products.stream()
                    .filter(p -> p.getImages() != null)
                    .flatMap(p -> p.getImages().stream())
                    .collect(Collectors.toSet());
            productImageRepository.saveAll(allImages);

            // Borrar y guardar productos (sin cambios)
            productRepository.deleteAllInBatch();
            List<Product> savedProducts = productRepository.saveAll(products);
            result.setSavedProducts(savedProducts.size()); // Actualizar el resultado temporal

        } catch (Exception e) {
            log.error("Error al guardar productos y relaciones: {}", e.getMessage(), e); // Loguear stack trace
            throw new SyncFailedException("Error al guardar productos", e); // Relanzar para que lo capture el handler principal
        }
    }

    // --- Métodos auxiliares de parseo seguro (SIN CAMBIOS) ---
    // ... (tu código existente para estos métodos) ...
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
    // --- Fin Métodos auxiliares ---

    // --- Métodos para manejo de resultados (MODIFICADOS) ---
    private CompletableFuture<SyncResult> prepareSuccessfulResult(SyncResult result, SyncLogRecord syncRecord, long startTimeMillis) {
        long duration = System.currentTimeMillis() - startTimeMillis;
        result.setSuccess(true);
        result.setDuration(duration);

        // Actualizar el registro de log persistente
        syncRecord.setEndTime(LocalDateTime.now());
        syncRecord.setStatus(SyncStatus.COMPLETED);
        // Los contadores ya se actualizaron antes
        try {
            syncLogRecordRepository.save(syncRecord); // Guardar el estado final
            log.info("Registro de sincronización ID {} actualizado a COMPLETED.", syncRecord.getId());
        } catch (Exception logEx) {
            log.error("Error al actualizar el registro de sincronización ID {} a COMPLETED.", syncRecord.getId(), logEx);
            // La sincronización fue exitosa, pero el log final falló. Loguear pero no fallar el Future.
        }

        log.info("Sincronización completada en {} ms. Productos: {}", duration, result);
        return CompletableFuture.completedFuture(result); // Devolver el resultado temporal
    }

    private CompletableFuture<SyncResult> handleSyncError(SyncResult result, SyncLogRecord syncRecord, Exception e) {
        log.error("Error en sincronización completa", e);
        result.setSuccess(false);
        result.setErrorMessage(e.getMessage());

        // Actualizar el registro de log persistente con el error
        syncRecord.setEndTime(LocalDateTime.now());
        syncRecord.setStatus(SyncStatus.FAILED);
        syncRecord.setErrorMessage(e.getMessage() != null ? e.getMessage().substring(0, Math.min(e.getMessage().length(), 1000)) : "Error desconocido"); // Truncar si es necesario
        // Los contadores se quedan con los valores que tenían antes del error
        try {
            syncLogRecordRepository.save(syncRecord); // Guardar el estado final de error
            log.info("Registro de sincronización ID {} actualizado a FAILED.", syncRecord.getId());
        } catch (Exception logEx) {
            log.error("Error al actualizar el registro de sincronización ID {} a FAILED.", syncRecord.getId(), logEx);
            // Loguear el error del log, pero el Future ya va a fallar por el error original 'e'.
        }

        // Devolver el Future fallido con la excepción original
        return CompletableFuture.failedFuture(e instanceof SyncFailedException ? e : new SyncFailedException(e.getMessage(), e));
    }

    // --- Clases internas (SyncResult, SyncFailedException - SIN CAMBIOS) ---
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
    // --- Fin Clases internas ---
}