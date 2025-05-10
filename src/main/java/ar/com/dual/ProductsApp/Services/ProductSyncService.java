package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.*;
import ar.com.dual.ProductsApp.Repository.*;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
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
    private final SyncLogRecordRepository syncLogRecordRepository;

    @Scheduled(
            fixedRateString = "${app.sync.full.scheduled.fixed-rate:86400000}", // 24 horas por defecto
            initialDelayString = "${app.sync.full.scheduled.initial-delay:300000}" // 5 minutos por defecto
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
                    return null; // Necesario para el exceptionally
                });
    }

    @Async
    public CompletableFuture<SyncResult> fullSynchronization() {
        log.info("Iniciando sincronización completa de productos...");
        SyncResult result = new SyncResult();
        long startTimeMillis = System.currentTimeMillis();

        Map<Long, ProductImage> imageCache = new HashMap<>();
        Map<Long, Category> categoryCache = new HashMap<>();

        SyncLogRecord currentSyncRecord = new SyncLogRecord(LocalDateTime.now(), SyncStatus.STARTED);
        try {
            currentSyncRecord = syncLogRecordRepository.save(currentSyncRecord);
            log.info("Registro de sincronización iniciado con ID: {}", currentSyncRecord.getId());
        } catch (Exception logEx) {
            log.error("¡Error CRÍTICO! No se pudo guardar el registro inicial de sincronización.", logEx);
            result.setSuccess(false);
            result.setErrorMessage("Error al iniciar el log de sincronización: " + logEx.getMessage());
            return CompletableFuture.failedFuture(new SyncFailedException("Error al iniciar log", logEx));
        }

        try {
            List<ProductDTO> productDTOs = wooCommerceService.getAllProducts()
                    .collectList()
                    .blockOptional()
                    .orElseThrow(() -> new SyncFailedException("No se pudieron obtener productos de WooCommerce o la lista está vacía"));
            result.setTotalProducts(productDTOs.size());
            currentSyncRecord.setTotalProductsFetched(productDTOs.size());

            List<Product> productsToSave = new ArrayList<>();
            for (ProductDTO dto : productDTOs) {
                try {
                    Product product = convertProductDTOToEntity(dto, imageCache, categoryCache);
                    productsToSave.add(product);
                    result.incrementProcessed();
                } catch (Exception e) {
                    log.error("Error procesando producto DTO ID {}: {}", dto.getId(), e.getMessage(), e);
                }
            }
            currentSyncRecord.setProcessedProducts(result.getProcessed());

            saveProductsAndRelations(productsToSave, result);
            currentSyncRecord.setSavedProducts(result.getSavedProducts());

            return prepareSuccessfulResult(result, currentSyncRecord, startTimeMillis);
        } catch (Exception e) {
            return handleSyncError(result, currentSyncRecord, e);
        }
    }

    private Product convertProductDTOToEntity(ProductDTO dto, Map<Long, ProductImage> imageCache, Map<Long, Category> categoryCache) {
        Product product = new Product();

        product.setId(dto.getId());
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setShortDescription(dto.getShort_description());
        product.setSku(dto.getSku());
        product.setStatus(dto.getStatus());
        product.setGlobal_unique_id(dto.getGlobal_unique_id());
        product.setProductLink(dto.getPermalink());

        if (dto.getAttributes() != null) {
            Map<String, String> productAttributesMap = new HashMap<>();
            for (WooCommerceAttributeDTO attributeDTO : dto.getAttributes()) {
                if (attributeDTO.getName() != null && attributeDTO.getOptions() != null) {
                    productAttributesMap.put(attributeDTO.getName(), String.join(", ", attributeDTO.getOptions()));
                }
            }
            product.setAttributes(productAttributesMap);
        }

        product.setPrice(parseSafeBigDecimal(dto.getPrice()));
        product.setRegularPrice(parseSafeBigDecimal(dto.getRegular_price()));
        product.setSalePrice(parseSafeBigDecimal(dto.getSale_price()));

        product.setStockStatus(dto.getStock_status());
        product.setStockQuantity(dto.getStockQuantity());

        product.setWeight(parseSafeDouble(dto.getWeight()));
        if (dto.getDimensions() != null) {
            product.setDimensions(dto.getDimensions().getFormattedDimensions());
        }

        processProductImages(dto, product, imageCache);
        processProductCategories(dto, product, categoryCache);

        return product;
    }

    private void processProductImages(ProductDTO dto, Product product, Map<Long, ProductImage> imageCache) {
        if (dto.getImages() == null || dto.getImages().isEmpty()) {
            product.setImages(new ArrayList<>());
            return;
        }

        List<ProductImage> processedImages = new ArrayList<>();
        // Iterar usando un índice para saber cuál es la primera imagen del array del DTO
        for (int i = 0; i < dto.getImages().size(); i++) {
            Object imgObj = dto.getImages().get(i);
            try {
                ProductImage imageEntity = convertToProductImage(imgObj, imageCache);
                if (imageEntity != null) {
                    // Establecer isPrimary basado en el índice del array del DTO
                    // La primera imagen (índice 0) es la primaria.
                    imageEntity.setIsPrimary(i == 0);

                    // Asignar el índice del array como 'position' si el campo 'position'
                    // no fue poblado desde el JSON (es decir, si es null).
                    // Si ya tiene un valor (del JSON), lo respetamos.
                    if (imageEntity.getPosition() == null) {
                        imageEntity.setPosition(i);
                    }
                    // Si quisieras que el índice del array SIEMPRE sobreescriba la posición del JSON:
                    // imageEntity.setPosition(i);

                    if (!processedImages.contains(imageEntity)) { // Evitar duplicados en la lista del producto
                        processedImages.add(imageEntity);
                    }
                }
            } catch (Exception e) {
                log.error("Error procesando imagen (índice {}) para producto DTO ID {}: {}", i, dto.getId(), e.getMessage(), e);
            }
        }

        // Opcional: Verificar si alguna imagen quedó como primaria (debería ser la de índice 0 si hay imágenes)
        boolean primaryActuallySet = processedImages.stream().anyMatch(img -> Boolean.TRUE.equals(img.getIsPrimary()));
        if (!processedImages.isEmpty() && !primaryActuallySet) {
            log.warn("Producto ID {}: Después del procesamiento, ninguna imagen fue marcada como primaria. Esto es inesperado si hay imágenes.", product.getId());
            // Como un fallback muy defensivo, podrías marcar la primera de la lista procesada:
            // if (!processedImages.isEmpty()) { processedImages.get(0).setIsPrimary(true); }
        } else if (primaryActuallySet) {
            long primaryCount = processedImages.stream().filter(img -> Boolean.TRUE.equals(img.getIsPrimary())).count();
            if (primaryCount > 1) {
                log.warn("Producto ID {}: Múltiples imágenes ({}) marcadas como primarias. Revisar lógica, solo la de índice 0 debería serlo.", product.getId(), primaryCount);
            } else if (primaryCount == 1) {
                log.trace("Producto ID {}: Una imagen marcada como primaria correctamente.", product.getId());
            }
        }

        // Ordenar las imágenes por el campo 'position' antes de asignarlas al producto
        // Esto es bueno para la consistencia si se accede a la lista de imágenes directamente.
        // Usamos Comparator.nullsLast para manejar el caso (aunque no debería ser null ahora).
        processedImages.sort(Comparator.comparing(ProductImage::getPosition, Comparator.nullsLast(Comparator.naturalOrder())));

        product.setImages(processedImages);
    }

    private ProductImage convertToProductImage(Object imageObj, Map<Long, ProductImage> imageCache) {
        Long imageId = null;
        String src = null;
        String name = null;
        String alt = null;
        Integer position = null; // Se intentará leer del JSON
        Object rawPosition = null; // Para logging

        if (imageObj instanceof ProductImage dtoImage) {
            imageId = dtoImage.getId();
            src = dtoImage.getSrc();
            name = dtoImage.getName();
            alt = dtoImage.getAlt();
            position = dtoImage.getPosition(); // Jackson debería haber poblado esto si ProductImage tiene @JsonProperty("position")
            rawPosition = position;
            log.trace("Image from DTO (ProductImage instance): id={}, src={}, name={}, alt={}, position={}", imageId, src, name, alt, position);
        } else if (imageObj instanceof Map<?, ?> imageMap) {
            imageId = parseSafeLong(imageMap.get("id"));
            src = getSafeString(imageMap, "src");
            name = getSafeString(imageMap, "name");
            alt = getSafeString(imageMap, "alt");
            rawPosition = imageMap.get("position");
            position = parseSafeInteger(rawPosition);
            log.trace("Image from DTO (Map instance): id={}, src={}, name={}, alt={}, rawPositionValue={}, parsedPosition={}", imageId, src, name, alt, rawPosition, position);
        } else {
            log.warn("Tipo de imagen no soportado en DTO: {}. Objeto: {}",
                    (imageObj != null ? imageObj.getClass().getName() : "null"),
                    imageObj);
            return null;
        }

        if (src == null || src.trim().isEmpty()) {
            log.warn("Imagen sin 'src' válida, se omitirá. Objeto original: {}", imageObj);
            return null;
        }

        ProductImage imageEntity;

        if (imageId != null && imageCache.containsKey(imageId)) {
            imageEntity = imageCache.get(imageId);
        } else {
            Optional<ProductImage> foundBySrc = productImageRepository.findBySrc(src);
            if (foundBySrc.isPresent() && foundBySrc.get().getId() != null && imageCache.containsKey(foundBySrc.get().getId())) {
                imageEntity = imageCache.get(foundBySrc.get().getId());
                if (imageId != null && !imageId.equals(imageEntity.getId())) {
                    log.warn("Conflicto de ID para imagen con src {}. ID DTO: {}, ID encontrado por src: {}. Usando entidad con ID: {}",
                            src, imageId, imageEntity.getId(), imageEntity.getId());
                }
            } else if (foundBySrc.isPresent()) {
                imageEntity = foundBySrc.get();
            } else {
                imageEntity = new ProductImage();
            }

            if (imageId != null) {
                imageEntity.setId(imageId);
                if (!imageCache.containsKey(imageId)) {
                    imageCache.put(imageId, imageEntity);
                } else {
                    imageEntity = imageCache.get(imageId);
                }
            } else if (imageEntity.getId() != null && !imageCache.containsKey(imageEntity.getId())) {
                imageCache.put(imageEntity.getId(), imageEntity);
            }
        }

        imageEntity.setSrc(src);
        imageEntity.setName(name);
        imageEntity.setAlt(alt);
        imageEntity.setPosition(position); // Se guarda la posición leída del JSON (puede ser null)
        // processProductImages se encargará de asignarle un valor si es null.
        return imageEntity;
    }

    private void processProductCategories(ProductDTO dto, Product product, Map<Long, Category> categoryCache) {
        if (dto.getCategories() == null || dto.getCategories().isEmpty()) {
            product.setCategories(new ArrayList<>());
            return;
        }

        List<Category> resolvedCategories = new ArrayList<>();
        for (Object catObj : dto.getCategories()) {
            try {
                Category categoryEntity = convertToCategory(catObj, categoryCache);
                if (categoryEntity != null) {
                    if (!resolvedCategories.contains(categoryEntity)) {
                        resolvedCategories.add(categoryEntity);
                    }
                }
            } catch (Exception e) {
                log.error("Error procesando categoría para producto DTO ID {}: {}", dto.getId(), e.getMessage(), e);
            }
        }
        product.setCategories(resolvedCategories);
    }

    private Category convertToCategory(Object categoryObj, Map<Long, Category> categoryCache) {
        Long categoryId;
        String name = null;
        String slug = null;

        if (categoryObj instanceof CategoryDTO categoryDTO) {
            categoryId = categoryDTO.getId();
            name = categoryDTO.getName();
            slug = categoryDTO.getSlug();
        } else if (categoryObj instanceof Map<?, ?> categoryMap) {
            categoryId = parseSafeLong(categoryMap.get("id"));
            name = getSafeString(categoryMap, "name");
            slug = getSafeString(categoryMap, "slug");
        } else if (categoryObj instanceof Category existingEntity) {
            categoryId = existingEntity.getId();
            name = existingEntity.getName();
            slug = existingEntity.getSlug();
        } else {
            categoryId = null; // Asegurar que categoryId sea null si no se puede determinar
            log.warn("Tipo de categoría no soportado en DTO: {}", categoryObj != null ? categoryObj.getClass().getName() : "null");
            return null;
        }

        if (categoryId == null) {
            log.warn("Categoría sin ID, se omitirá. Objeto original: {}", categoryObj);
            return null;
        }

        Category categoryEntity;
        if (categoryCache.containsKey(categoryId)) {
            categoryEntity = categoryCache.get(categoryId);
        } else {
            categoryEntity = categoryRepository.findById(categoryId)
                    .orElseGet(() -> {
                        Category newCat = new Category();
                        newCat.setId(categoryId);
                        return newCat;
                    });
            categoryCache.put(categoryId, categoryEntity);
        }

        if (name != null) {
            categoryEntity.setName(name);
        }
        if (slug != null) {
            categoryEntity.setSlug(slug);
        }
        return categoryEntity;
    }

    @Transactional
    protected void saveProductsAndRelations(List<Product> products, SyncResult result) {
        try {
            Set<Category> allUniqueCategories = products.stream()
                    .filter(p -> p.getCategories() != null)
                    .flatMap(p -> p.getCategories().stream())
                    .collect(Collectors.toSet());

            if (!allUniqueCategories.isEmpty()) {
                categoryRepository.saveAll(allUniqueCategories);
                log.info("Guardadas/Actualizadas {} categorías únicas.", allUniqueCategories.size());
            }

            Set<ProductImage> allUniqueImages = products.stream()
                    .filter(p -> p.getImages() != null)
                    .flatMap(p -> p.getImages().stream())
                    .collect(Collectors.toSet());

            if (!allUniqueImages.isEmpty()) {
                log.debug("Intentando guardar {} imágenes únicas.", allUniqueImages.size());
                for(ProductImage img : allUniqueImages) {
                    // Loguear antes de guardar para ver el estado final de isPrimary y position
                    log.trace("Guardando imagen: ID={}, src={}, isPrimary={}, position={}", img.getId(), img.getSrc(), img.getIsPrimary(), img.getPosition());
                }
                productImageRepository.saveAll(allUniqueImages);
                log.info("Guardadas/Actualizadas {} imágenes únicas.", allUniqueImages.size());
            }

            productRepository.deleteAllInBatch();
            List<Product> savedProducts = productRepository.saveAll(products);
            result.setSavedProducts(savedProducts.size());

        } catch (Exception e) {
            log.error("Error al guardar productos y relaciones: {}", e.getMessage(), e);
            throw new SyncFailedException("Error al guardar productos", e);
        }
    }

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
        if (value instanceof Number num) {
            return num.longValue();
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            log.warn("Valor Long inválido: '{}'", value);
            return null;
        }
    }

    private Integer parseSafeInteger(Object value) {
        if (value == null) return null;
        if (value instanceof Integer intVal) {
            return intVal;
        }
        if (value instanceof Number num) {
            return num.intValue();
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            log.warn("Valor Integer inválido: '{}'", value); // Loguea si el parseo falla
            return null;
        }
    }

    private CompletableFuture<SyncResult> prepareSuccessfulResult(SyncResult result, SyncLogRecord syncRecord, long startTimeMillis) {
        long duration = System.currentTimeMillis() - startTimeMillis;
        result.setSuccess(true);
        result.setDuration(duration);

        syncRecord.setEndTime(LocalDateTime.now());
        syncRecord.setStatus(SyncStatus.COMPLETED);
        try {
            syncLogRecordRepository.save(syncRecord);
            log.info("Registro de sincronización ID {} actualizado a COMPLETED.", syncRecord.getId());
        } catch (Exception logEx) {
            log.error("Error al actualizar el registro de sincronización ID {} a COMPLETED.", syncRecord.getId(), logEx);
        }

        log.info("Sincronización completada en {} ms. Productos: {}", duration, result);
        return CompletableFuture.completedFuture(result);
    }

    private CompletableFuture<SyncResult> handleSyncError(SyncResult result, SyncLogRecord syncRecord, Exception e) {
        log.error("Error en sincronización completa", e);
        result.setSuccess(false);
        result.setErrorMessage(e.getMessage());

        syncRecord.setEndTime(LocalDateTime.now());
        syncRecord.setStatus(SyncStatus.FAILED);
        syncRecord.setErrorMessage(e.getMessage() != null ? e.getMessage().substring(0, Math.min(e.getMessage().length(), 1000)) : "Error desconocido");
        try {
            syncLogRecordRepository.save(syncRecord);
            log.info("Registro de sincronización ID {} actualizado a FAILED.", syncRecord.getId());
        } catch (Exception logEx) {
            log.error("Error al actualizar el registro de sincronización ID {} a FAILED.", syncRecord.getId(), logEx);
        }
        return CompletableFuture.failedFuture(e instanceof SyncFailedException ? e : new SyncFailedException(e.getMessage(), e));
    }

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