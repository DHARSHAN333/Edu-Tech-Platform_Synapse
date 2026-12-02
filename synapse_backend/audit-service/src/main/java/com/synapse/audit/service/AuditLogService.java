package com.synapse.audit.service;

import com.synapse.audit.dto.request.AuditSearchRequest;
import com.synapse.audit.dto.request.CreateAuditLogRequest;
import com.synapse.audit.dto.request.ExportAuditRequest;
import com.synapse.audit.dto.response.AuditLogResponse;
import com.synapse.audit.dto.response.ExportResponse;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;

public interface AuditLogService {

    AuditLogResponse createLog(CreateAuditLogRequest request);

    Page<AuditLogResponse> searchLogs(AuditSearchRequest searchRequest, int page, int size);

    List<AuditLogResponse> getAllLogs();

    AuditLogResponse getLogById(UUID auditId);

    ExportResponse exportLogs(ExportAuditRequest request);
}
