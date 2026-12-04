package edu.niit.rcyc.data.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@DisplayName("薪资解析 SalaryParser")
class SalaryParserTest {

    @Test
    @DisplayName("AC-DATA-01 支持 15K-25K")
    void parseKRange() {
        SalaryParser.SalaryRange range = SalaryParser.parse("15K-25K");
        assertEquals(Integer.valueOf(15), range.getMin());
        assertEquals(Integer.valueOf(25), range.getMax());
    }

    @Test
    @DisplayName("AC-DATA-01 支持 15-25K")
    void parseRangeWithSingleUnit() {
        SalaryParser.SalaryRange range = SalaryParser.parse("15-25K");
        assertEquals(Integer.valueOf(15), range.getMin());
        assertEquals(Integer.valueOf(25), range.getMax());
    }

    @Test
    @DisplayName("AC-DATA-01 支持 1.5-2.5万/月")
    void parseWanPerMonth() {
        SalaryParser.SalaryRange range = SalaryParser.parse("1.5-2.5万/月");
        assertEquals(Integer.valueOf(15), range.getMin());
        assertEquals(Integer.valueOf(25), range.getMax());
    }

    @Test
    @DisplayName("AC-DATA-01 支持 10000-15000元/月")
    void parseYuanPerMonth() {
        SalaryParser.SalaryRange range = SalaryParser.parse("10000-15000元/月");
        assertEquals(Integer.valueOf(10), range.getMin());
        assertEquals(Integer.valueOf(15), range.getMax());
    }

    @Test
    @DisplayName("AC-DATA-01 支持 20万/年（换算月薪K）")
    void parseAnnualSalary() {
        SalaryParser.SalaryRange range = SalaryParser.parse("20万/年");
        assertEquals(Integer.valueOf(17), range.getMin());
        assertEquals(Integer.valueOf(17), range.getMax());
    }

    @Test
    @DisplayName("AC-DATA-01 支持 ￥30-60k")
    void parseSampleFormat() {
        SalaryParser.SalaryRange range = SalaryParser.parse("￥30-60k");
        assertEquals(Integer.valueOf(30), range.getMin());
        assertEquals(Integer.valueOf(60), range.getMax());
    }

    @Test
    @DisplayName("AC-DATA-01 面议返回空薪资")
    void parseNegotiable() {
        SalaryParser.SalaryRange range = SalaryParser.parse("面议");
        assertNull(range.getMin());
        assertNull(range.getMax());
    }
}
