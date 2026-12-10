package com.itheima.ai;

import com.itheima.entity.Lab;
import com.itheima.service.LabService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 实验室知识库：把「静态规则文档」与「数据库里的实验室信息」切成片段，建成 BM25 索引。
 *
 * <p>这是 RAG 里最朴素的写法（检索增强的"检索"部分）：
 * 用户提问 → BM25 召回 topK 片段 → 交给大模型生成答案，或直接抽取式返回。
 * 相比向量检索，它不需要 embedding 服务，冷启动零成本，适合校内网离线环境。</p>
 */
@Component
public class KnowledgeBase {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBase.class);
    private static final String RULES_RESOURCE = "ai/knowledge/lab-rules.md";

    private final LabService labService;

    private volatile List<Bm25Index.Document> documents = List.of();
    private volatile Bm25Index index = Bm25Index.build(List.of());

    public KnowledgeBase(LabService labService) {
        this.labService = labService;
    }

    @PostConstruct
    public void init() {
        refresh();
    }

    /**
     * 重建索引。实验室信息变更后可手动调用；启动时自动执行一次。
     */
    public synchronized void refresh() {
        List<Bm25Index.Document> docs = new ArrayList<>(loadRuleDocuments());
        try {
            for (Lab lab : labService.list()) {
                docs.add(toDocument(lab));
            }
        } catch (Exception e) {
            log.warn("加载实验室信息失败，知识库仅包含静态规则：{}", e.getMessage());
        }
        this.documents = List.copyOf(docs);
        this.index = Bm25Index.build(this.documents);
        log.info("实验室知识库加载完成：{} 个片段（规则 + 实验室）", documents.size());
    }

    public List<Bm25Index.Hit> search(String query, int topK) {
        return index.search(query, topK);
    }

    public int size() {
        return documents.size();
    }

    private List<Bm25Index.Document> loadRuleDocuments() {
        List<Bm25Index.Document> docs = new ArrayList<>();
        ClassPathResource resource = new ClassPathResource(RULES_RESOURCE);
        if (!resource.exists()) {
            log.warn("未找到规则文档 {}", RULES_RESOURCE);
            return docs;
        }
        try {
            String content = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            String[] sections = content.split("(?m)^##\\s+");
            for (String section : sections) {
                String trimmed = section.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int lineEnd = trimmed.indexOf('\n');
                String title = lineEnd > 0 ? trimmed.substring(0, lineEnd).trim() : trimmed;
                String body = lineEnd > 0 ? trimmed.substring(lineEnd).trim() : trimmed;
                docs.add(new Bm25Index.Document("rule:" + title, title + "。" + body, "规则：" + title));
            }
        } catch (IOException e) {
            log.warn("读取规则文档失败：{}", e.getMessage());
        }
        return docs;
    }

    private Bm25Index.Document toDocument(Lab lab) {
        StringBuilder text = new StringBuilder();
        text.append(lab.getLabName());
        if (StringUtils.hasText(lab.getLocation())) {
            text.append("，位置：").append(lab.getLocation());
        }
        if (lab.getCapacity() != null) {
            text.append("，可容纳 ").append(lab.getCapacity()).append(" 人");
        }
        if (StringUtils.hasText(lab.getEquipment())) {
            text.append("，设备：").append(lab.getEquipment());
        }
        if (StringUtils.hasText(lab.getOpenTime())) {
            text.append("，开放时间：").append(lab.getOpenTime());
        }
        text.append(lab.getStatus() != null && lab.getStatus() == 1 ? "，当前可预约。" : "，当前暂停开放。");
        return new Bm25Index.Document("lab:" + lab.getId(), text.toString(), "实验室：" + lab.getLabName());
    }
}
