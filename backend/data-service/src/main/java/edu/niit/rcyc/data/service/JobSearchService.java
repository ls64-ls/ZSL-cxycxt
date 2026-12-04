package edu.niit.rcyc.data.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.data.common.BizException;
import edu.niit.rcyc.data.dto.JobSampleDocument;
import edu.niit.rcyc.data.dto.SearchResult;
import edu.niit.rcyc.data.embedding.EmbeddingClient;
import edu.niit.rcyc.data.entity.JobSample;
import edu.niit.rcyc.data.mapper.JobSampleMapper;
import edu.niit.rcyc.data.mapper.JobSkillMapper;
import org.elasticsearch.action.bulk.BulkItemResponse;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.bulk.BulkResponse;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.support.master.AcknowledgedResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.client.indices.CreateIndexRequest;
import org.elasticsearch.client.indices.GetIndexRequest;
import org.elasticsearch.action.admin.indices.delete.DeleteIndexRequest;
import org.elasticsearch.xcontent.XContentType;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.script.Script;
import org.elasticsearch.script.ScriptType;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortBuilders;
import org.elasticsearch.search.sort.SortOrder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class JobSearchService {

    public static final String INDEX = "job_sample";

    private static final Logger log = LoggerFactory.getLogger(JobSearchService.class);

    private static final int BULK_SIZE = 200;

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final int EMBEDDING_TEXT_LIMIT = 3000;

    private static final String COSINE_SCRIPT =
            "cosineSimilarity(params.queryVector, 'embedding') + 1.0";

    private final RestHighLevelClient client;

    private final ObjectMapper objectMapper;

    private final JobSampleMapper jobSampleMapper;

    private final JobSkillMapper jobSkillMapper;

    private final EmbeddingClient embeddingClient;

    public JobSearchService(RestHighLevelClient client,
                            ObjectMapper objectMapper,
                            JobSampleMapper jobSampleMapper,
                            JobSkillMapper jobSkillMapper,
                            EmbeddingClient embeddingClient) {
        this.client = client;
        this.objectMapper = objectMapper;
        this.jobSampleMapper = jobSampleMapper;
        this.jobSkillMapper = jobSkillMapper;
        this.embeddingClient = embeddingClient;
    }

    private String indexMapping() {
        return "{"
                + "\"properties\":{"
                + "\"jobId\":{\"type\":\"long\"},"
                + "\"jobTitle\":{\"type\":\"text\",\"fields\":{\"keyword\":{\"type\":\"keyword\"}}},"
                + "\"companyName\":{\"type\":\"text\",\"fields\":{\"keyword\":{\"type\":\"keyword\"}}},"
                + "\"region\":{\"type\":\"keyword\"},"
                + "\"city\":{\"type\":\"keyword\"},"
                + "\"description\":{\"type\":\"text\"},"
                + "\"skills\":{\"type\":\"text\"},"
                + "\"salaryMin\":{\"type\":\"integer\"},"
                + "\"salaryMax\":{\"type\":\"integer\"},"
                + "\"education\":{\"type\":\"keyword\"},"
                + "\"experience\":{\"type\":\"keyword\"},"
                + "\"sourceUrl\":{\"type\":\"keyword\"},"
                + "\"collectedAt\":{\"type\":\"keyword\"},"
                + "\"importTaskId\":{\"type\":\"keyword\"},"
                + "\"embedding\":{\"type\":\"dense_vector\",\"dims\":" + embeddingClient.dimensions()
                + ",\"index\":true,\"similarity\":\"cosine\"}"
                + "}}";
    }

    public JobSampleDocument buildDocument(JobSample job, List<String> skills) {
        String skillText = skills == null ? "" : String.join(" ", skills);
        return JobSampleDocument.builder()
                .jobId(job.getId())
                .jobTitle(job.getJobTitle())
                .companyName(job.getCompanyName())
                .region(job.getRegion())
                .city(job.getCity())
                .description(job.getDescription())
                .skills(skills == null ? null : skillText)
                .salaryMin(job.getSalaryMin())
                .salaryMax(job.getSalaryMax())
                .education(job.getEducation())
                .experience(job.getExperience())
                .sourceUrl(job.getSourceUrl())
                .collectedAt(job.getCollectedAt() == null ? null : job.getCollectedAt().format(DATE_TIME))
                .importTaskId(job.getImportTaskId())
                .embedding(embeddingClient.embed(documentText(job, skillText)))
                .build();
    }

    private String documentText(JobSample job, String skillText) {
        String text = (nullToEmpty(job.getJobTitle()) + " " + nullToEmpty(job.getCompanyName()) + " "
                + nullToEmpty(job.getRegion()) + " " + nullToEmpty(job.getCity()) + " "
                + skillText + " " + nullToEmpty(job.getDescription())).trim();
        return text.length() > EMBEDDING_TEXT_LIMIT ? text.substring(0, EMBEDDING_TEXT_LIMIT) : text;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    /**
     * 批量写入 ES；返回写入失败的 jobId 集合（调用方记录 INDEX_FAILED）。
     */
    public List<Long> indexBatch(List<JobSampleDocument> documents) {
        List<Long> failedIds = new ArrayList<Long>();
        for (int i = 0; i < documents.size(); i += BULK_SIZE) {
            List<JobSampleDocument> chunk = documents.subList(i, Math.min(i + BULK_SIZE, documents.size()));
            BulkRequest bulkRequest = new BulkRequest();
            try {
                for (JobSampleDocument document : chunk) {
                    bulkRequest.add(new IndexRequest(INDEX)
                            .id(String.valueOf(document.getJobId()))
                            .source(objectMapper.writeValueAsString(document), XContentType.JSON));
                }
                BulkResponse response = client.bulk(bulkRequest, RequestOptions.DEFAULT);
                for (BulkItemResponse item : response.getItems()) {
                    if (item.isFailed()) {
                        log.error("Elasticsearch 写入失败: jobId={}, reason={}", item.getId(), item.getFailureMessage());
                        failedIds.add(Long.valueOf(item.getId()));
                    }
                }
            } catch (Exception e) {
                log.error("Elasticsearch 批量写入异常，本批 {} 条全部记为同步失败", chunk.size(), e);
                for (JobSampleDocument document : chunk) {
                    failedIds.add(document.getJobId());
                }
            }
        }
        return failedIds;
    }

    /**
     * 语义检索：将查询文本向量化后按余弦相似度排序（AC-AI-03）。
     */
    public SearchResult semanticSearch(String query, String region, int size) {
        if (query == null || query.trim().isEmpty()) {
            throw new BizException(400, "语义检索文本不能为空");
        }
        return searchByVector(embeddingClient.embed(query.trim()), region, null, clampSize(size));
    }

    /**
     * 相似岗位：以指定岗位文档向量做近邻检索，排除自身。
     */
    public SearchResult similarJobs(Long jobId, int size) {
        JobSample job = jobSampleMapper.selectById(jobId);
        if (job == null) {
            throw new BizException(404, "岗位不存在: " + jobId);
        }
        JobSampleDocument document = buildDocument(job, jobSkillMapper.selectSkillNames(jobId));
        return searchByVector(document.getEmbedding(), null, jobId, clampSize(size));
    }

    private SearchResult searchByVector(float[] vector, String region, Long excludeJobId, int size) {
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery().must(QueryBuilders.matchAllQuery());
        if (region != null && !region.trim().isEmpty()) {
            boolQuery.filter(QueryBuilders.termQuery("region", region.trim()));
        }
        if (excludeJobId != null) {
            boolQuery.mustNot(QueryBuilders.termQuery("jobId", excludeJobId));
        }
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("queryVector", vector);
        QueryBuilder scripted = QueryBuilders.scriptScoreQuery(boolQuery,
                new Script(ScriptType.INLINE, "painless", COSINE_SCRIPT, params));
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder().query(scripted).from(0).size(size);
        SearchRequest request = new SearchRequest(INDEX).source(sourceBuilder);
        try {
            SearchResponse response = client.search(request, RequestOptions.DEFAULT);
            List<JobSampleDocument> list = new ArrayList<JobSampleDocument>();
            for (SearchHit hit : response.getHits().getHits()) {
                list.add(objectMapper.convertValue(hit.getSourceAsMap(), JobSampleDocument.class));
            }
            long total = response.getHits().getTotalHits() == null
                    ? list.size() : response.getHits().getTotalHits().value;
            return new SearchResult(total, list);
        } catch (Exception e) {
            log.error("语义检索失败", e);
            throw new BizException(503, "语义检索服务不可用，请检查 Elasticsearch（127.0.0.1:19200）: "
                    + e.getMessage(), e);
        }
    }

    private int clampSize(int size) {
        return Math.max(1, Math.min(size, 50));
    }

    public SearchResult search(String keyword, String region, int page, int size) {
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();
        boolean hasKeyword = keyword != null && !keyword.trim().isEmpty();
        if (hasKeyword) {
            boolQuery.must(QueryBuilders.multiMatchQuery(keyword.trim(),
                    "jobTitle", "companyName", "skills", "description"));
        } else {
            boolQuery.must(QueryBuilders.matchAllQuery());
        }
        if (region != null && !region.trim().isEmpty()) {
            boolQuery.filter(QueryBuilders.termQuery("region", region.trim()));
        }
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                .query(boolQuery)
                .from(Math.max(0, (page - 1) * size))
                .size(size);
        if (hasKeyword) {
            sourceBuilder.sort(SortBuilders.scoreSort());
        } else {
            sourceBuilder.sort(SortBuilders.fieldSort("jobId").order(SortOrder.DESC));
        }
        SearchRequest request = new SearchRequest(INDEX).source(sourceBuilder);
        try {
            SearchResponse response = client.search(request, RequestOptions.DEFAULT);
            List<JobSampleDocument> list = new ArrayList<JobSampleDocument>();
            SearchHit[] hits = response.getHits().getHits();
            for (SearchHit hit : hits) {
                list.add(objectMapper.convertValue(hit.getSourceAsMap(), JobSampleDocument.class));
            }
            long total = response.getHits().getTotalHits() == null
                    ? list.size() : response.getHits().getTotalHits().value;
            return new SearchResult(total, list);
        } catch (Exception e) {
            log.error("Elasticsearch 检索失败: keyword={}, region={}", keyword, region, e);
            throw new BizException(503, "全文检索服务不可用，请检查 Elasticsearch（127.0.0.1:19200）: "
                    + e.getMessage(), e);
        }
    }

    public int reindexAll() {
        try {
            GetIndexRequest existsRequest = new GetIndexRequest(INDEX);
            if (client.indices().exists(existsRequest, RequestOptions.DEFAULT)) {
                client.indices().delete(new DeleteIndexRequest(INDEX), RequestOptions.DEFAULT);
                log.info("已删除旧索引 {}", INDEX);
            }
            AcknowledgedResponse response = client.indices().create(
                    new CreateIndexRequest(INDEX).mapping(indexMapping(), XContentType.JSON),
                    RequestOptions.DEFAULT);
            if (!response.isAcknowledged()) {
                throw new BizException(503, "Elasticsearch 索引创建未被确认: " + INDEX);
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("Elasticsearch 索引重建失败", e);
            throw new BizException(503, "Elasticsearch 索引重建失败: " + e.getMessage(), e);
        }

        int total = 0;
        long lastId = 0L;
        while (true) {
            List<JobSample> jobs = jobSampleMapper.selectList(Wrappers.<JobSample>lambdaQuery()
                    .gt(JobSample::getId, lastId)
                    .orderByAsc(JobSample::getId)
                    .last("LIMIT 500"));
            if (jobs.isEmpty()) {
                break;
            }
            List<JobSampleDocument> documents = new ArrayList<JobSampleDocument>(jobs.size());
            for (JobSample job : jobs) {
                documents.add(buildDocument(job, jobSkillMapper.selectSkillNames(job.getId())));
            }
            indexBatch(documents);
            total += documents.size();
            lastId = jobs.get(jobs.size() - 1).getId();
            log.info("重建索引进度: 已写入 {} 条", total);
        }
        log.info("Elasticsearch 索引 {} 重建完成，共 {} 条", INDEX, total);
        return total;
    }
}
