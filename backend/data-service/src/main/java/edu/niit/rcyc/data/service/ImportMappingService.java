package edu.niit.rcyc.data.service;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.alibaba.excel.exception.ExcelAnalysisStopException;
import edu.niit.rcyc.data.client.AiServiceClient;
import edu.niit.rcyc.data.common.ApiResponse;
import edu.niit.rcyc.data.common.BizException;
import edu.niit.rcyc.data.dto.AiFieldMappingRequest;
import edu.niit.rcyc.data.dto.AiFieldMappingResponse;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 导入表头映射预览：读取文件首行表头，优先调用 ai-service 做语义映射，
 * 服务不可用时按本地精确/别名规则回退，并显式标注来源。
 */
// Implements: [REQ-46] [AC-AI-07]
@Service
@RequiredArgsConstructor
public class ImportMappingService {

    private static final Logger log = LoggerFactory.getLogger(ImportMappingService.class);

    private static final int MAX_HEADERS = 100;

    /** 系统导入模板标准字段：key 为导入行字段名，value 为模板中文列名。 */
    private static final Map<String, String> STANDARD_FIELDS = new LinkedHashMap<String, String>();

    static {
        STANDARD_FIELDS.put("companyName", "公司名称");
        STANDARD_FIELDS.put("companyIntro", "公司简介");
        STANDARD_FIELDS.put("companyScale", "公司规模");
        STANDARD_FIELDS.put("companyAddress", "公司地址");
        STANDARD_FIELDS.put("industry", "行业");
        STANDARD_FIELDS.put("workLocation", "工作地点");
        STANDARD_FIELDS.put("jobTitle", "岗位");
        STANDARD_FIELDS.put("jobStatus", "职位状态");
        STANDARD_FIELDS.put("description", "职位描述");
        STANDARD_FIELDS.put("salary", "待遇");
        STANDARD_FIELDS.put("experience", "经验");
        STANDARD_FIELDS.put("education", "学历");
        STANDARD_FIELDS.put("publishTime", "发布时间");
        STANDARD_FIELDS.put("collectedTime", "采集时间");
        STANDARD_FIELDS.put("dateText", "日期");
    }

    /** 本地别名规则：表头包含关键字即映射到对应字段。 */
    private static final Map<String, String> HEADER_ALIASES = new LinkedHashMap<String, String>();

    static {
        HEADER_ALIASES.put("企业名称", "companyName");
        HEADER_ALIASES.put("公司名称", "companyName");
        HEADER_ALIASES.put("企业简介", "companyIntro");
        HEADER_ALIASES.put("公司简介", "companyIntro");
        HEADER_ALIASES.put("公司规模", "companyScale");
        HEADER_ALIASES.put("企业规模", "companyScale");
        HEADER_ALIASES.put("公司地址", "companyAddress");
        HEADER_ALIASES.put("工作地址", "workLocation");
        HEADER_ALIASES.put("所在省份", "workLocation");
        HEADER_ALIASES.put("所在城市", "workLocation");
        HEADER_ALIASES.put("所在区域", "workLocation");
        HEADER_ALIASES.put("工作地点", "workLocation");
        HEADER_ALIASES.put("岗位名称", "jobTitle");
        HEADER_ALIASES.put("岗位描述", "description");
        HEADER_ALIASES.put("职位描述", "description");
        HEADER_ALIASES.put("岗位职责", "description");
        HEADER_ALIASES.put("薪资范围", "salary");
        HEADER_ALIASES.put("薪资", "salary");
        HEADER_ALIASES.put("待遇", "salary");
        HEADER_ALIASES.put("工作年限", "experience");
        HEADER_ALIASES.put("经验", "experience");
        HEADER_ALIASES.put("学历要求", "education");
        HEADER_ALIASES.put("学历", "education");
        HEADER_ALIASES.put("发布日期", "publishTime");
        HEADER_ALIASES.put("发布时间", "publishTime");
    }

    private final AiServiceClient aiServiceClient;

