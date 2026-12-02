package com.synapse.enrollment.client;

import com.synapse.enrollment.client.dto.AuditLogRequest;
import com.synapse.enrollment.client.dto.ClientApiResponse;
import com.synapse.enrollment.config.FeignClientConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "audit-service", configuration = FeignClientConfig.class)
public interface AuditServiceClient {

    @PostMapping("/api/v1/audit/logs")
    ClientApiResponse<Object> createLog(@RequestBody AuditLogRequest request);
}
