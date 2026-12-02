package com.synapse.finance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "ledger_entries")
public class LedgerEntry extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private String studentId;

    @Column(name = "invoice_id")
    private Long invoiceId;

    @Column(name = "action", nullable = false)
    private String action;

    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    @Column(name = "entry_type", nullable = false)
    private String entryType;

    @Column(name = "balance_after")
    private BigDecimal balanceAfter;
}
