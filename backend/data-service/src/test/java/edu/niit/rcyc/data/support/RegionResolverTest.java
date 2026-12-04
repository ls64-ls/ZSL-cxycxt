package edu.niit.rcyc.data.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("区域解析 RegionResolver")
class RegionResolverTest {

    @Test
    @DisplayName("AC-DATA-02 南京归为江苏")
    void nanjingToJiangsu() {
        assertEquals("江苏", RegionResolver.resolve("南京"));
    }

    @Test
    @DisplayName("AC-DATA-02 杭州归为浙江")
    void hangzhouToZhejiang() {
        assertEquals("浙江", RegionResolver.resolve("杭州"));
    }

    @Test
    @DisplayName("AC-DATA-02 上海归为上海")
    void shanghaiToShanghai() {
        assertEquals("上海", RegionResolver.resolve("上海"));
    }

    @Test
    @DisplayName("AC-DATA-02 合肥归为安徽")
    void hefeiToAnhui() {
        assertEquals("安徽", RegionResolver.resolve("合肥"));
    }

    @Test
    @DisplayName("AC-DATA-02 北京归为其他")
    void beijingToOther() {
        assertEquals("其他", RegionResolver.resolve("北京"));
    }
}
