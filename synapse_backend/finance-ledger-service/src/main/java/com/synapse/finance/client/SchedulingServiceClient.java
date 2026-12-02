package com.synapse.finance.client;

import com.synapse.finance.client.dto.ClientApiResponse;
import com.synapse.finance.client.dto.TermClientDto;
import com.synapse.finance.config.FeignClientConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@FeignClient(name = "scheduling-service", configuration = FeignClientConfig.class)
public interface SchedulingServiceClient {

    @GetMapping("/api/v1/scheduling/terms")
    ClientApiResponse<List<TermClientDto>> listTerms();
}
