package ar.com.dual.ProductsApp.Repository;

import ar.com.dual.ProductsApp.Model.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    Optional<ProductImage> findBySrc(String src);

}
