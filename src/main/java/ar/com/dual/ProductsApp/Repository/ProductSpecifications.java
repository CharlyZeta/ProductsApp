// En: D:/ProyectosDual/ProductsApp/src/main/java/ar/com/dual/ProductsApp/Repository/Specifications/ProductSpecifications.java
package ar.com.dual.ProductsApp.Repository;

import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Model.Category; // <-- AÑADIR IMPORT
import jakarta.persistence.criteria.Join; // <-- AÑADIR IMPORT
import jakarta.persistence.criteria.JoinType; // <-- AÑADIR IMPORT
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.List; // <-- AÑADIR IMPORT
import java.util.Set; // <-- AÑADIR IMPORT (si se usa Set para los IDs)

public class ProductSpecifications {

    public static Specification<Product> nameOrSkuContains(String searchTerm) {
        // ... (código existente) ...
        return (root, query, criteriaBuilder) -> {
            if (searchTerm == null || searchTerm.isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            String likePattern = "%" + searchTerm.toLowerCase() + "%";
            Predicate namePredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), likePattern);
            Predicate skuPredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("sku")), likePattern);
            return criteriaBuilder.or(namePredicate, skuPredicate);
        };
    }

    public static Specification<Product> hasStock() {
        // ... (código existente) ...
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.greaterThan(root.get("stockQuantity"), 0);
    }

    public static Specification<Product> isOutOfStock() {
        // ... (código existente) ...
        return (root, query, criteriaBuilder) -> {
            Predicate quantityIsNull = criteriaBuilder.isNull(root.get("stockQuantity"));
            Predicate quantityIsZeroOrLess = criteriaBuilder.lessThanOrEqualTo(root.get("stockQuantity"), 0);
            return criteriaBuilder.or(quantityIsNull, quantityIsZeroOrLess);
        };
    }

    public static Specification<Product> inCategories(Set<Long> categoryIds) { // <-- NUEVO MÉTODO
        return (root, query, criteriaBuilder) -> {
            if (categoryIds == null || categoryIds.isEmpty()) {
                return criteriaBuilder.conjunction(); // No aplicar filtro si no hay IDs
            }
            // Asegurarse de que no se creen joins duplicados si la query ya los tiene
            // (JPA suele manejar esto, pero es bueno tenerlo en cuenta)
            // query.distinct(true); // Podría ser necesario si hay duplicados por múltiples categorías

            Join<Product, Category> categoryJoin = root.join("categories", JoinType.INNER);
            return categoryJoin.get("id").in(categoryIds);
        };
    }
}