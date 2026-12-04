package edu.niit.rcyc.ai.assist;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.ai.common.BizException;
import edu.niit.rcyc.ai.llm.LlmProviderRouter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 专业调整建议生成：优先调用大模型，模型不可用或结果不合法时回退统计规则。
 */
// Implements: [AC-AI-08]
@Slf4j
@Service
public class AdjustmentSuggestionService {

    static final String PROVIDER_RULE = "rule";
    static final String MODEL_RULE = "rule-career-v1";

    static final String TYPE_MAJOR = "专业方向";
    static final String TYPE_COURSE = "课程内容";
    static final String TYPE_SKILL = "知识技能点";

    private static final List<String> TYPES = Arrays.asList(TYPE_MAJOR, TYPE_COURSE, TYPE_SKILL);
    private static final Set<String> TYPE_SET = new HashSet<String>(TYPES);
    private static final Set<String> LEVEL_SET = new HashSet<String>(
            Arrays.asList("高优先级", "中优先级", "低优先级"));

    private static final String SYSTEM_PROMPT =
            "你是职业教育课程体系分析师。根据岗位技能需求与现有课程体系，输出专业方向、课程内容、知识技能点三类调整建议。"
                    + "只返回 JSON 数组，不要任何解释，元素包含 recommendedType（专业方向/课程内容/知识技能点）、"
                    + "level（高优先级/中优先级/低优先级）、title、desc、accordingTo（字符串数组，至少 2 条依据）。";

    private final LlmProviderRouter llmProviderRouter;

    private final ObjectMapper objectMapper;

    public AdjustmentSuggestionService(LlmProviderRouter llmProviderRouter, ObjectMapper objectMapper) {
        this.llmProviderRouter = llmProviderRouter;
        this.objectMapper = objectMapper;
    }

    public AdjustmentGenerateResponse generate(AdjustmentGenerateRequest request) {
        if (request == null || request.getJobs() == null || request.getJobs().isEmpty()) {
            throw new BizException(400, "岗位数据不能为空");
        }

        List<AdjustmentGenerateResponse.AdjustmentItem> ruleItems = generateByRules(request);
        if (ruleItems.isEmpty()) {
            throw new BizException(400, "岗位技能数据不足，无法生成调整建议");
        }

        if (llmProviderRouter == null) {
            return fallback(ruleItems, "未配置大模型，使用规则生成调整建议");
        }

        String content;
        try {
            content = llmProviderRouter.chat(SYSTEM_PROMPT, buildUserPrompt(request));
        } catch (Exception e) {
            log.warn("大模型生成调整建议失败，已回退规则: {}", e.getMessage());
            return fallback(ruleItems, "大模型调用失败，已回退规则");
        }
        if (AssistJson.isBlank(content)) {
            return fallback(ruleItems, "无可用大模型配置，使用规则生成调整建议");
        }

        List<AdjustmentGenerateResponse.AdjustmentItem> modelItems;
        try {
            modelItems = parseModelItems(content);
        } catch (Exception e) {
            log.warn("大模型调整建议返回不合法，已回退规则: {}", e.getMessage());
            return fallback(ruleItems, "大模型返回内容不合法，已回退规则");
        }
        if (modelItems.isEmpty()) {
            return fallback(ruleItems, "大模型返回空结果，已回退规则");
        }

        List<AdjustmentGenerateResponse.AdjustmentItem> merged = mergeByType(modelItems, ruleItems);
        String note = merged.size() > modelItems.size() ? "模型结果缺少部分建议类型，已用规则补齐" : "";
        return new AdjustmentGenerateResponse(llmProviderRouter.provider(), llmProviderRouter.modelName(),
                false, note, merged);
    }

