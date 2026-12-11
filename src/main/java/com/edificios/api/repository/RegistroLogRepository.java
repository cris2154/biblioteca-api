package com.edificios.api.repository;

import com.edificios.api.model.RegistroLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RegistroLogRepository
        extends JpaRepository<RegistroLog, Long>, JpaSpecificationExecutor<RegistroLog> {
}
