package com.ho.hoecommerce.address.repo;

import com.ho.hoecommerce.address.entity.AddressEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AddressRepository extends JpaRepository<AddressEntity, Long> {
    List<AddressEntity> findByUserIdOrderByIsDefaultDescIdDesc(long userId);

    Optional<AddressEntity> findByIdAndUserId(long id, long userId);

    boolean existsByUserIdAndIsDefaultTrue(long userId);

    long countByUserId(long userId);

    Optional<AddressEntity> findFirstByUserIdOrderByIdAsc(long userId);

    @Modifying
    @Query("update AddressEntity a set a.isDefault=false where a.userId=:userId and a.isDefault=true and a.id<>:id")
    int clearDefaultExcept(@Param("userId") long userId, @Param("id") long id);
}

