package edu.niit.rcyc.data.support;

import java.util.HashMap;
import java.util.Map;

/**
 * 按城市/省份解析长三角区域：江苏/浙江/上海/安徽/其他。
 */
public final class RegionResolver {

    public static final String OTHER = "其他";

    private static final Map<String, String> CITY_REGION = new HashMap<String, String>();

    static {
        put("江苏", "南京", "苏州", "无锡", "常州", "镇江", "扬州", "泰州", "南通", "盐城", "淮安", "宿迁",
                "连云港", "徐州", "昆山", "江阴", "张家港", "常熟", "太仓", "宜兴", "溧阳", "丹阳", "扬中",
                "句容", "高邮", "仪征", "兴化", "泰兴", "靖江", "如皋", "海安", "启东", "溧水", "高淳");
        put("浙江", "杭州", "宁波", "温州", "嘉兴", "湖州", "绍兴", "金华", "衢州", "舟山", "台州", "丽水",
                "义乌", "慈溪", "余姚", "诸暨", "温岭", "瑞安", "乐清", "海宁", "桐乡", "平湖", "永康",
                "东阳", "嵊州", "临海", "江干", "滨江", "萧山", "余杭");
        put("上海", "上海", "浦东", "闵行", "徐汇", "静安", "黄浦", "长宁", "普陀", "虹口", "杨浦", "宝山",
                "嘉定", "松江", "青浦", "奉贤", "金山", "崇明");
        put("安徽", "合肥", "芜湖", "蚌埠", "淮南", "马鞍山", "淮北", "铜陵", "安庆", "黄山", "滁州", "阜阳",
                "宿州", "六安", "亳州", "池州", "宣城", "巢湖", "天长", "桐城", "界首");
    }

    private RegionResolver() {
    }

    private static void put(String region, String... cities) {
        for (String city : cities) {
            CITY_REGION.put(city, region);
        }
    }

    public static String resolve(String location) {
        if (location == null) {
            return OTHER;
        }
        String value = location.trim();
        if (value.isEmpty()) {
            return OTHER;
        }
        for (String province : new String[]{"江苏", "浙江", "上海", "安徽"}) {
            if (value.contains(province)) {
                return province;
            }
        }
        String normalized = value.replace("市", "").replace("省", "");
        String direct = CITY_REGION.get(normalized);
        if (direct != null) {
            return direct;
        }
        for (Map.Entry<String, String> entry : CITY_REGION.entrySet()) {
            if (normalized.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return OTHER;
    }
}
