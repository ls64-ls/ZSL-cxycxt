package edu.niit.rcyc.curriculum.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.curriculum.client.AiServiceClient;
import edu.niit.rcyc.curriculum.client.DataServiceClient;
import edu.niit.rcyc.curriculum.common.ApiResponse;
import edu.niit.rcyc.curriculum.common.BizException;
import edu.niit.rcyc.curriculum.dto.AdjustmentItemView;
import edu.niit.rcyc.curriculum.dto.AdjustmentMetric;
import edu.niit.rcyc.curriculum.dto.AdjustmentPlanView;
import edu.niit.rcyc.curriculum.dto.AdjustmentProgressStep;
import edu.niit.rcyc.curriculum.dto.AiAdjustmentRequest;
import edu.niit.rcyc.curriculum.dto.AiAdjustmentResponse;
import edu.niit.rcyc.curriculum.dto.DataDashboardInsight;
import edu.niit.rcyc.curriculum.dto.DataJobStats;
import edu.niit.rcyc.curriculum.dto.DataNameCount;
import edu.niit.rcyc.curriculum.dto.DataSkillHeat;
import edu.niit.rcyc.curriculum.entity.AdjustmentPlanItem;
import edu.niit.rcyc.curriculum.entity.Course;
import edu.niit.rcyc.curriculum.entity.CourseKnowledgePoint;
import edu.niit.rcyc.curriculum.entity.KnowledgePoint;
import edu.niit.rcyc.curriculum.mapper.AdjustmentPlanItemMapper;
import edu.niit.rcyc.curriculum.mapper.CourseKnowledgePointMapper;
import edu.niit.rcyc.curriculum.mapper.CourseMapper;
import edu.niit.rcyc.curriculum.mapper.KnowledgePointMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;

@Slf4j
@Service
public class AdjustmentPlanService {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_ADOPTED = "ADOPTED";

    private static final String CATEGORY_DIRECTION = "DIRECTION";
    private static final String CATEGORY_COURSE = "COURSE";
    private static final String CATEGORY_SKILL = "SKILL";

    private static final String PRIORITY_HIGH = "HIGH";
    private static final String PRIORITY_MEDIUM = "MEDIUM";
    private static final String PRIORITY_LOW = "LOW";

    private static final int SKILL_HEAT_LIMIT = 30;

    private static final String OWNER_UNIT = "软件工程学院";

    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter MINUTE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AdjustmentPlanItemMapper planItemMapper;

    private final DataServiceClient dataServiceClient;

    private final AiServiceClient aiServiceClient;

    private final AuditService auditService;

    private final ObjectMapper objectMapper;

    private final CourseMapper courseMapper;

    private final KnowledgePointMapper knowledgePointMapper;

    private final CourseKnowledgePointMapper courseKnowledgePointMapper;

