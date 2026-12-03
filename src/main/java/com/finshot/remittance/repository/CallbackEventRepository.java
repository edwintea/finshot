package com.finshot.remittance.repository;

import com.finshot.remittance.entity.CallbackEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CallbackEventRepository extends JpaRepository<CallbackEventEntity, String> {}
