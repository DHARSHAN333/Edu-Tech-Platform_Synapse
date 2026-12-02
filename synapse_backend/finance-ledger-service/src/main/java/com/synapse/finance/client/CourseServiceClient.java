package com.synapse.finance.client;

import com.synapse.finance.client.dto.ClientApiResponse;
import com.synapse.finance.client.dto.CourseClientDto;
import com.synapse.finance.config.FeignClientConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@FeignClient(name = "course-service", configuration = FeignClientConfig.class)
public interface CourseServiceClient {

    @GetMapping("/api/v1/courses")
    ClientApiResponse<List<CourseClientDto>> listCourses();
}
