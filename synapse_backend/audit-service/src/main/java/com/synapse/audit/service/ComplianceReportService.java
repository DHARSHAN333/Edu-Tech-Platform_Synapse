package com.synapse.audit.service;

import com.synapse.audit.dto.request.GenerateComplianceReportRequest;
import com.synapse.audit.dto.response.ComplianceReportResponse;

import java.util.List;
import java.util.UUID;

public interface ComplianceReportService {

    ComplianceReportResponse generateReport(GenerateComplianceReportRequest request, UUID generatedBy);

    List<ComplianceReportResponse> listReports();
}
