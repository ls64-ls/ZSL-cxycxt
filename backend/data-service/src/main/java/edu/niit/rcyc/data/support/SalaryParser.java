package edu.niit.rcyc.data.support;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 薪资解析：输出月薪 K 值（保留整数），面议返回 null。
 * 支持 15K-25K、15-25K、1.5-2.5万/月、10000-15000元/月、20万/年、￥30-60k 等。
 */
public final class SalaryParser {

    private static final Pattern NUMBER = Pattern.compile("\\d+(?:\\.\\d+)?");

    private SalaryParser() {
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SalaryRange {

        private Integer min;

        private Integer max;
    }

    public static SalaryRange parse(String text) {
        if (text == null) {
            return new SalaryRange(null, null);
        }
        String value = text.trim();
        if (value.isEmpty() || value.contains("面议")) {
            return new SalaryRange(null, null);
        }
        String normalized = value.replace("￥", "").replace("¥", "").replace("$", "")
                .replace("～", "-").replace("~", "-").replace("—", "-").replace("－", "-")
                .replace(" ", "").replace(",", "").replace("（", "(").replace("）", ")");

        boolean annual = normalized.contains("年") && !normalized.contains("月");
        double multiplier = 1.0D;
        if (normalized.contains("万")) {
            multiplier = 10.0D;
        } else if (normalized.contains("元")) {
            multiplier = 0.001D;
        }
        if (annual) {
            multiplier = multiplier / 12.0D;
        }

        Matcher matcher = NUMBER.matcher(normalized);
        Integer min = null;
        Integer max = null;
        if (matcher.find()) {
            min = toK(matcher.group(), multiplier);
        }
        if (matcher.find()) {
            max = toK(matcher.group(), multiplier);
        }
        if (max == null) {
            max = min;
        }
        return new SalaryRange(min, max);
    }

    private static Integer toK(String number, double multiplier) {
        double monthlyK = Double.parseDouble(number) * multiplier;
        long rounded = Math.round(monthlyK);
        return Integer.valueOf((int) rounded);
    }
}
