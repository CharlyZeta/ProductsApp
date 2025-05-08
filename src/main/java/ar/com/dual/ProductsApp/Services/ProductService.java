package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.*;
import ar.com.dual.ProductsApp.Repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.*;

import java.util.stream.Collectors;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);


    public List<ProductDTO> getAllProducts() {
        return productRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public Optional<ProductDTO> getProductById(Long id) {
        return productRepository.findById(id)
                .map(this::convertToDTO);
    }

    @Transactional
    public ProductDTO createProduct(ProductDTO productDTO) {
        Product product = convertToEntity(productDTO);
        Product savedProduct = productRepository.save(product);
        return convertToDTO(savedProduct);
    }

    @Transactional
    public Optional<ProductDTO> updateProduct(Long id, ProductDTO productDTO) {
        return productRepository.findById(id)
                .map(existingProduct -> {
                    Product updatedProduct = convertToEntity(productDTO);
                    updatedProduct.setId(id); // Asegurar que el ID sea el correcto
                    Product savedProduct = productRepository.save(updatedProduct);
                    return convertToDTO(savedProduct);
                });
    }

    @Transactional
    public boolean deleteProduct(Long id) {
        if (productRepository.existsById(id)) {
            productRepository.deleteById(id);
            return true;
        }
        return false;
    }

    private ProductDTO convertToDTO(Product product) {
        ProductDTO dto = new ProductDTO();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setShort_description(product.getShortDescription());
        dto.setSku(product.getSku());
        dto.setStock_status(product.getStockStatus());
        dto.setWeight(String.valueOf(product.getWeight()));
        // Corrección: No necesitas String.valueOf si los campos ya son String en la entidad
        dto.setPermalink(product.getProductLink());
        dto.setGlobal_unique_id(product.getGlobal_unique_id());
        dto.setStatus(product.getStatus());
        // --- INICIO: Mapeo de Atributos ---
        Map<String, String> entityAttributes = product.getAttributes();
        if (entityAttributes != null && !entityAttributes.isEmpty()) {
            List<WooCommerceAttributeDTO> dtoAttributes = new ArrayList<>();
            for (Map.Entry<String, String> entry : entityAttributes.entrySet()) {
                WooCommerceAttributeDTO attrDto = new WooCommerceAttributeDTO();
                attrDto.setName(entry.getKey()); // El nombre del atributo es la clave del mapa

                // El valor del mapa es un String con opciones separadas por coma (asumiendo)
                // Lo dividimos para crear la lista de opciones del DTO
                String optionsString = entry.getValue();
                if (optionsString != null && !optionsString.isEmpty()) {
                    // Dividir por coma y espacio opcional alrededor
                    attrDto.setOptions(List.of(optionsString.split(",\\s*")));
                } else {
                    attrDto.setOptions(new ArrayList<>()); // Lista vacía si no hay opciones
                }
                dtoAttributes.add(attrDto);
            }
            dto.setAttributes(dtoAttributes);
        } else {
            dto.setAttributes(new ArrayList<>()); // Devolver lista vacía si no hay atributos
        }
        // --- FIN: Mapeo de Atributos ---


        if (product.getDimensions() != null && !product.getDimensions().isEmpty() && product.getDimensions().contains(" x ")) {
            String[] parts = product.getDimensions().split(" x ");
            if (parts.length == 3) {
                Dimension dimensionDTO = new Dimension();
                dimensionDTO.setLength(parts[0].trim());
                dimensionDTO.setWidth(parts[1].trim());
                dimensionDTO.setHeight(parts[2].trim());
                dto.setDimensions(dimensionDTO);
            } else {
                log.error("Formato de dimensiones inesperado (partes != 3) para el producto con ID: {} - Valor: {}", product.getId(), product.getDimensions());
                dto.setDimensions(null);
            }
        } else {
            // Este bloque manejará los casos donde dimensions es null o no contiene " x " o está vacío
            if (product.getDimensions() != null && !product.getDimensions().isEmpty()) {
                log.warn("Producto ID {} tiene dimensiones pero sin formato 'L x W x H': {}", product.getId(), product.getDimensions());
            }
            dto.setDimensions(null);
        }

        // Asegúrate que las imágenes y categorías no sean null antes de procesar
        if (product.getImages() != null) {
            dto.setImages(product.getImages());
        } else {
            dto.setImages(new ArrayList<>());
        }

        if (product.getCategories() != null) {
            dto.setCategories(product.getCategories().stream()
                    .map(this::convertToCategoryDTO)
                    .collect(Collectors.toList()));
        } else {
            dto.setCategories(new ArrayList<>());
        }
        dto.setPrice(product.getPrice() != null ? product.getPrice().toString() : null);
        dto.setRegular_price(product.getRegularPrice() != null ? product.getRegularPrice().toString() : null);
        dto.setSale_price(product.getSalePrice() != null ? product.getSalePrice().toString() : null);
        return dto;
    }

    private CategoryDTO convertToCategoryDTO(Category category) {
        if (category == null) return null; // Añadir chequeo de nulidad
        CategoryDTO dto = new CategoryDTO();
        dto.setId(category.getId());
        dto.setName(category.getName());
        dto.setSlug(category.getSlug());
        dto.setDescription(category.getDescription());
        dto.setDisplayOrder(category.getDisplayOrder());
        if (category.getParentCategory() != null) {
            dto.setParentCategoryId(category.getParentCategory().getId());
        }
        return dto;
    }

    private Product convertToEntity(ProductDTO dto) {
        if (dto == null) return null; // Añadir chequeo de nulidad
        Product product = new Product();
        // Si es una actualización, podríamos querer buscar el producto existente primero
        // pero para la conversión simple, está bien así si el ID viene en el DTO.
        product.setId(dto.getId());
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setShortDescription(dto.getShort_description());
        product.setSku(dto.getSku());
        product.setStockStatus(dto.getStock_status());
        product.setStatus(dto.getStatus()); // Añadido mapeo de status
        product.setProductLink(dto.getPermalink()); // Mapear permalink a productLink
        product.setGlobal_unique_id(dto.getGlobal_unique_id()); // Mapear global_unique_id

        try {
            // Asegurarse que dto.getWeight() no sea null antes de parsear
            if (dto.getWeight() != null && !dto.getWeight().isBlank()) {
                product.setWeight(Double.parseDouble(dto.getWeight()));
            } else {
                product.setWeight(0.0); // O null si el campo en DB lo permite
            }
        } catch (NumberFormatException e) {
            log.error("Error al convertir weight a Double: {}", dto.getWeight(), e);
            product.setWeight(0.0); // O null
        }

        if (dto.getDimensions() != null) {
            // Asegurarse que los componentes no sean null
            String length = dto.getDimensions().getLength() != null ? dto.getDimensions().getLength() : "";
            String width = dto.getDimensions().getWidth() != null ? dto.getDimensions().getWidth() : "";
            String height = dto.getDimensions().getHeight() != null ? dto.getDimensions().getHeight() : "";
            product.setDimensions(length + " x " + width + " x " + height);
        } else {
            product.setDimensions(null); // O "" según prefieras
        }

        // Mapeo de Imágenes (asumiendo que el DTO tiene la lista correcta)
        if (dto.getImages() != null) {
            product.setImages(dto.getImages()); // Cuidado: Esto podría requerir buscar/crear entidades Image
        } else {
            product.setImages(new ArrayList<>());
        }

        // Mapeo de Categorías (requiere convertir CategoryDTO a Category)
        if (dto.getCategories() != null) {
            // Esto es más complejo, necesitarías buscar las Category por ID o crear nuevas
            // Dejamos pendiente esta lógica compleja o asumimos que no se actualizan por aquí
            log.warn("La conversión de CategoryDTO a Category en convertToEntity no está implementada completamente.");
            product.setCategories(new ArrayList<Category>()); // Inicializar vacío por ahora
        } else {
            product.setCategories(new ArrayList<Category>());
        }

        // Mapeo de Atributos (requiere convertir List<WooCommerceAttributeDTO> a Map<String, String>)
        if (dto.getAttributes() != null) {
            Map<String, String> entityAttrs = new HashMap<>();
            for (WooCommerceAttributeDTO attrDto : dto.getAttributes()) {
                if (attrDto.getName() != null && attrDto.getOptions() != null) {
                    entityAttrs.put(attrDto.getName(), String.join(", ", attrDto.getOptions()));
                }
            }
            product.setAttributes(entityAttrs);
        } else {
            product.setAttributes(new HashMap<>());
        }


        try {
            product.setPrice(dto.getPrice() != null && !dto.getPrice().isBlank() ? new BigDecimal(dto.getPrice()).setScale(2, RoundingMode.HALF_UP) : null);
            product.setRegularPrice(dto.getRegular_price() != null && !dto.getRegular_price().isBlank() ? new BigDecimal(dto.getRegular_price()).setScale(2, RoundingMode.HALF_UP) : null);
            product.setSalePrice(dto.getSale_price() != null && !dto.getSale_price().isBlank() ? new BigDecimal(dto.getSale_price()).setScale(2, RoundingMode.HALF_UP) : null);
        } catch (NumberFormatException e) {
            log.error("Error al convertir precios a BigDecimal", e);
            // Decidir si ponerlos a null o BigDecimal.ZERO
            product.setPrice(null);
            product.setRegularPrice(null);
            product.setSalePrice(null);
        }
        return product;
    }


    /**
     * Obtiene un mapa con los filtros disponibles basados en los atributos de todos los productos.
     * Las claves son los nombres de los atributos y los valores son listas de opciones únicas.
     *
     * @return Un Mapa donde la clave es el nombre del atributo (String) y el valor es una Lista de opciones únicas (List<String>).
     */
    public Map<String, List<String>> getAvailableFilters() {
        log.info("Iniciando la obtención de filtros disponibles...");
        List<Product> allProducts = productRepository.findAll();
        // Usamos un Set para manejar automáticamente las opciones duplicadas por atributo
        Map<String, Set<String>> availableFilters = new HashMap<>();

        for (Product product : allProducts) {
            Map<String, String> productAttributes = product.getAttributes();
            if (productAttributes != null && !productAttributes.isEmpty()) {
                for (Map.Entry<String, String> entry : productAttributes.entrySet()) {
                    String attributeName = entry.getKey();
                    String optionsString = entry.getValue();

                    if (attributeName != null && !attributeName.isBlank() && optionsString != null && !optionsString.isBlank()) {
                        // Obtiene el Set existente para este nombre de atributo o crea uno nuevo si no existe
                        Set<String> optionsSet = availableFilters.computeIfAbsent(attributeName, k -> new HashSet<>());

                        // Divide el string de opciones y añade cada opción (limpiada) al Set
                        String[] options = optionsString.split(",\\s*");
                        for (String option : options) {
                            if (option != null && !option.isBlank()) {
                                optionsSet.add(option.trim()); // trim() para quitar espacios extra
                            }
                        }
                    }
                }
            }
        }

        // Convierte el Map<String, Set<String>> a Map<String, List<String>> y ordena las listas de opciones
        Map<String, List<String>> sortedFilters = new HashMap<>();
        for (Map.Entry<String, Set<String>> entry : availableFilters.entrySet()) {
            List<String> sortedOptions = entry.getValue().stream().sorted().collect(Collectors.toList());
            sortedFilters.put(entry.getKey(), sortedOptions);
        }

        log.info("Filtros disponibles obtenidos: {}", sortedFilters.keySet());
        return sortedFilters;
    }


}