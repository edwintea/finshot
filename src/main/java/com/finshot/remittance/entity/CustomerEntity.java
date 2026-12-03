package com.finshot.remittance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "customers")
public class CustomerEntity {
    @Id
    @Column(name = "customer_id", length = 10)
    private String customerId;

    @Column(name = "name", length = 100, nullable = false)
    private String name;

    public String getCustomerId() {
        return customerId;
    }

    public String getName() {
        return name;
    }
}
