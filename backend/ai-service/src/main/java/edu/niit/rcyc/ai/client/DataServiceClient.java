package edu.niit.rcyc.ai.client;

import java.util.List;

import edu.niit.rcyc.ai.client.dto.JobDetailDto;
import edu.niit.rcyc.ai.common.ApiResponse;
import edu.niit.rcyc.ai.dto.MonthlyStat;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "data-service")
public interface DataServiceClient {

    @GetMapping("/api/v1/data/internal/monthly-stats")
    ApiResponse<List<MonthlyStat>> monthlyStats(@RequestParam("region") String region,
                                                @RequestParam("months") int months,
                                                @RequestHeader("X-Internal-Token") String internalToken);

    @GetMapping("/api/v1/data/internal/jobs/{id}")
    ApiResponse<JobDetailDto> getJob(@PathVariable("id") Long id,
                                     @RequestHeader("X-Internal-Token") String internalToken);

    @PostMapping("/api/v1/data/internal/jobs/{id}/extracted")
    ApiResponse<Void> markExtracted(@PathVariable("id") Long id,
                                    @RequestHeader("X-Internal-Token") String internalToken);
}
