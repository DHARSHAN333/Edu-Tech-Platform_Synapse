package com.synapse.assignment.client;

import com.synapse.assignment.client.dto.ClientApiResponse;
import com.synapse.assignment.client.dto.NotificationRequest;
import com.synapse.assignment.config.FeignClientConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "notification-service", configuration = FeignClientConfig.class)
public interface NotificationServiceClient {

    @PostMapping("/api/v1/notifications/dispatch")
    ClientApiResponse<Object> dispatch(@RequestBody NotificationRequest request);
}
