package com.creditflow.Invoice_service.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.creditflow.Invoice_service.entity.Product;

import jakarta.persistence.LockModeType;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByProductCode(String productCode);

    boolean existsByProductCode(String productCode);

    List<Product> findByIsActiveTrue();

    @Query(value = """
            select coalesce(max(cast(substring(product_code, 5) as unsigned)), 0)
            from products
            where product_code like 'PRD-%'
            """, nativeQuery = true)
    Long findMaxProductSequence();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.productCode = :productCode")
    Optional<Product> findByProductCodeForUpdate(@Param("productCode") String productCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id in :ids order by p.id")
    List<Product> findByIdInOrderByIdAscForUpdate(@Param("ids") List<Long> ids);

    @Query(value = "select get_lock('creditflow_product_code', 10)", nativeQuery = true)
    Integer acquireProductCodeLock();

    @Query(value = "select release_lock('creditflow_product_code')", nativeQuery = true)
    Integer releaseProductCodeLock();
}