    public AiFieldMappingResponse preview(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "上传文件为空");
        }
        List<String> headers = readHeaders(file);
        if (headers.isEmpty()) {
            throw new BizException(422, "未读取到文件表头，请检查文件格式");
        }
        try {
            AiFieldMappingRequest request = new AiFieldMappingRequest(STANDARD_FIELDS, headers);
            ApiResponse<AiFieldMappingResponse> response = aiServiceClient.mapImportFields(request);
            if (response == null || response.getData() == null) {
                throw new IllegalStateException("ai-service 未返回字段映射结果");
            }
            return normalize(headers, response.getData());
        } catch (RuntimeException ex) {
            log.warn("调用 ai-service 字段映射失败，回退本地规则: {}", ex.getMessage());
            return localFallback(headers, "ai-service 不可用，已按本地精确/别名规则回退");
        }
    }

    private List<String> readHeaders(MultipartFile file) {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String lower = name.toLowerCase(Locale.ROOT);
        try {
            if (lower.endsWith(".csv")) {
                return readCsvHeaders(file);
            }
            return readExcelHeaders(file);
        } catch (IOException ex) {
            throw new BizException(422, "读取文件表头失败: " + ex.getMessage(), ex);
        }
    }

    private List<String> readExcelHeaders(MultipartFile file) {
        final List<String> headers = new ArrayList<String>();
        try (InputStream input = file.getInputStream()) {
            EasyExcel.read(input, new AnalysisEventListener<Map<Integer, String>>() {
                @Override
                public void invoke(Map<Integer, String> data, AnalysisContext context) {
                    for (Map.Entry<Integer, String> entry : data.entrySet()) {
                        String value = entry.getValue() == null ? "" : entry.getValue().trim();
                        if (!value.isEmpty()) {
                            headers.add(value);
                        }
                    }
                    throw new ExcelAnalysisStopException();
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                    // 只读取首行表头，无需后续处理
                }
            }).headRowNumber(0).sheet().doRead();
        } catch (IOException ex) {
            throw new BizException(422, "读取 Excel 表头失败: " + ex.getMessage(), ex);
        } catch (ExcelAnalysisStopException ex) {
            // 首行读取完成后的正常中断
        }
        return limited(headers);
    }

    private List<String> readCsvHeaders(MultipartFile file) throws IOException {
        List<String> headers = new ArrayList<String>();
        try (Reader reader = openUtf8WithoutBom(file.getInputStream());
             CSVParser parser = new CSVParser(reader, CSVFormat.DEFAULT)) {
            java.util.Iterator<CSVRecord> iterator = parser.iterator();
            CSVRecord first = iterator.hasNext() ? iterator.next() : null;
            if (first != null) {
                for (String value : first) {
                    String trimmed = value == null ? "" : value.trim();
                    if (!trimmed.isEmpty()) {
                        headers.add(trimmed);
                    }
                }
            }
        }
        return limited(headers);
    }

    private Reader openUtf8WithoutBom(InputStream input) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
        reader.mark(1);
        if (reader.read() != 0xFEFF) {
            reader.reset();
        }
        return reader;
    }

    private List<String> limited(List<String> headers) {
        if (headers.size() > MAX_HEADERS) {
            return new ArrayList<String>(headers.subList(0, MAX_HEADERS));
        }
        return headers;
    }

    /** 保证每个表头一条结果，并拒绝字典外字段编码。 */
    private AiFieldMappingResponse normalize(List<String> headers, AiFieldMappingResponse raw) {
        Map<String, AiFieldMappingResponse.Item> byHeader = new LinkedHashMap<String, AiFieldMappingResponse.Item>();
        if (raw.getItems() != null) {
            for (AiFieldMappingResponse.Item item : raw.getItems()) {
                if (item != null && item.getMappingField() != null) {
                    byHeader.put(item.getMappingField().trim(), item);
                }
            }
        }
        List<AiFieldMappingResponse.Item> items = new ArrayList<AiFieldMappingResponse.Item>();
        for (String header : headers) {
            AiFieldMappingResponse.Item item = byHeader.get(header);
            if (item == null) {
                item = localItem(header);
            } else if (item.getFieldKey() != null && !STANDARD_FIELDS.containsKey(item.getFieldKey())) {
                log.warn("ai-service 返回字典外字段编码，已降级为待映射: header={}, key={}", header, item.getFieldKey());
                item = pendingItem(header);
            }
            items.add(item);
        }
        AiFieldMappingResponse result = new AiFieldMappingResponse(raw.getProvider(), raw.getModel(),
                raw.isFallback(), raw.getNote(), items);
        return result;
    }

    private AiFieldMappingResponse localFallback(List<String> headers, String note) {
        List<AiFieldMappingResponse.Item> items = new ArrayList<AiFieldMappingResponse.Item>();
        for (String header : headers) {
            items.add(localItem(header));
        }
        return new AiFieldMappingResponse("rule", "rule-alias-v1", true, note, items);
    }

    private AiFieldMappingResponse.Item localItem(String header) {
        String exactKey = exactKey(header);
        if (exactKey != null) {
            return mappedItem(header, exactKey, "完全匹配", "100%");
        }
        String aliasKey = aliasKey(header);
        if (aliasKey != null) {
            return mappedItem(header, aliasKey, "AI 语义匹配", "80%");
        }
        return pendingItem(header);
    }

    private String exactKey(String header) {
        for (Map.Entry<String, String> entry : STANDARD_FIELDS.entrySet()) {
            if (entry.getValue().equals(header)) {
                return entry.getKey();
            }
        }
        return null;
    }

    private String aliasKey(String header) {
        for (Map.Entry<String, String> entry : HEADER_ALIASES.entrySet()) {
            if (header.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private AiFieldMappingResponse.Item mappedItem(String header, String key, String matchType, String level) {
        return new AiFieldMappingResponse.Item(header, key, STANDARD_FIELDS.get(key), matchType, level, "已映射");
    }

    private AiFieldMappingResponse.Item pendingItem(String header) {
        return new AiFieldMappingResponse.Item(header, null, null, "待确认", "-", "待映射");
    }
}
