package com.thosem.abiijava.repository.security;

import com.thosem.abiijava.entity.security.SecurityAuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SecurityAuditEventRepository extends JpaRepository<SecurityAuditEvent, Long> {
}
