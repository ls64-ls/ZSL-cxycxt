package edu.niit.rcyc.ai.service;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import edu.niit.rcyc.ai.common.BizException;
import edu.niit.rcyc.ai.dto.ForecastPoint;
import edu.niit.rcyc.ai.dto.MonthlyStat;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.stereotype.Component;

@Component
public class ForecastCalculator {

    private static final int MIN_POINTS = 3;
    private static final int MIN_MONTHS = 1;
    private static final int MAX_MONTHS = 6;

    public ForecastResult calculate(List<MonthlyStat> stats, int months) {
        if (stats == null || stats.size() < MIN_POINTS) {
            throw new BizException(422, "该区域历史数据不足，无法预测");
        }
        if (months < MIN_MONTHS || months > MAX_MONTHS) {
            throw new BizException(400, "预测月份数需在1-6之间");
        }

        List<MonthlyStat> sorted = new ArrayList<MonthlyStat>(stats);
        Comparator<MonthlyStat> byMonth = Comparator.comparing(MonthlyStat::getMonth);
        sorted.sort(byMonth);

        int size = sorted.size();
        double sumX = 0.0D;
        double sumY = 0.0D;
        double sumXY = 0.0D;
        double sumXX = 0.0D;
        for (int i = 0; i < size; i++) {
            double x = i;
            double y = sorted.get(i).getCount() == null ? 0.0D : sorted.get(i).getCount().doubleValue();
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumXX += x * x;
        }

        double denominator = size * sumXX - sumX * sumX;
        double slope = denominator == 0.0D ? 0.0D : (size * sumXY - sumX * sumY) / denominator;
        double intercept = (sumY - slope * sumX) / size;

        YearMonth lastMonth = parseMonth(sorted.get(size - 1).getMonth());
        List<ForecastPoint> points = new ArrayList<ForecastPoint>();
        for (int step = 1; step <= months; step++) {
            double predicted = slope * (size - 1 + step) + intercept;
            long rounded = Math.round(predicted);
            int demand = (int) Math.max(0L, rounded);
            points.add(new ForecastPoint(lastMonth.plusMonths(step).toString(), demand));
        }
        return new ForecastResult(points, slope);
    }

    private YearMonth parseMonth(String month) {
        if (month == null || month.trim().isEmpty()) {
            throw new BizException(400, "月份格式错误，应为 yyyy-MM");
        }
        try {
            return YearMonth.parse(month.trim());
        } catch (DateTimeParseException e) {
            throw new BizException(400, "月份格式错误，应为 yyyy-MM");
        }
    }

    @Getter
    @AllArgsConstructor
    public static class ForecastResult {

        private final List<ForecastPoint> points;

        private final double slope;
    }
}
