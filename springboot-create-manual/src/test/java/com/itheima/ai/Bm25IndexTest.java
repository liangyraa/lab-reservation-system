package com.itheima.ai;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BM25 检索与中文切词。
 */
@DisplayName("知识库 BM25 检索")
class Bm25IndexTest {

    private static final List<Bm25Index.Document> DOCS = List.of(
            new Bm25Index.Document("rule:预约规则",
                    "预约规则。预约需至少提前 1 天提交，最多可预约未来 7 天内的时段。",
                    "规则：预约规则"),
            new Bm25Index.Document("rule:签到与二维码核验",
                    "签到与二维码核验。审批通过后生成二维码，需在开始时间前 1 小时至结束时间之间扫码。",
                    "规则：签到与二维码核验"),
            new Bm25Index.Document("rule:设备与安全",
                    "设备与安全。使用前检查仪器完好，不得私自搬动设备。",
                    "规则：设备与安全"),
            new Bm25Index.Document("lab:2",
                    "计算机实验室 B203，位置：工科楼 B203，可容纳 60 人，开放时间：08:00-21:00。",
                    "实验室：计算机实验室 B203")
    );

    @Test
    @DisplayName("问「提前多久」应召回预约规则")
    void ranksBookingRuleFirst() {
        Bm25Index index = Bm25Index.build(DOCS);
        List<Bm25Index.Hit> hits = index.search("预约要提前多久", 3);

        assertFalse(hits.isEmpty(), "应至少召回一条");
        assertEquals("rule:预约规则", hits.get(0).document().id());
    }

    @Test
    @DisplayName("问签到时间窗应召回签到规则，而不是预约规则")
    void ranksCheckInRuleForScanQuestion() {
        Bm25Index index = Bm25Index.build(DOCS);
        List<Bm25Index.Hit> hits = index.search("签到可以提前多久扫码", 3);

        assertEquals("rule:签到与二维码核验", hits.get(0).document().id());
    }

    @Test
    @DisplayName("带编号的实验室问题应召回实验室片段")
    void ranksLabDocumentForRoomCode() {
        Bm25Index index = Bm25Index.build(DOCS);
        List<Bm25Index.Hit> hits = index.search("B203 能坐多少人", 3);

        assertEquals("lab:2", hits.get(0).document().id());
    }

    @Test
    @DisplayName("中文按二元组切词，英文数字保持整体")
    void tokenizesChineseBigramsAndLatin() {
        List<String> tokens = Bm25Index.tokenize("B203实验室");

        assertTrue(tokens.contains("b203"), "英文数字应保持整体：" + tokens);
        assertTrue(tokens.contains("实验"), "中文应切成二元组：" + tokens);
        assertTrue(tokens.contains("验室"), "中文应切成二元组：" + tokens);
    }

    @Test
    @DisplayName("空查询返回空结果")
    void emptyQueryReturnsNothing() {
        assertTrue(Bm25Index.build(DOCS).search("", 3).isEmpty());
        assertTrue(Bm25Index.build(List.of()).search("预约", 3).isEmpty());
    }
}
