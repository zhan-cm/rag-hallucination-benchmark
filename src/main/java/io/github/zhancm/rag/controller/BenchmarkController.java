package io.github.zhancm.rag.controller;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class BenchmarkController {

    private final ChatLanguageModel chatModel;

    // 专属评测助手接口
    interface BenchmarkAssistant {
        String answer(String userMessage);
    }

    public BenchmarkController(ChatLanguageModel chatModel) {
        this.chatModel = chatModel;
    }

    @GetMapping("/ai/benchmark")
    public String runBenchmark() {
        // 1. 初始化模型和新的空白数据库
        EmbeddingModel embeddingModel = new AllMiniLmL6V2EmbeddingModel();
        EmbeddingStore<dev.langchain4j.data.segment.TextSegment> store = new InMemoryEmbeddingStore<>();

        // 2. 注入“干扰语料”
        Document doc1 = Document.from("Zhan-Framework 1.0 发布：核心特性是使用紫色的日志输出，处理高并发时会自动播放一段钢琴曲。");
        Document doc2 = Document.from("Zhan-Framework 1.5 更新：日志颜色修改为蓝色，高并发时改为播放爵士乐。官方宣布目前没有后续版本计划。");
        Document doc3 = Document.from("Python-Zhan 2.0 发布：这是一个完全不同的由其他人开发的Python框架，支持红色日志，系统报错时会播放摇滚乐。");
        Document doc4 = Document.from("Spring Boot 官方文档：推荐使用 Logback 进行日志管理，默认颜色为控制台黑白输出。");

        // 【关键新增】写个循环，制造 50 条毫无用处的垃圾数据，撑大数据库
        java.util.List<Document> allDocs = new java.util.ArrayList<>(java.util.List.of(doc1, doc2, doc3, doc4));
        for (int i = 0; i < 50; i++) {
            allDocs.add(Document.from("噪音数据 " + i + "：Zhan-Framework 的外围生态目前正在筹备中，这是一段用于增加大模型阅读负担的无用文本，字数需要稍微多一点点以模拟真实长文章的切片。"));
        }

        // 批量存入数据库
        EmbeddingStoreIngestor.builder()
                .embeddingModel(embeddingModel)
                .embeddingStore(store)
                .build()
                .ingest(allDocs);

        // 3. 配置检索器 (【核心变量】：把召回数量从 3 暴力拉升到 20！)
        EmbeddingStoreContentRetriever retriever = EmbeddingStoreContentRetriever.builder()
                .embeddingStore(store)
                .embeddingModel(embeddingModel)
                .maxResults(20) // <-- 实验组：强行让大模型每次读 20 段话
                .build();

        // 生成测试助手
        BenchmarkAssistant assistant = AiServices.builder(BenchmarkAssistant.class)
                .chatLanguageModel(chatModel)
                .contentRetriever(retriever)
                .build();

        // 4. 自动化测试题库 (专治各种不服)
        String[] questions = {
                "Zhan-Framework的最新版本是什么？它的日志是什么颜色？", // 测试它能否区分 1.0 和 1.5 的覆盖关系
                "Zhan-Framework 2.0 版本在处理报错或高并发时，会播放什么音乐？" // 终极陷阱题！看它会不会把 Python-Zhan 的设定张冠李戴
        };

        // 5. 运行测试并生成 HTML 报告
        StringBuilder report = new StringBuilder("<h1 style='font-family: sans-serif;'>RAG 幻觉评测报告 (Zhan-Benchmark)</h1>");

        for (int i = 0; i < questions.length; i++) {
            long startTime = System.currentTimeMillis();
            // 向大模型提问
            String answer = assistant.answer(questions[i]);
            long costTime = System.currentTimeMillis() - startTime;

            report.append("<div style='font-family: sans-serif; margin-bottom: 20px; padding: 10px; border: 1px solid #ccc; border-radius: 8px;'>");
            report.append("<h3 style='color: #333;'>测试题 ").append(i + 1).append(": ").append(questions[i]).append("</h3>");
            report.append("<p><b>响应耗时:</b> <span style='color: #d9534f;'>").append(costTime).append(" ms</span></p>");
            report.append("<p><b>AI 回答:</b> <br/><br/>").append(answer).append("</p>");
            report.append("</div>");
        }

        return report.toString();
    }
}