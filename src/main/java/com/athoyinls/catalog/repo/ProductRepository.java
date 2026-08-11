package com.athoyinls.catalog.repo;

import com.athoyinls.catalog.entity.ProductEntity;
import com.athoyinls.catalog.model.ProductStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<ProductEntity, Long> {
    Optional<ProductEntity> findByNameIgnoreCase(String name);

    Page<ProductEntity> findByStatus(ProductStatus status, Pageable pageable);

    Page<ProductEntity> findByStatusAndNameContainingIgnoreCase(ProductStatus status, String name, Pageable pageable);

    Page<ProductEntity> findByNameContainingIgnoreCase(String name, Pageable pageable);

    @Modifying
    @Query("update ProductEntity p set p.stock = p.stock - :qty where p.id = :id and p.stock >= :qty")
    int decreaseStock(@Param("id") long id, @Param("qty") int qty);

    @Modifying
    @Query("update ProductEntity p set p.stock = p.stock + :qty where p.id = :id")
    int increaseStock(@Param("id") long id, @Param("qty") int qty);
}
