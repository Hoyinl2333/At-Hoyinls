package com.ho.hoecommerce.cart.repo;

import com.ho.hoecommerce.cart.entity.CartItemEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartItemRepository extends JpaRepository<CartItemEntity, Long> {
    List<CartItemEntity> findByUserId(long userId);

    Optional<CartItemEntity> findByUserIdAndProductId(long userId, long productId);

    void deleteByUserIdAndProductId(long userId, long productId);

    void deleteByUserId(long userId);

    void deleteByProductId(long productId);
}