    // Implements: [AC-AI-08] 规则回退：按岗位技能频次与课程覆盖情况生成三类建议
    private List<AdjustmentGenerateResponse.AdjustmentItem> generateByRules(AdjustmentGenerateRequest request) {
        List<AdjustmentGenerateRequest.JobItem> jobs = request.getJobs();
        int total = jobs.size();
        Set<String> coverage = collectCoverage(request.getCourseSystem());
        List<String> courseSkillNames = collectCourseSkillNames(request.getCourseSystem());

        Map<String, SkillStat> stats = new LinkedHashMap<String, SkillStat>();
        for (AdjustmentGenerateRequest.JobItem job : jobs) {
            if (job == null) {
                continue;
            }
            Set<String> uniqueSkills = new LinkedHashSet<String>();
            if (job.getSkills() != null) {
                for (String skill : job.getSkills()) {
                    if (!AssistJson.isBlank(skill)) {
                        uniqueSkills.add(skill.trim());
                    }
                }
            }
            if (uniqueSkills.isEmpty() && !AssistJson.isBlank(job.getJd())) {
                String jd = job.getJd().toLowerCase(Locale.ROOT);
                for (String candidate : courseSkillNames) {
                    if (jd.contains(candidate.toLowerCase(Locale.ROOT))) {
                        uniqueSkills.add(candidate);
                    }
                }
            }
            for (String skill : uniqueSkills) {
                String key = normalize(skill);
                SkillStat stat = stats.get(key);
                if (stat == null) {
                    stat = new SkillStat(key, skill);
                    stats.put(key, stat);
                }
                stat.count++;
            }
        }

        List<SkillStat> sorted = new ArrayList<SkillStat>(stats.values());
        sorted.sort(new Comparator<SkillStat>() {
            @Override
            public int compare(SkillStat left, SkillStat right) {
                if (left.count != right.count) {
                    return Integer.compare(right.count, left.count);
                }
                return left.display.compareTo(right.display);
            }
        });

        List<SkillStat> uncovered = new ArrayList<SkillStat>();
        for (SkillStat stat : sorted) {
            if (!coverage.contains(stat.key)) {
                uncovered.add(stat);
            }
        }

        List<AdjustmentGenerateResponse.AdjustmentItem> items =
                new ArrayList<AdjustmentGenerateResponse.AdjustmentItem>();
        for (SkillStat stat : limit(sorted, 2)) {
            items.add(directionItem(stat, total, coverage.contains(stat.key)));
        }
        for (SkillStat stat : limit(uncovered, 4)) {
            items.add(courseItem(stat, total));
        }
        for (SkillStat stat : limit(uncovered, 3)) {
            items.add(skillPointItem(stat, total));
        }
        return items;
    }

    private AdjustmentGenerateResponse.AdjustmentItem directionItem(SkillStat stat, int total, boolean covered) {
        String action = covered ? "强化" : "新增";
        String coverageNote = covered ? "现有课程体系已覆盖" : "现有课程体系未覆盖";
        String desc = "岗位样本中「" + stat.display + "」出现 " + stat.count + " 次，占比 "
                + percent(stat.count, total) + "，建议" + (covered ? "强化现有专业方向" : "增设对应专业方向");
        return new AdjustmentGenerateResponse.AdjustmentItem(TYPE_MAJOR, level(stat.count, total),
                action + "「" + stat.display + "」方向", desc, evidence(stat, total, coverageNote));
    }

    private AdjustmentGenerateResponse.AdjustmentItem courseItem(SkillStat stat, int total) {
        String desc = "「" + stat.display + "」在岗位需求中出现 " + stat.count + " 次，占比 "
                + percent(stat.count, total) + "，现有课程体系未覆盖，建议补充对应课程内容";
        return new AdjustmentGenerateResponse.AdjustmentItem(TYPE_COURSE, level(stat.count, total),
                "在课程体系中补充「" + stat.display + "」", desc,
                evidence(stat, total, "现有课程体系未覆盖"));
    }

    private AdjustmentGenerateResponse.AdjustmentItem skillPointItem(SkillStat stat, int total) {
        String desc = "「" + stat.display + "」在岗位需求中出现 " + stat.count + " 次，占比 "
                + percent(stat.count, total) + "，现有课程体系未覆盖，建议沉淀为知识技能点";
        return new AdjustmentGenerateResponse.AdjustmentItem(TYPE_SKILL, level(stat.count, total),
                "新增知识技能点「" + stat.display + "」", desc,
                evidence(stat, total, "现有课程体系未覆盖"));
    }

    private List<String> evidence(SkillStat stat, int total, String coverageNote) {
        return Arrays.asList("覆盖岗位数：" + stat.count + "/" + total,
                "岗位占比：" + percent(stat.count, total), coverageNote);
    }

    private Set<String> collectCoverage(AdjustmentGenerateRequest.CourseSystem courseSystem) {
        Set<String> coverage = new HashSet<String>();
        if (courseSystem == null || courseSystem.getCourses() == null) {
            return coverage;
        }
        for (AdjustmentGenerateRequest.CourseItem course : courseSystem.getCourses()) {
            if (course == null || course.getSkillPoints() == null) {
                continue;
            }
            for (AdjustmentGenerateRequest.SkillPoint skillPoint : course.getSkillPoints()) {
                if (skillPoint == null) {
                    continue;
                }
                if (!AssistJson.isBlank(skillPoint.getSpName())) {
                    coverage.add(normalize(skillPoint.getSpName()));
                }
                if (skillPoint.getSkills() != null) {
                    for (String skill : skillPoint.getSkills()) {
                        if (!AssistJson.isBlank(skill)) {
                            coverage.add(normalize(skill));
                        }
                    }
                }
            }
        }
        return coverage;
    }

