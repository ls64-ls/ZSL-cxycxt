package edu.niit.rcyc.ai.controller;

import java.util.List;

import edu.niit.rcyc.ai.common.ApiResponse;
import edu.niit.rcyc.ai.dto.ForecastHistoryItem;
import edu.niit.rcyc.ai.dto.ForecastResponse;
import edu.niit.rcyc.ai.service.ForecastService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class ForecastController {

    private final ForecastService forecastService;

    @GetMapping("/forecast")
    public ApiResponse<ForecastResponse> forecast(
            @RequestParam(value = "region", required = false) String region,
            @RequestParam(value = "months", defaultValue = "3") Integer months,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-Username", required = false) String username) {
        return ApiResponse.ok(forecastService.forecast(region, months, userId, username));
    }

    @GetMapping("/forecast/history")
    public ApiResponse<List<ForecastHistoryItem>> history(
            @RequestParam(value = "region", required = false) String region) {
        return ApiResponse.ok(forecastService.history(region));
    }

    @GetMapping("/forecast/regions")
    public ApiResponse<List<String>> regions() {
        return ApiResponse.ok(forecastService.regions());
    }
}
