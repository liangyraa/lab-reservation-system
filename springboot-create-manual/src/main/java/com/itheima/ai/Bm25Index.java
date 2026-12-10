package com.itheima.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 轻量 BM25 检索（无第三方依赖）。
 *
 * <p>用于「实验室规则知识库」的召回：给定用户问题，从若干知识片段中挑出最相关的几条，
 * 作为大模型的上下文，或直接作为答案（未配置大模型时）。</p>
 *
 * <p>中文没有空格分词，这里用 <b>字符二元组（bigram）</b> 建索引——
 * 「预约需要提前多久」会被切成 预约/约需/需要/要提/提前/前多/多久，
 * 对短文本问答的召回效果够用，且不引入分词器依赖。</p>
 */
public final class Bm25Index {

    /** 一篇知识片段 */
    public record Document(String id, String text, String source) {
    }

    /** 命中结果 */
    public record Hit(Document document, double score) {
    }

    private static final double K1 = 1.2;
    private static final double B = 0.75;

    private final List<Document> documents;
    private final List<Map<String, Integer>> termFrequencies;
    private final int[] lengths;
    private final Map<String, Integer> documentFrequencies = new HashMap<>();
    private final double averageLength;

    private Bm25Index(List<Document> documents) {
        this.documents = List.copyOf(documents);
        this.termFrequencies = new ArrayList<>(documents.size());
        this.lengths = new int[documents.size()];

        int totalLength = 0;
        for (int i = 0; i < documents.size(); i++) {
            List<String> tokens = tokenize(documents.get(i).text());
            Map<String, Integer> tf = new HashMap<>();
            for (String token : tokens) {
                tf.merge(token, 1, Integer::sum);
            }
            termFrequencies.add(tf);
            lengths[i] = tokens.size();
            totalLength += tokens.size();
            for (String token : tf.keySet()) {
                documentFrequencies.merge(token, 1, Integer::sum);
            }
        }
        this.averageLength = documents.isEmpty() ? 1.0 : (double) totalLength / documents.size();
    }

    public static Bm25Index build(List<Document> documents) {
        return new Bm25Index(documents == null ? List.of() : documents);
    }

    public int size() {
        return documents.size();
    }

    public List<Hit> search(String query, int topK) {
        List<String> terms = tokenize(query);
        if (terms.isEmpty() || documents.isEmpty()) {
            return List.of();
        }
        int n = documents.size();
        double[] scores = new double[n];

        for (String term : terms) {
            Integer df = documentFrequencies.get(term);
            if (df == null) {
                continue;
            }
            double idf = Math.log(1 + (n - df + 0.5) / (df + 0.5));
            for (int i = 0; i < n; i++) {
                int tf = termFrequencies.get(i).getOrDefault(term, 0);
                if (tf == 0) {
                    continue;
                }
                double norm = K1 * (1 - B + B * lengths[i] / averageLength);
                scores[i] += idf * (tf * (K1 + 1)) / (tf + norm);
            }
        }

        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (scores[i] > 0) {
                hits.add(new Hit(documents.get(i), scores[i]));
            }
        }
        hits.sort(Comparator.comparingDouble(Hit::score).reversed());
        int limit = Math.min(topK <= 0 ? 3 : topK, hits.size());
        return hits.subList(0, limit);
    }

    /**
     * 切词：ASCII 字母数字按连续段切，汉字按二元组切。
     */
    static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return tokens;
        }
        StringBuilder latin = new StringBuilder();
        StringBuilder han = new StringBuilder();

        for (char ch : text.toLowerCase().toCharArray()) {
            if (ch < 128 && Character.isLetterOrDigit(ch)) {
                flushHan(han, tokens);
                latin.append(ch);
            } else if (isHan(ch)) {
                flushLatin(latin, tokens);
                han.append(ch);
            } else {
                flushHan(han, tokens);
                flushLatin(latin, tokens);
            }
        }
        flushHan(han, tokens);
        flushLatin(latin, tokens);
        return tokens;
    }

    private static boolean isHan(char ch) {
        return Character.UnicodeScript.of(ch) == Character.UnicodeScript.HAN;
    }

    private static void flushHan(StringBuilder han, List<String> tokens) {
        if (han.isEmpty()) {
            return;
        }
        String run = han.toString();
        if (run.length() == 1) {
            tokens.add(run);
        } else {
            for (int i = 0; i + 1 < run.length(); i++) {
                tokens.add(run.substring(i, i + 2));
            }
        }
        han.setLength(0);
    }

    private static void flushLatin(StringBuilder latin, List<String> tokens) {
        if (!latin.isEmpty()) {
            tokens.add(latin.toString());
            latin.setLength(0);
        }
    }
}