    public AdjustmentPlanService(AdjustmentPlanItemMapper planItemMapper,
                                 DataServiceClient dataServiceClient,
                                 AiServiceClient aiServiceClient,
                                 AuditService auditService,
                                 ObjectMapper objectMapper,
                                 CourseMapper courseMapper,
                                 KnowledgePointMapper knowledgePointMapper,
                                 CourseKnowledgePointMapper courseKnowledgePointMapper) {
        this.planItemMapper = planItemMapper;
        this.dataServiceClient = dataServiceClient;
        this.aiServiceClient = aiServiceClient;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.courseMapper = courseMapper;
        this.knowledgePointMapper = knowledgePointMapper;
        this.courseKnowledgePointMapper = courseKnowledgePointMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public AdjustmentPlanView getPlan(boolean regenerate) {
        DataJobStats stats = loadStats();
        List<DataSkillHeat> heat = loadSkillHeat();

        int planYear = LocalDate.now().getYear() + 1;
        LocalDate cycleStart = LocalDate.of(planYear - 1, 10, 1);
        LocalDate cycleEnd = LocalDate.of(planYear - 1, 12, 15);
        String dataVersion = (planYear - 1) + " Q" + currentQuarter() + " 产业分析";

        List<AdjustmentPlanItem> saved = listByPlanYear(planYear);
        if (regenerate || saved.isEmpty()) {
            if (regenerate) {
                // 重新生成时仅替换未采纳建议，保留已采纳的人工决策
                planItemMapper.delete(new LambdaQueryWrapper<AdjustmentPlanItem>()
                        .eq(AdjustmentPlanItem::getPlanYear, planYear)
                        .eq(AdjustmentPlanItem::getStatus, STATUS_PENDING));
            }
            List<GeneratedItem> generated = generateItems(stats, heat, planYear);
            LocalDateTime now = LocalDateTime.now();
            for (GeneratedItem item : generated) {
                upsert(item, planYear, now);
            }
            saved = listByPlanYear(planYear);
        }

        AdjustmentPlanView view = new AdjustmentPlanView();
        view.setPlanYear(planYear);
        view.setCycleStart(DAY_FORMATTER.format(cycleStart));
        view.setCycleEnd(DAY_FORMATTER.format(cycleEnd));
        view.setStage("院内评审");
        view.setDataVersion(dataVersion);
        view.setSampleJobCount(stats.getTotalCount());
        view.setSampleCompanyCount(stats.getCompanyCount());
        view.setSalaryAvg(stats.getSalaryAvg());
        view.setSkillSampleCount(heat.size());
        view.setTotalCount(saved.size());

        int adopted = 0;
        List<AdjustmentItemView> items = new ArrayList<AdjustmentItemView>();
        LocalDateTime latestGeneratedAt = null;
        for (AdjustmentPlanItem item : saved) {
            if (STATUS_ADOPTED.equals(item.getStatus())) {
                adopted++;
            }
            if (item.getGeneratedAt() != null) {
                if (latestGeneratedAt == null || item.getGeneratedAt().isAfter(latestGeneratedAt)) {
                    latestGeneratedAt = item.getGeneratedAt();
                }
            }
            items.add(toView(item));
        }
        view.setAdoptedCount(adopted);
        view.setItems(items);

        String generatedAtText = MINUTE_FORMATTER.format(
                latestGeneratedAt == null ? LocalDateTime.now() : latestGeneratedAt);
        view.setGeneratedAt(generatedAtText);
        view.setProgress(buildProgress(generatedAtText, dataVersion, saved.size(), adopted));
        return view;
    }

    public AdjustmentItemView getItem(Long id) {
        return toView(getById(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public AdjustmentItemView adopt(Long id, Long userId, String username, String ip) {
        AdjustmentPlanItem current = getById(id);
        if (STATUS_ADOPTED.equals(current.getStatus())) {
            throw new BizException(409, "该建议已采纳，请刷新后查看");
        }
        LocalDateTime adoptedAt = LocalDateTime.now();
        int rows = planItemMapper.update(null, new LambdaUpdateWrapper<AdjustmentPlanItem>()
                .eq(AdjustmentPlanItem::getId, id)
                .eq(AdjustmentPlanItem::getStatus, STATUS_PENDING)
                .set(AdjustmentPlanItem::getStatus, STATUS_ADOPTED)
                .set(AdjustmentPlanItem::getAdoptedBy, username)
                .set(AdjustmentPlanItem::getAdoptedAt, adoptedAt));
        if (rows == 0) {
            throw new BizException(409, "建议状态已变化，请刷新后重试");
        }
        auditService.record(userId, username, "ADJUSTMENT_ADOPT", "adjustment-plan:" + id,
                "SUCCESS", ip, "采纳专业调整建议: " + current.getSuggestionNo() + " " + current.getTitle());
        return toView(getById(id));
    }

    private DataJobStats loadStats() {
        try {
            ApiResponse<DataJobStats> response = dataServiceClient.jobStats();
            if (response == null || response.getData() == null) {
                throw new BizException(502, "数据服务未返回岗位统计，无法生成调整建议");
            }
            if (response.getData().getTopJobs() == null) {
                response.getData().setTopJobs(Collections.<DataNameCount>emptyList());
            }
            return response.getData();
        } catch (BizException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.error("读取 data-service 岗位统计失败", ex);
            throw new BizException(502, "数据服务不可用，无法生成调整建议");
        }
    }

    private List<DataSkillHeat> loadSkillHeat() {
        try {
            ApiResponse<List<DataSkillHeat>> response = dataServiceClient.skillHeat(SKILL_HEAT_LIMIT);
            if (response == null || response.getData() == null) {
                throw new BizException(502, "数据服务未返回技能热度，无法生成调整建议");
            }
            return response.getData();
        } catch (BizException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.error("读取 data-service 技能热度失败", ex);
            throw new BizException(502, "数据服务不可用，无法生成调整建议");
        }
    }

    /**
     * 优先使用 ai-service 生成建议；模型或服务不可用时回退现有规则。
     */
    // Implements: [REQ-47] [AC-AI-08]
    private List<GeneratedItem> generateItems(DataJobStats stats, List<DataSkillHeat> heat, int planYear) {
        List<GeneratedItem> aiItems = tryAiItems(planYear);
        if (!aiItems.isEmpty()) {
            log.info("调整建议由 ai-service 生成，共 {} 条", aiItems.size());
            return aiItems;
        }
        List<GeneratedItem> generated = new ArrayList<GeneratedItem>();
        appendDirectionItems(generated, stats, planYear);
        appendCourseItems(generated, heat, stats.getTotalCount(), planYear);
        appendSkillItems(generated, heat, stats.getTotalCount(), planYear);
        return generated;
    }

    private List<GeneratedItem> tryAiItems(int planYear) {
        try {
            DataDashboardInsight insight = loadInsight();
            if (insight == null || insight.getTopJobDetails() == null || insight.getTopJobDetails().isEmpty()) {
                return Collections.emptyList();
            }
            AiAdjustmentRequest request = new AiAdjustmentRequest();
            request.setRecommendedTypes(Arrays.asList("专业方向", "课程内容", "知识技能点"));
            request.setNotes("基于真实岗位样本与现有课程体系生成，需院内评审");
            List<AiAdjustmentRequest.JobItem> jobs = new ArrayList<AiAdjustmentRequest.JobItem>();
            for (int i = 0; i < insight.getTopJobDetails().size(); i++) {
                DataDashboardInsight.TopJobDetail detail = insight.getTopJobDetails().get(i);
                AiAdjustmentRequest.JobItem job = new AiAdjustmentRequest.JobItem();
                job.setJobId(String.valueOf(i + 1));
                job.setJobName(detail.getName());
                job.setSkills(splitSkills(detail.getCoreSkills()));
                jobs.add(job);
            }
            request.setJobs(jobs);
            request.setCourseSystem(buildCourseSystem());

            ApiResponse<AiAdjustmentResponse> response = aiServiceClient.generateAdjustments(request);
            if (response == null || response.getData() == null
                    || response.getData().getItems() == null || response.getData().getItems().isEmpty()) {
                return Collections.emptyList();
            }
            List<GeneratedItem> items = convertAiItems(response.getData().getItems(), planYear);
            if (!coversAllCategories(items)) {
                log.warn("ai-service 建议未覆盖三类，回退规则生成");
                return Collections.emptyList();
            }
            return items;
        } catch (RuntimeException ex) {
            log.warn("ai-service 建议生成不可用，回退规则生成: {}", ex.getMessage());
            return Collections.emptyList();
        }
    }

    private DataDashboardInsight loadInsight() {
        try {
            ApiResponse<DataDashboardInsight> response = dataServiceClient.jobInsights();
            return response == null ? null : response.getData();
        } catch (RuntimeException ex) {
            log.warn("读取 data-service 重点岗位明细失败，回退规则生成: {}", ex.getMessage());
            return null;
        }
    }

    private List<String> splitSkills(String coreSkills) {
        List<String> skills = new ArrayList<String>();
        if (coreSkills == null || coreSkills.trim().isEmpty()) {
            return skills;
        }
        for (String part : coreSkills.split("/")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                skills.add(trimmed);
            }
        }
        return skills;
    }

    private AiAdjustmentRequest.CourseSystem buildCourseSystem() {
        AiAdjustmentRequest.CourseSystem system = new AiAdjustmentRequest.CourseSystem();
        system.setCourseSystemId("CURRICULUM");
        system.setMajorName("软件工程专业");
        system.setRemark("现有课程与知识技能点");

        List<KnowledgePoint> points = knowledgePointMapper.selectList(null);
        Map<Long, KnowledgePoint> pointMap = new HashMap<Long, KnowledgePoint>();
        for (KnowledgePoint point : points) {
            pointMap.put(point.getId(), point);
        }
        List<CourseKnowledgePoint> links = courseKnowledgePointMapper.selectList(null);
        Map<Long, List<Long>> coursePointIds = new LinkedHashMap<Long, List<Long>>();
        for (CourseKnowledgePoint link : links) {
            List<Long> pointIds = coursePointIds.computeIfAbsent(link.getCourseId(), key -> new ArrayList<Long>());
            pointIds.add(link.getPointId());
        }

        List<AiAdjustmentRequest.CourseItem> courses = new ArrayList<AiAdjustmentRequest.CourseItem>();
        for (Course course : courseMapper.selectList(null)) {
            AiAdjustmentRequest.CourseItem courseItem = new AiAdjustmentRequest.CourseItem();
            courseItem.setCourseId(String.valueOf(course.getId()));
            courseItem.setCourseName(course.getCourseName());
            courseItem.setOutline(course.getDescription());
            List<AiAdjustmentRequest.SkillPoint> skillPoints = new ArrayList<AiAdjustmentRequest.SkillPoint>();
            List<Long> pointIds = coursePointIds.get(course.getId());
            if (pointIds != null) {
                for (Long pointId : pointIds) {
                    KnowledgePoint point = pointMap.get(pointId);
                    if (point == null) {
                        continue;
                    }
                    AiAdjustmentRequest.SkillPoint skillPoint = new AiAdjustmentRequest.SkillPoint();
                    skillPoint.setSpId(String.valueOf(point.getId()));
                    skillPoint.setSpName(point.getPointName());
                    skillPoint.setGoal(point.getDescription());
                    skillPoint.setSkills(Collections.singletonList(point.getPointName()));
                    skillPoints.add(skillPoint);
                }
            }
            courseItem.setSkillPoints(skillPoints);
            courses.add(courseItem);
        }
        system.setCourses(courses);
        return system;
    }

    private List<GeneratedItem> convertAiItems(List<AiAdjustmentResponse.Item> items, int planYear) {
        Map<String, Integer> sequence = new LinkedHashMap<String, Integer>();
        sequence.put(CATEGORY_DIRECTION, 0);
        sequence.put(CATEGORY_COURSE, 0);
        sequence.put(CATEGORY_SKILL, 0);
        List<GeneratedItem> result = new ArrayList<GeneratedItem>();
        for (AiAdjustmentResponse.Item item : items) {
            String category = categoryOf(item.getRecommendedType());
            if (category == null || item.getTitle() == null || item.getTitle().trim().isEmpty()) {
                continue;
            }
            int no = sequence.get(category) + 1;
            sequence.put(category, no);
            GeneratedItem generated = new GeneratedItem();
            generated.suggestionNo = "ADJ-" + planYear + "-" + categoryPrefix(category)
                    + String.format("%03d", no);
            generated.category = category;
            generated.priority = priorityOf(item.getLevel());
            generated.title = item.getTitle().trim();
            generated.basis = buildBasis(item);
            result.add(generated);
        }
        return result;
    }

    private boolean coversAllCategories(List<GeneratedItem> items) {
        Set<String> categories = new LinkedHashSet<String>();
        for (GeneratedItem item : items) {
            categories.add(item.category);
        }
        return categories.size() == 3;
    }

    private String categoryOf(String recommendedType) {
        if (recommendedType == null) {
            return null;
        }
        String trimmed = recommendedType.trim();
        if (trimmed.contains("专业方向")) {
            return CATEGORY_DIRECTION;
        }
        if (trimmed.contains("课程")) {
            return CATEGORY_COURSE;
        }
        if (trimmed.contains("技能")) {
            return CATEGORY_SKILL;
        }
        return null;
    }

    private String categoryPrefix(String category) {
        if (CATEGORY_DIRECTION.equals(category)) {
            return "D";
        }
        if (CATEGORY_COURSE.equals(category)) {
            return "C";
        }
        return "S";
    }

    private String priorityOf(String level) {
        if (level == null) {
            return PRIORITY_MEDIUM;
        }
        String trimmed = level.trim();
        if (trimmed.contains("高") || "HIGH".equalsIgnoreCase(trimmed)) {
            return PRIORITY_HIGH;
        }
        if (trimmed.contains("低") || "LOW".equalsIgnoreCase(trimmed)) {
            return PRIORITY_LOW;
        }
        return PRIORITY_MEDIUM;
    }

    private String buildBasis(AiAdjustmentResponse.Item item) {
        StringBuilder builder = new StringBuilder();
        if (item.getDesc() != null) {
            builder.append(item.getDesc().trim());
        }
        if (item.getAccordingTo() != null && !item.getAccordingTo().isEmpty()) {
            List<String> values = new ArrayList<String>();
            for (String value : item.getAccordingTo()) {
                if (value != null && !value.trim().isEmpty()) {
                    values.add(value.trim());
                }
            }
            if (!values.isEmpty()) {
                if (builder.length() > 0) {
                    builder.append(" ");
                }
                builder.append("依据：").append(String.join("；", values));
            }
        }
        return builder.toString();
    }

    private void appendDirectionItems(List<GeneratedItem> target, DataJobStats stats, int planYear) {
        List<DataNameCount> topJobs = stats.getTopJobs();
        long total = stats.getTotalCount();
        int limit = Math.min(2, topJobs.size());
        for (int i = 0; i < limit; i++) {
            DataNameCount job = topJobs.get(i);
            double share = share(job.getCount(), total);
            GeneratedItem item = new GeneratedItem();
            item.suggestionNo = "ADJ-" + planYear + "-D" + pad(i + 1);
            item.category = CATEGORY_DIRECTION;
            item.priority = priority(share);
            item.title = "新增「" + job.getName() + "」专业方向";
            item.basis = "岗位样本中「" + job.getName() + "」需求 " + job.getCount()
                    + " 个（占样本 " + percent(share) + "），建议自 " + planYear
                    + " 级起在相关专业下设该方向，并同步调整课程模块与实训项目。";
            item.metrics.add(new AdjustmentMetric("岗位样本数", job.getCount() + " 个"));
            item.metrics.add(new AdjustmentMetric("样本占比", percent(share)));
            target.add(item);
        }
    }

    private void appendCourseItems(List<GeneratedItem> target, List<DataSkillHeat> heat, long total, int planYear) {
        int from = 3;
        int to = Math.min(7, heat.size());
        int index = 0;
        for (int i = from; i < to; i++) {
            DataSkillHeat skill = heat.get(i);
            double share = share(skill.getValue(), total);
            int rank = i + 1;
            GeneratedItem item = new GeneratedItem();
            item.suggestionNo = "ADJ-" + planYear + "-C" + pad(index + 1);
            item.category = CATEGORY_COURSE;
            item.priority = priority(share);
            item.title = "在课程体系中强化「" + skill.getName() + "」教学内容";
            item.basis = "「" + skill.getName() + "」在岗位技能热度中排名第 " + rank + "，覆盖岗位 "
                    + skill.getValue() + " 个（占样本 " + percent(share)
                    + "），建议在现有专业课程中增设该技能的教学模块与实训任务。";
            item.metrics.add(new AdjustmentMetric("覆盖岗位数", skill.getValue() + " 个"));
            item.metrics.add(new AdjustmentMetric("热度排名", "第 " + rank + " 位"));
            target.add(item);
            index++;
        }
    }

    private void appendSkillItems(List<GeneratedItem> target, List<DataSkillHeat> heat, long total, int planYear) {
        int limit = Math.min(3, heat.size());
        for (int i = 0; i < limit; i++) {
            DataSkillHeat skill = heat.get(i);
            double share = share(skill.getValue(), total);
            GeneratedItem item = new GeneratedItem();
            item.suggestionNo = "ADJ-" + planYear + "-S" + pad(i + 1);
            item.category = CATEGORY_SKILL;
            item.priority = priority(share);
            item.title = "新增知识技能点「" + skill.getName() + "」";
            item.basis = "「" + skill.getName() + "」覆盖岗位 " + skill.getValue() + " 个（占样本 "
                    + percent(share) + "），建议纳入知识技能点库并在对应课程中落地考核。";
            item.metrics.add(new AdjustmentMetric("覆盖岗位数", skill.getValue() + " 个"));
            item.metrics.add(new AdjustmentMetric("样本占比", percent(share)));
            target.add(item);
        }
    }

    private AdjustmentPlanItem upsert(GeneratedItem generated, int planYear, LocalDateTime now) {
        AdjustmentPlanItem existing = planItemMapper.selectOne(new LambdaQueryWrapper<AdjustmentPlanItem>()
                .eq(AdjustmentPlanItem::getPlanYear, planYear)
                .eq(AdjustmentPlanItem::getSuggestionNo, generated.suggestionNo));
        String metricsJson = writeMetrics(generated.metrics);
        if (existing == null) {
            AdjustmentPlanItem item = new AdjustmentPlanItem();
            item.setPlanYear(planYear);
            item.setSuggestionNo(generated.suggestionNo);
            item.setCategory(generated.category);
            item.setPriority(generated.priority);
            item.setTitle(generated.title);
            item.setBasis(generated.basis);
            item.setMetrics(metricsJson);
            item.setOwnerUnit(OWNER_UNIT);
            item.setImpactScope(planYear + "级相关专业培养方案");
            item.setStatus(STATUS_PENDING);
            item.setGeneratedAt(now);
            planItemMapper.insert(item);
            return item;
        }
        // 已采纳建议保持原内容与状态，避免重新生成时覆盖人工决策
        if (STATUS_ADOPTED.equals(existing.getStatus())) {
            return existing;
        }
        AdjustmentPlanItem update = new AdjustmentPlanItem();
        update.setId(existing.getId());
        update.setCategory(generated.category);
        update.setPriority(generated.priority);
        update.setTitle(generated.title);
        update.setBasis(generated.basis);
        update.setMetrics(metricsJson);
        update.setOwnerUnit(OWNER_UNIT);
        update.setImpactScope(planYear + "级相关专业培养方案");
        planItemMapper.updateById(update);
        return existing;
    }

    private List<AdjustmentPlanItem> listByPlanYear(int planYear) {
        List<AdjustmentPlanItem> items = planItemMapper.selectList(new LambdaQueryWrapper<AdjustmentPlanItem>()
                .eq(AdjustmentPlanItem::getPlanYear, planYear));
        Collections.sort(items, (left, right) -> {
            int byCategory = categoryOrder(left.getCategory()) - categoryOrder(right.getCategory());
            if (byCategory != 0) {
                return byCategory;
            }
            String leftNo = left.getSuggestionNo() == null ? "" : left.getSuggestionNo();
            String rightNo = right.getSuggestionNo() == null ? "" : right.getSuggestionNo();
            return leftNo.compareTo(rightNo);
        });
        return items;
    }

    private AdjustmentItemView toView(AdjustmentPlanItem item) {
        AdjustmentItemView view = new AdjustmentItemView();
        view.setId(item.getId());
        view.setPlanYear(item.getPlanYear());
        view.setSuggestionNo(item.getSuggestionNo());
        view.setCategory(item.getCategory());
        view.setPriority(item.getPriority());
        view.setTitle(item.getTitle());
        view.setBasis(item.getBasis());
        view.setMetrics(readMetrics(item.getMetrics()));
        view.setOwnerUnit(item.getOwnerUnit());
        view.setImpactScope(item.getImpactScope());
        view.setStatus(item.getStatus());
        view.setAdoptedBy(item.getAdoptedBy());
        view.setAdoptedAt(item.getAdoptedAt());
        view.setGeneratedAt(item.getGeneratedAt());
        return view;
    }

    private List<AdjustmentProgressStep> buildProgress(String generatedAt, String dataVersion,
                                                        int total, int adopted) {
        List<AdjustmentProgressStep> steps = new ArrayList<AdjustmentProgressStep>();
        steps.add(new AdjustmentProgressStep("generated", "建议生成", "DONE",
                "依据 " + dataVersion + " 数据自动生成 " + total + " 条建议", generatedAt));
        steps.add(new AdjustmentProgressStep("review", "专业负责人复核",
                adopted > 0 ? "IN_PROGRESS" : "NOT_STARTED",
                adopted > 0 ? "已采纳 " + adopted + "/" + total + " 条" : "等待专业负责人发起复核",
                null));
        steps.add(new AdjustmentProgressStep("committee", "院系教学委员会评审", "NOT_STARTED",
                "待专业负责人完成复核后进入", null));
        steps.add(new AdjustmentProgressStep("record", "教务处备案", "NOT_STARTED",
                "待院系评审通过后进入", null));
        return steps;
    }

    private AdjustmentPlanItem getById(Long id) {
        AdjustmentPlanItem item = planItemMapper.selectById(id);
        if (item == null) {
            throw new BizException(404, "调整建议不存在: " + id);
        }
        return item;
    }

    private String writeMetrics(List<AdjustmentMetric> metrics) {
        try {
            return objectMapper.writeValueAsString(metrics);
        } catch (JsonProcessingException ex) {
            throw new BizException(500, "建议指标序列化失败");
        }
    }

    private List<AdjustmentMetric> readMetrics(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new ArrayList<AdjustmentMetric>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<AdjustmentMetric>>() {
            });
        } catch (Exception ex) {
            log.warn("解析建议指标失败: {}", json, ex);
            return new ArrayList<AdjustmentMetric>();
        }
    }

    private int currentQuarter() {
        int month = LocalDate.now().getMonthValue();
        return (month - 1) / 3 + 1;
    }

    private double share(long value, long total) {
        if (total <= 0) {
            return 0d;
        }
        return value * 100d / total;
    }

    private String priority(double share) {
        if (share >= 20d) {
            return PRIORITY_HIGH;
        }
        if (share >= 10d) {
            return PRIORITY_MEDIUM;
        }
        return PRIORITY_LOW;
    }

    private String percent(double share) {
        return String.format("%.1f%%", share);
    }

    private String pad(int value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    private int categoryOrder(String category) {
        if (CATEGORY_DIRECTION.equals(category)) {
            return 0;
        }
        if (CATEGORY_COURSE.equals(category)) {
            return 1;
        }
        return 2;
    }

    private static class GeneratedItem {

        private String suggestionNo;

        private String category;

        private String priority;

        private String title;

        private String basis;

        private final List<AdjustmentMetric> metrics = new ArrayList<AdjustmentMetric>();
    }
}
