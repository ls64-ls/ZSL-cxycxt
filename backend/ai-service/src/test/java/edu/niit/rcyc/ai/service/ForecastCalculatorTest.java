package edu.niit.rcyc.ai.service;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import edu.niit.rcyc.ai.common.BizException;
import edu.niit.rcyc.ai.dto.ForecastPoint;
import edu.niit.rcyc.ai.dto.MonthlyStat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForecastCalculatorTest {

    private final ForecastCalculator calculator = new ForecastCalculator();

    @Test
    @DisplayName("AC-AI-02 递增序列预测结果递增")
    void acAi02IncreasingHistoryProducesIncreasingForecast() {
        List<MonthlyStat> stats = series(100, 120, 140, 160);

        ForecastCalculator.ForecastResult result = calculator.calculate(stats, 3);

        List<ForecastPoint> points = result.getPoints();
        assertEquals(3, points.size());
        assertEquals("2024-05", points.get(0).getMonth());
        assertTrue(points.get(0).getDemand() < points.get(1).getDemand());
        assertTrue(points.get(1).getDemand() < points.get(2).getDemand());
        assertTrue(result.getSlope() > 0.0D);
    }

    @Test
    @DisplayName("AC-AI-02 平稳序列预测结果稳定")
    void acAi02FlatHistoryProducesStableForecast() {
        List<MonthlyStat> stats = series(100, 100, 100, 100);

        ForecastCalculator.ForecastResult result = calculator.calculate(stats, 3);

        List<ForecastPoint> points = result.getPoints();
        assertEquals(3, points.size());
        for (ForecastPoint point : points) {
            assertEquals(100, point.getDemand().intValue());
        }
        assertEquals(0.0D, result.getSlope(), 0.000001D);
    }

    @Test
    @DisplayName("AC-AI-02 历史数据少于3个抛业务异常")
    void acAi02InsufficientHistoryThrows() {
        BizException exception = assertThrows(BizException.class,
                () -> calculator.calculate(series(10, 20), 3));
        assertEquals(422, exception.getCode());
        assertEquals("该区域历史数据不足，无法预测", exception.getMessage());

        assertThrows(BizException.class, () -> calculator.calculate(Collections.<MonthlyStat>emptyList(), 3));
        assertThrows(BizException.class, () -> calculator.calculate(null, 3));
    }

    private List<MonthlyStat> series(int... counts) {
        List<MonthlyStat> stats = new ArrayList<MonthlyStat>();
        YearMonth start = YearMonth.of(2024, 1);
        for (int i = 0; i < counts.length; i++) {
            stats.add(new MonthlyStat(start.plusMonths(i).toString(), counts[i]));
        }
        return stats;
    }
}
