package org.vti.dtn2504.mallservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.vti.dtn2504.mallservice.entity.Cart;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CartRepository extends JpaRepository<Cart, Long> {
//    Optional<Cart> findByUserId(Long userId);
    @Query("SELECT c FROM Cart c LEFT JOIN c.items WHERE c.userId = :userId")
    Optional<Cart> findByUserIdWithItems(Long userId);

    @Query("SELECT COUNT(ci) from CartItem ci WHERE ci.cart.userId = :userId AND ci.selected = true")
    Long countSelectedItems(@Param("userId") Long userId);
}
