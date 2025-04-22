package ar.com.dual.ProductsApp.Repository;

import ar.com.dual.ProductsApp.Model.PriceCoefficients;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PriceCoefficientsRepository extends JpaRepository<PriceCoefficients, Long> {
    Optional<PriceCoefficients> findTopByOrderByLastUpdatedDesc();
}