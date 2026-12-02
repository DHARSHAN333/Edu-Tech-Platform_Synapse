package com.synapse.enrollment.client;

import com.synapse.enrollment.client.dto.ClientApiResponse;
import com.synapse.enrollment.client.dto.DispatchNotificationRequest;
import com.synapse.enrollment.config.FeignClientConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "notification-service", configuration = FeignClientConfig.class)
public interface NotificationServiceClient {

    @PostMapping("/api/v1/notifications/dispatch")
    ClientApiResponse<Object> dispatch(@RequestBody DispatchNotificationRequest request);
}
