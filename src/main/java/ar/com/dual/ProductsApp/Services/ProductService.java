package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.*;
import ar.com.dual.ProductsApp.Repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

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
        dto.setPermalink(String.valueOf(product.getProductLink()));
        dto.setGlobal_unique_id(String.valueOf(product.getGlobal_unique_id()));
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

                // Otros campos de WooCommerceAttributeDTO (id, position, visible, variation)
                // no están en el Map de la entidad, así que quedarán null o con
                // valores por defecto a menos que los obtengas de otra fuente.
                // Por ejemplo:
                // attrDto.setId(0); // O algún valor por defecto/lógica si es necesario
                // attrDto.setPosition(0);
                // attrDto.setVisible(true); // Asumiendo que son visibles
                // attrDto.setVariation(false); // Asumiendo que no son de variación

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
                System.err.println("Formato de dimensiones inesperado (partes != 3) para el producto con ID: " + product.getId() + " - Valor: " + product.getDimensions());
                dto.setDimensions(null);
            }
        } else {
            // Este bloque manejará los casos donde dimensions es null o no contiene " x " o está vacío
            if (product.getDimensions() != null && !product.getDimensions().isEmpty()) {
                System.err.println("Producto sin medidas configuradas!");
            }
            dto.setDimensions(null);
        }

        dto.setImages(product.getImages());
        dto.setCategories(product.getCategories().stream()
                .map(this::convertToCategoryDTO)
                .collect(Collectors.toList()));
        dto.setPrice(product.getPrice() != null ? product.getPrice().toString() : null);
        dto.setRegular_price(product.getRegularPrice() != null ? product.getRegularPrice().toString() : null);
        dto.setSale_price(product.getSalePrice() != null ? product.getSalePrice().toString() : null);
        return dto;
    }

    private CategoryDTO convertToCategoryDTO(Category category) {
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
        Product product = new Product();
        product.setId(dto.getId());
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setShortDescription(dto.getShort_description());
        product.setSku(dto.getSku());
        product.setStockStatus(dto.getStock_status());
        try {
            product.setWeight(Double.parseDouble(dto.getWeight()));
        } catch (NumberFormatException e) {
            product.setWeight(0.0);
        }
        if (dto.getDimensions() != null) {
            product.setDimensions(dto.getDimensions().getLength() + " x " + dto.getDimensions().getWidth() + " x " + dto.getDimensions().getHeight());
        }
        product.setImages(dto.getImages());

        try {
            product.setPrice(dto.getPrice() != null ? new BigDecimal(dto.getPrice()).setScale(2, RoundingMode.HALF_UP) : null);
            product.setRegularPrice(dto.getRegular_price() != null ? new BigDecimal(dto.getRegular_price()).setScale(2, RoundingMode.HALF_UP) : null);
            product.setSalePrice(dto.getSale_price() != null ? new BigDecimal(dto.getSale_price()).setScale(2, RoundingMode.HALF_UP) : null);
        } catch (NumberFormatException e) {
            // Manejar error de conversión de BigDecimal
        }
        return product;
    }
}