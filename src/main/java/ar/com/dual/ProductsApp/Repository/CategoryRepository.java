package ar.com.dual.ProductsApp.Repository;

import ar.com.dual.ProductsApp.Model.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
}

