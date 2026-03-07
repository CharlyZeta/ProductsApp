package ar.com.dual.CustomersApp.Repository;

import ar.com.dual.CustomersApp.Model.Customer;
import org.springframework.data.jpa.domain.Specification;

public class CustomerSpecifications {

    public static Specification<Customer> nameOrEmailContains(String searchTerm) {
        return (root, query, cb) -> {
            String pattern = "%" + searchTerm.toLowerCase() + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("firstName")), pattern),
                    cb.like(cb.lower(root.get("lastName")), pattern),
                    cb.like(cb.lower(root.get("email")), pattern)
            );
        };
    }

    // Ejemplo para filtrar por zona si 'zone' fuera un campo directo en Customer
    // public static Specification<Customer> hasZone(String zone) {
    //     return (root, query, cb) -> cb.equal(root.get("zone"), zone);
    // }

    // Si 'zone' está en metaData (Map<String, String>), la implementación es más compleja
    // y depende de cómo se almacenen los metadatos en tu base de datos (ej. JSONB en PostgreSQL).
    // Podrías necesitar funciones de base de datos personalizadas o una estrategia diferente.
    /*
    public static Specification<Customer> metaDataContains(String key, String value) {
        return (root, query, cb) -> {
            // Implementación específica para tu base de datos y mapeo de metaData
            // Por ejemplo, para JSONB en PostgreSQL con Hibernate 6:
            // return cb.isTrue(cb.function("jsonb_extract_path_text", String.class, root.get("metaData"), cb.literal(key)).equal(value));
            return null; // Placeholder
        };
    }
    */
}