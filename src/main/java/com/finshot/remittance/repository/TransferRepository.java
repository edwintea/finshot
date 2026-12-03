package com.finshot.remittance.repository;

import com.finshot.remittance.entity.TransferEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface TransferRepository extends JpaRepository<TransferEntity, String> {
    Optional<TransferEntity> findByPartnerRef(String partnerRef);

    @Query("SELECT t FROM TransferEntity t WHERE t.customerId = :customerId AND t.status NOT IN ('CANCELLED', 'FAILED')")
    List<TransferEntity> findActiveTransfersByCustomer(@Param("customerId") String customerId);
}
