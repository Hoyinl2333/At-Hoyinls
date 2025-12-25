package com.ho.hoecommerce.customer.repo;

import com.ho.hoecommerce.customer.entity.CustomerEventEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerEventRepository extends JpaRepository<CustomerEventEntity, Long>, JpaSpecificationExecutor<CustomerEventEntity> {

    @Query("""
            select e.userId as userId, max(e.createdAt) as lastActiveAt
            from CustomerEventEntity e
            where e.userId in :userIds
            group by e.userId
            """)
    List<UserLastActiveProjection> findLastActiveAtByUserIds(@Param("userIds") Collection<Long> userIds);

    @Query("select max(e.createdAt) from CustomerEventEntity e where e.userId = :userId")
    Instant findLastActiveAtByUserId(@Param("userId") long userId);

    interface UserLastActiveProjection {
        Long getUserId();

        Instant getLastActiveAt();
    }
}