    private List<String> collectCourseSkillNames(AdjustmentGenerateRequest.CourseSystem courseSystem) {
        Set<String> names = new LinkedHashSet<String>();
        if (courseSystem == null || courseSystem.getCourses() == null) {
            return new ArrayList<String>(names);
        }
        for (AdjustmentGenerateRequest.CourseItem course : courseSystem.getCourses()) {
            if (course == null || course.getSkillPoints() == null) {
                continue;
            }
            for (AdjustmentGenerateRequest.SkillPoint skillPoint : course.getSkillPoints()) {
                if (skillPoint == null) {
                    continue;
                }
                if (!AssistJson.isBlank(skillPoint.getSpName())) {
                    names.add(skillPoint.getSpName().trim());
                }
                if (skillPoint.getSkills() != null) {
                    for (String skill : skillPoint.getSkills()) {
                        if (!AssistJson.isBlank(skill)) {
                            names.add(skill.trim());
                        }
                    }
                }
            }
        }
        return new ArrayList<String>(names);
    }

    private List<AdjustmentGenerateResponse.AdjustmentItem> parseModelItems(String content) {
        JsonNode root;
        try {
            root = objectMapper.readTree(AssistJson.stripCodeFence(content));
        } catch (Exception e) {
            throw new BizException(502, "大模型返回格式错误");
        }
        if (root == null || !root.isArray()) {
            throw new BizException(502, "大模型返回格式错误");
        }
        List<AdjustmentGenerateResponse.AdjustmentItem> items =
                new ArrayList<AdjustmentGenerateResponse.AdjustmentItem>();
        for (JsonNode node : root) {
            String recommendedType = text(node, "recommendedType");
            String level = text(node, "level");
            String title = text(node, "title");
            if (!TYPE_SET.contains(recommendedType) || !LEVEL_SET.contains(level) || AssistJson.isBlank(title)) {
                throw new BizException(502, "大模型返回格式错误");
            }
            JsonNode accordingNode = node.path("accordingTo");
            if (!accordingNode.isArray() || accordingNode.size() == 0) {
                throw new BizException(502, "大模型返回格式错误");
            }
            List<String> accordingTo = new ArrayList<String>();
            for (JsonNode evidence : accordingNode) {
                if (!AssistJson.isBlank(evidence.asText())) {
                    accordingTo.add(evidence.asText().trim());
                }
            }
            if (accordingTo.isEmpty()) {
                throw new BizException(502, "大模型返回格式错误");
            }
            items.add(new AdjustmentGenerateResponse.AdjustmentItem(recommendedType, level, title.trim(),
                    text(node, "desc"), accordingTo));
        }
        return items;
    }

    private List<AdjustmentGenerateResponse.AdjustmentItem> mergeByType(
            List<AdjustmentGenerateResponse.AdjustmentItem> modelItems,
            List<AdjustmentGenerateResponse.AdjustmentItem> ruleItems) {
        List<AdjustmentGenerateResponse.AdjustmentItem> merged =
                new ArrayList<AdjustmentGenerateResponse.AdjustmentItem>();
        for (String type : TYPES) {
            List<AdjustmentGenerateResponse.AdjustmentItem> modelOfType = filterByType(modelItems, type);
            if (modelOfType.isEmpty()) {
                merged.addAll(filterByType(ruleItems, type));
            } else {
                merged.addAll(modelOfType);
            }
        }
        return merged;
    }

    private List<AdjustmentGenerateResponse.AdjustmentItem> filterByType(
            List<AdjustmentGenerateResponse.AdjustmentItem> items, String type) {
        List<AdjustmentGenerateResponse.AdjustmentItem> filtered =
                new ArrayList<AdjustmentGenerateResponse.AdjustmentItem>();
        for (AdjustmentGenerateResponse.AdjustmentItem item : items) {
            if (type.equals(item.getRecommendedType())) {
                filtered.add(item);
            }
        }
        return filtered;
    }

    private String buildUserPrompt(AdjustmentGenerateRequest request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (Exception e) {
            throw new BizException(502, "构造大模型请求失败");
        }
    }

    private AdjustmentGenerateResponse fallback(
            List<AdjustmentGenerateResponse.AdjustmentItem> items, String note) {
        return new AdjustmentGenerateResponse(PROVIDER_RULE, MODEL_RULE, true, note, items);
    }

    private static List<SkillStat> limit(List<SkillStat> source, int max) {
        if (source.size() <= max) {
            return source;
        }
        return source.subList(0, max);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String percent(int count, int total) {
        double ratio = total == 0 ? 0.0D : count * 100.0D / total;
        return String.format(Locale.ROOT, "%.0f%%", ratio);
    }

    private static String level(int count, int total) {
        double ratio = total == 0 ? 0.0D : (double) count / total;
        if (ratio >= 0.5D) {
            return "高优先级";
        }
        if (ratio >= 0.25D) {
            return "中优先级";
        }
        return "低优先级";
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        return value.asText();
    }

    private static class SkillStat {

        private final String key;

        private final String display;

        private int count;

        SkillStat(String key, String display) {
            this.key = key;
            this.display = display;
        }
    }
}
