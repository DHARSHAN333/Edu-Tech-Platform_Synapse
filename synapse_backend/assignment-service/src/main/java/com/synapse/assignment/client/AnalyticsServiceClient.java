package com.synapse.assignment.client;

import com.synapse.assignment.client.dto.ClientApiResponse;
import com.synapse.assignment.client.dto.ProgressUpdateRequest;
import com.synapse.assignment.config.FeignClientConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "analytics-service", configuration = FeignClientConfig.class)
public interface AnalyticsServiceClient {

    @PostMapping("/api/v1/analytics/progress")
    ClientApiResponse<Object> updateProgress(@RequestBody ProgressUpdateRequest request);
}
