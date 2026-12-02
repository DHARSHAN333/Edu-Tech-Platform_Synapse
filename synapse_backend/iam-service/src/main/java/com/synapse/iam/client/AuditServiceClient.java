package com.synapse.iam.client;

import com.synapse.iam.client.dto.AuditLogRequest;
import com.synapse.iam.client.dto.ClientApiResponse;
import com.synapse.iam.config.FeignClientConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "audit-service", configuration = FeignClientConfig.class)
public interface AuditServiceClient {

    @PostMapping("/api/v1/audit/logs")
    ClientApiResponse<Object> createLog(@RequestBody AuditLogRequest request);
}
