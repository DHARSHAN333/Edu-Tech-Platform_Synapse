package com.synapse.finance.repository;

import com.synapse.finance.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findByInvoiceId(Long invoiceId);
}
