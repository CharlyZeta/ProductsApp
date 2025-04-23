package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.*;
import ar.com.dual.ProductsApp.Repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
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
                System.err.println("Formato de dimensiones sin ' x ' para el producto con ID: " + product.getId() + " - Valor: " + product.getDimensions());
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
        // Se necesitará lógica para convertir CategoryDTO a Category entity si es necesario para la creación/actualización
        // Esto podría implicar buscar las categorías existentes por ID.
        // Por ahora, se lo dejará como está para enfocarnos en la lectura.
        // product.setCategories(dto.getCategories());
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