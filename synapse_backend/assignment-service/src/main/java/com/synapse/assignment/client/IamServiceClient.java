package com.synapse.assignment.client;

import com.synapse.assignment.client.dto.ClientApiResponse;
import com.synapse.assignment.client.dto.UserDto;
import com.synapse.assignment.config.FeignClientConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "iam-service", configuration = FeignClientConfig.class)
public interface IamServiceClient {

    @GetMapping("/api/v1/users/{userId}")
    ClientApiResponse<UserDto> getUser(@PathVariable("userId") UUID userId);
}
