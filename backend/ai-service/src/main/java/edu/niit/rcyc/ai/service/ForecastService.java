package edu.niit.rcyc.ai.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import edu.niit.rcyc.ai.client.DataServiceClient;
import edu.niit.rcyc.ai.common.ApiResponse;
import edu.niit.rcyc.ai.common.BizException;
import edu.niit.rcyc.ai.dto.ForecastHistoryItem;
import edu.niit.rcyc.ai.dto.ForecastPoint;
import edu.niit.rcyc.ai.dto.ForecastResponse;
import edu.niit.rcyc.ai.dto.MonthlyStat;
import edu.niit.rcyc.ai.entity.DemandForecast;
import edu.niit.rcyc.ai.mapper.DemandForecastMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ForecastService {

    public static final String MODEL_NAME = "linear-regression-v1";

    private static final int HISTORY_MONTHS = 12;
    private static final int DEFAULT_FORECAST_MONTHS = 3;
    private static final int MIN_FORECAST_MONTHS = 1;
    private static final int MAX_FORECAST_MONTHS = 6;
    private static final List<String> REGIONS = Arrays.asList("江苏", "浙江", "上海", "安徽");

    private final DataServiceClient dataServiceClient;
    private final DemandForecastMapper demandForecastMapper;
    private final ForecastCalculator forecastCalculator;
    private final AuditService auditService;

    @Value("${rcyc.internal.token}")
    private String internalToken;

    public ForecastResponse forecast(String region, Integer months, Long userId, String username) {
        String normalizedRegion = normalizeRegion(region);
        int forecastMonths = normalizeMonths(months);

        ApiResponse<List<MonthlyStat>> response =
                dataServiceClient.monthlyStats(normalizedRegion, HISTORY_MONTHS, internalToken);
        if (response == null || response.getCode() != 200) {
            throw new BizException(502, "获取区域历史数据失败");
        }

        ForecastCalculator.ForecastResult result =
                forecastCalculator.calculate(response.getData(), forecastMonths);
        saveForecasts(normalizedRegion, result.getPoints());

        String warning = result.getSlope() < 0 ? "岗位需求呈下降趋势，请关注专业调整" : null;
        auditService.record(userId, username, "AI_FORECAST", "region:" + normalizedRegion, "SUCCESS",
                "model=" + MODEL_NAME + ";months=" + forecastMonths);
        return new ForecastResponse(normalizedRegion, MODEL_NAME, result.getPoints(),
                LocalDateTime.now(), warning);
    }

    public List<ForecastHistoryItem> history(String region) {
        LambdaQueryWrapper<DemandForecast> query = new LambdaQueryWrapper<DemandForecast>()
                .orderByAsc(DemandForecast::getForecastMonth);
        if (region != null && !region.trim().isEmpty()) {
            query.eq(DemandForecast::getRegion, region.trim());
        }
        List<DemandForecast> forecasts = demandForecastMapper.selectList(query);
        List<ForecastHistoryItem> items = new ArrayList<ForecastHistoryItem>();
        for (DemandForecast forecast : forecasts) {
            items.add(new ForecastHistoryItem(forecast.getId(), forecast.getRegion(),
                    forecast.getForecastMonth(), forecast.getDemandValue(), forecast.getModelName(),
                    forecast.getCreatedAt()));
        }
        return items;
    }

    public List<String> regions() {
        return REGIONS;
    }

    private void saveForecasts(String region, List<ForecastPoint> points) {
        for (ForecastPoint point : points) {
            DemandForecast existing = demandForecastMapper.selectOne(
                    new LambdaQueryWrapper<DemandForecast>()
                            .eq(DemandForecast::getRegion, region)
                            .eq(DemandForecast::getForecastMonth, point.getMonth())
                            .eq(DemandForecast::getModelName, MODEL_NAME));
            if (existing == null) {
                DemandForecast entity = new DemandForecast();
                entity.setRegion(region);
                entity.setForecastMonth(point.getMonth());
                entity.setDemandValue(point.getDemand());
                entity.setModelName(MODEL_NAME);
                demandForecastMapper.insert(entity);
            } else {
                existing.setDemandValue(point.getDemand());
                demandForecastMapper.updateById(existing);
            }
        }
    }

    private String normalizeRegion(String region) {
        if (region == null || region.trim().isEmpty()) {
            throw new BizException(400, "区域不能为空");
        }
        return region.trim();
    }

    private int normalizeMonths(Integer months) {
        int value = months == null ? DEFAULT_FORECAST_MONTHS : months;
        if (value < MIN_FORECAST_MONTHS) {
            return MIN_FORECAST_MONTHS;
        }
        return Math.min(value, MAX_FORECAST_MONTHS);
    }
}
