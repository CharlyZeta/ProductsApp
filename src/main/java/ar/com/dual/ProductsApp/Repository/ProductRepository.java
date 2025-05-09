// En: D:/ProyectosDual/ProductsApp/src/main/java/ar/com/dual/ProductsApp/Repository/ProductRepository.java
package ar.com.dual.ProductsApp.Repository;

import ar.com.dual.ProductsApp.Model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

}