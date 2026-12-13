package com.campus.erp.audit;

import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditLogRepository auditLogs;

    public AuditService(AuditLogRepository auditLogs) {
        this.auditLogs = auditLogs;
    }

    public void record(Long schoolId, Long actorUserId, String action, String entityType, Long entityId) {
        AuditLog log = new AuditLog();
        log.setSchoolId(schoolId);
        log.setActorUserId(actorUserId);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        auditLogs.save(log);
    }
}
