package org.vti.dtn2504.mallservice.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.vti.dtn2504.mallservice.entity.Product;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findByIdAndIsDeletedFalse(Long id);

    Optional<Product> findBySlugAndIsDeletedFalse(String slug);

    Page<Product> findByStatusAndIsDeletedFalse(String status, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.isDeleted = false " +
            "AND p.status = 'ACTIVE' " +
            "AND (LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')))"
            )
    Page<Product> searchProducts (@Param("keyword") String keyword, Pageable pageable);
    @Query("SELECT p FROM Product p WHERE p.isDeleted = false AND p.status = 'ACTIVE' AND p.price BETWEEN :minPrice AND :maxPrice ORDER BY p.price ASC ")
    Page<Product> findByPriceRange(@Param("minPrice") BigDecimal minPrice,@Param("maxPrice") BigDecimal maxPrice, Pageable pageable);
}
