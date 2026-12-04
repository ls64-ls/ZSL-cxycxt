package edu.niit.rcyc.ai.assist;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.ai.llm.LlmProviderRouter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FieldMappingServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final FieldMappingService service = new FieldMappingService(null, objectMapper);

    @Test
    @DisplayName("AC-AI-07 表头与字典值完全一致时为完全匹配 100%")
    void acAi07ExactMatchIsFullConfidence() {
        FieldMappingResponse response = service.map(request(dictionary(), "公司名称"));

        FieldMappingResponse.FieldMappingItem item = response.getItems().get(0);
        assertEquals("公司名称", item.getMappingField());
        assertEquals("companyName", item.getFieldKey());
        assertEquals("公司名称", item.getFieldValue());
        assertEquals("完全匹配", item.getMatchType());
        assertEquals("100%", item.getLevel());
        assertEquals("已映射", item.getStatus());
    }

    @Test
    @DisplayName("AC-AI-07 未知表头标记待映射")
    void acAi07UnknownHeaderMarkedPending() {
        FieldMappingResponse response = service.map(request(dictionary(), "股票代码"));

        FieldMappingResponse.FieldMappingItem item = response.getItems().get(0);
        assertEquals("股票代码", item.getMappingField());
        assertNull(item.getFieldKey());
        assertEquals("待确认", item.getMatchType());
        assertEquals("-", item.getLevel());
        assertEquals("待映射", item.getStatus());
    }

    @Test
    @DisplayName("AC-AI-07 模型返回字典外 fieldKey 时降级为待映射")
    void acAi07OutOfDictionaryFieldKeyDowngraded() {
        LlmProviderRouter router = new LlmProviderRouter(null, null, null) {
            @Override
            public String chat(String systemPrompt, String userContent) {
                return "[{\"mappingField\":\"企业全称\",\"fieldKey\":\"ghostField\"}]";
            }

            @Override
            public String provider() {
                return "openai";
            }

            @Override
            public String modelName() {
                return "stub-model";
            }
        };
        FieldMappingService serviceWithModel = new FieldMappingService(router, objectMapper);

        FieldMappingResponse response = serviceWithModel.map(request(dictionary(), "企业全称"));

        FieldMappingResponse.FieldMappingItem item = response.getItems().get(0);
        assertEquals("企业全称", item.getMappingField());
        assertNull(item.getFieldKey());
        assertNull(item.getFieldValue());
        assertEquals("待确认", item.getMatchType());
        assertEquals("-", item.getLevel());
        assertEquals("待映射", item.getStatus());
        assertTrue(response.getNote().contains("字典"));
    }

    private Map<String, String> dictionary() {
        Map<String, String> fields = new LinkedHashMap<String, String>();
        fields.put("companyName", "公司名称");
        return fields;
    }

    private FieldMappingRequest request(Map<String, String> databaseFields, String... headers) {
        FieldMappingRequest request = new FieldMappingRequest();
        request.setDatabaseFields(databaseFields);
        request.setHeaders(Arrays.asList(headers));
        return request;
    }
}
