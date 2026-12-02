package com.synapse.finance.client;

import com.synapse.finance.client.dto.ClientApiResponse;
import com.synapse.finance.client.dto.EnrollmentClientDto;
import com.synapse.finance.config.FeignClientConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "enrollment-service", configuration = FeignClientConfig.class)
public interface EnrollmentServiceClient {

    @GetMapping("/api/v1/enrollments")
    ClientApiResponse<List<EnrollmentClientDto>> getEnrollmentsByCourse(@RequestParam("courseId") UUID courseId);
}
