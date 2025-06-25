package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.*;
import ar.com.dual.ProductsApp.Repository.*;
import ar.com.dual.common.Services.WooCommerceService;
import ar.com.dual.common.Sync.SyncFailedException;
import ar.com.dual.common.Sync.SyncResult;
import ar.com.dual.common.Sync.SyncStatus;
import lombok.RequiredArgsConstructor;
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
            result.setTotalItems(productDTOs.size());
            currentSyncRecord.setTotalProductsFetched(productDTOs.size());

            List<Product> productsToSave = new ArrayList<>();
            for (ProductDTO dto : productDTOs) {
                try {
                    Product product = convertProductDTOToEntity(dto, imageCache, categoryCache);
                    productsToSave.add(product);
                    result.incrementProcessedItems();
                } catch (Exception e) {
                    log.error("Error procesando producto DTO ID {}: {}", dto.getId(), e.getMessage(), e);
                }
            }
            currentSyncRecord.setProcessedProducts(result.getProcessedItems());

            saveProductsAndRelations(productsToSave, result);
            currentSyncRecord.setSavedProducts(result.getSavedItems());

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

    /**
     * Procesa las imágenes de un producto DTO, las convierte a entidades ProductImage,
     * maneja la unicidad y establece la imagen primaria.
     *
     * @param dto El ProductDTO de WooCommerce.
     * @param product La entidad Product a la que se asignarán las imágenes.
     * @param imageCache Un caché de ProductImage para reutilizar instancias.
     */
    private void processProductImages(ProductDTO dto, Product product, Map<Long, ProductImage> imageCache) {
        if (dto.getImages() == null || dto.getImages().isEmpty()) {
            product.setImages(new ArrayList<>());
            return;
        }

        // Usamos un LinkedHashMap para mantener el orden de inserción
        // y asegurar la unicidad de las imágenes por ID o SRC.
        // La clave será un identificador único para la imagen.
        LinkedHashMap<String, ProductImage> uniqueImages = new LinkedHashMap<>();

        for (int i = 0; i < dto.getImages().size(); i++) {
            Object imgObj = dto.getImages().get(i);
            try {
                ProductImage imageEntity = convertToProductImage(imgObj, imageCache);
                if (imageEntity == null) {
                    continue; // Saltar si la conversión falló
                }

                // Crear una clave única para la imagen (ID si existe, de lo contrario SRC)
                String imageKey;
                if (imageEntity.getId() != null) {
                    imageKey = "id_" + imageEntity.getId();
                } else if (imageEntity.getSrc() != null) {
                    imageKey = "src_" + imageEntity.getSrc();
                } else {
                    log.warn("Imagen sin ID ni SRC válido, se omitirá: {}", imageEntity);
                    continue;
                }

                // Si esta imagen no ha sido procesada y añadida a nuestra lista única
                if (!uniqueImages.containsKey(imageKey)) {
                    // Establecer isPrimary solo en la primera aparición de la imagen
                    imageEntity.setIsPrimary(i == 0);

                    // Asignar la posición si no fue poblada desde el JSON
                    if (imageEntity.getPosition() == null) {
                        imageEntity.setPosition(i);
                    }
                    uniqueImages.put(imageKey, imageEntity);
                } else {
                    // Si la imagen ya está en el mapa, significa que ya procesamos su primera aparición.
                    // No modificamos su estado isPrimary ni la añadimos de nuevo.
                    // La instancia en el mapa ya tiene el estado isPrimary correcto (true si fue la primera).
                    // Opcional: Si la posición del DTO actual es mejor (ej. más pequeña), podrías actualizarla.
                    // ProductImage existing = uniqueImages.get(imageKey);
                    // if (imageEntity.getPosition() != null && (existing.getPosition() == null || imageEntity.getPosition() < existing.getPosition())) {
                    //     existing.setPosition(imageEntity.getPosition());
                    // }
                }
            } catch (Exception e) {
                log.error("Error procesando imagen (índice {}) para producto DTO ID {}: {}", i, dto.getId(), e.getMessage(), e);
            }
        }

        // Convertir el LinkedHashMap a una lista para el producto
        List<ProductImage> finalProcessedImages = new ArrayList<>(uniqueImages.values());

        // --- Bloque de validación y ajuste defensivo (mejorado) ---
        boolean primaryActuallySet = finalProcessedImages.stream().anyMatch(img -> Boolean.TRUE.equals(img.getIsPrimary()));
        if (!finalProcessedImages.isEmpty() && !primaryActuallySet) {
            log.warn("Producto ID {}: Después del procesamiento, ninguna imagen fue marcada como primaria. Esto es inesperado si hay imágenes. Forzando la primera imagen en la lista procesada como primaria.", product.getId());
            // Como fallback, forzamos la primera imagen de la lista final como primaria
            finalProcessedImages.get(0).setIsPrimary(true);
        } else if (primaryActuallySet) {
            long primaryCount = finalProcessedImages.stream().filter(img -> Boolean.TRUE.equals(img.getIsPrimary())).count();
            if (primaryCount > 1) {
                log.warn("Producto ID {}: Múltiples imágenes ({}) marcadas como primarias. Revisar lógica, solo la de índice 0 debería serlo. Ajustando para que solo la primera sea primaria.", product.getId(), primaryCount);
                // Si por alguna razón hay múltiples primarias, aseguramos que solo la primera lo sea
                boolean firstPrimaryFound = false;
                for (ProductImage img : finalProcessedImages) {
                    if (Boolean.TRUE.equals(img.getIsPrimary())) {
                        if (!firstPrimaryFound) {
                            firstPrimaryFound = true; // Mantenerla como primaria
                        } else {
                            img.setIsPrimary(false); // Desmarcar las subsiguientes
                        }
                    }
                }
            }
            // Si primaryCount == 1, no hacemos nada, ya está correcto.
        }
        // --- Fin del bloque de validación y ajuste defensivo ---

        // Ordenar las imágenes por el campo 'position' antes de asignarlas al producto
        finalProcessedImages.sort(Comparator.comparing(ProductImage::getPosition, Comparator.nullsLast(Comparator.naturalOrder())));

        product.setImages(finalProcessedImages);
    }

    /**
     * Convierte un objeto de imagen (ProductImage DTO o Map) a una entidad ProductImage.
     * Reutiliza instancias de la caché o del repositorio si ya existen.
     *
     * @param imageObj El objeto de imagen del DTO de WooCommerce.
     * @param imageCache Un caché de ProductImage para reutilizar instancias.
     * @return La entidad ProductImage correspondiente, o null si no es válida.
     */
    private ProductImage convertToProductImage(Object imageObj, Map<Long, ProductImage> imageCache) {
        Long imageId;
        String src;
        String name;
        String alt;
        Integer position;
        // Object rawPosition; // Para logging, no es estrictamente necesario aquí

        if (imageObj instanceof ProductImage dtoImage) { // Si ya es una instancia de ProductImage (ej. de un DTO mapeado)
            imageId = dtoImage.getId();
            src = dtoImage.getSrc();
            name = dtoImage.getName();
            alt = dtoImage.getAlt();
            position = dtoImage.getPosition();
            // rawPosition = position;
            log.trace("Image from DTO (ProductImage instance): id={}, src={}, name={}, alt={}, position={}", imageId, src, name, alt, position);
        } else if (imageObj instanceof Map<?, ?> imageMap) { // Si es un mapa (JSON genérico)
            imageId = parseSafeLong(imageMap.get("id"));
            src = getSafeString(imageMap, "src");
            name = getSafeString(imageMap, "name");
            alt = getSafeString(imageMap, "alt");
            // rawPosition = imageMap.get("position");
            position = parseSafeInteger(imageMap.get("position"));
            log.trace("Image from DTO (Map instance): id={}, src={}, name={}, alt={}, rawPositionValue={}, parsedPosition={}", imageId, src, name, alt, imageMap.get("position"), position);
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

        // Buscar en caché por ID
        if (imageId != null && imageCache.containsKey(imageId)) {
            imageEntity = imageCache.get(imageId);
        } else {
            // Buscar en repositorio por SRC si no está en caché por ID
            Optional<ProductImage> foundBySrc = productImageRepository.findBySrc(src);
            if (foundBySrc.isPresent()) {
                imageEntity = foundBySrc.get();
                // Si la imagen encontrada por SRC tiene un ID y no está en caché, añadirla
                if (imageEntity.getId() != null && !imageCache.containsKey(imageEntity.getId())) {
                    imageCache.put(imageEntity.getId(), imageEntity);
                }
                // Si el DTO tenía un ID diferente al encontrado por SRC, loguear advertencia
                if (imageId != null && !imageId.equals(imageEntity.getId())) {
                    log.warn("Conflicto de ID para imagen con src {}. ID DTO: {}, ID encontrado por src: {}. Usando entidad con ID: {}",
                            src, imageId, imageEntity.getId(), imageEntity.getId());
                }
            } else {
                // Si no se encuentra, crear una nueva entidad
                imageEntity = new ProductImage();
            }

            // Si el DTO tenía un ID, asignarlo a la entidad y añadir/actualizar en caché
            if (imageId != null) {
                imageEntity.setId(imageId);
                imageCache.put(imageId, imageEntity); // Siempre poner en caché con el ID del DTO
            } else if (imageEntity.getId() != null && !imageCache.containsKey(imageEntity.getId())) {
                // Si la entidad ya tenía un ID (ej. de DB) y no estaba en caché, añadirla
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

        List<Category> processedCategories = new ArrayList<>();
        for (Object catObj : dto.getCategories()) {
            try {
                Category categoryEntity = convertToCategory(catObj, categoryCache);
                if (categoryEntity != null) {
                    if (!processedCategories.contains(categoryEntity)) { // Evitar duplicados
                        processedCategories.add(categoryEntity);
                    }
                }
            } catch (Exception e) {
                log.error("Error procesando categoría para producto DTO ID {}: {}", dto.getId(), e.getMessage(), e);
            }
        }
        product.setCategories(processedCategories);
    }

    private Category convertToCategory(Object categoryObj, Map<Long, Category> categoryCache) {
        Long categoryId;
        String name;
        String slug;

        if (categoryObj instanceof CategoryDTO categoryDTO) {
            categoryId = categoryDTO.getId();
            name = categoryDTO.getName();
            slug = categoryDTO.getSlug();
        } else if (categoryObj instanceof Map<?, ?> categoryMap) {
            categoryId = parseSafeLong(categoryMap.get("id"));
            name = getSafeString(categoryMap, "name");
            slug = getSafeString(categoryMap, "slug");
        } else if (categoryObj instanceof Category existingEntity) { // Si ya es una entidad Category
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
            result.setSavedItems(savedProducts.size());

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
        result.setDurationMillis(duration);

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
}