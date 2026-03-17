package io.github.zhancm.rag.controller;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.PostConstruct;

@RestController
public class RagTestController {

    private final ChatLanguageModel chatModel;
    
    // 我们需要一个接口来定义 AI 的行为规范
    interface TechBlogAssistant {
        String answer(String userMessage);
    }
    
    private TechBlogAssistant assistant;

    // 构造函数注入大模型
    public RagTestController(ChatLanguageModel chatModel) {
        this.chatModel = chatModel;
    }

    // @PostConstruct 表示在 Spring Boot 启动时，就会自动执行这段准备工作
    @PostConstruct
    public void init() {
        // 1. 初始化本地向量模型和内存数据库
        EmbeddingModel embeddingModel = new AllMiniLmL6V2EmbeddingModel();
        EmbeddingStore<TextSegment> embeddingStore = new InMemoryEmbeddingStore<>();

        // 2. 模拟一篇你的个人技术博客文章（这是一段虚构的、网上搜不到的私有知识）
        String myBlogArticle = "欢迎来到我的知识库。本文介绍一个名为 'Zhan-Framework' 的自研框架。" +
                "该框架的核心特性是：使用紫色的日志输出，并且在处理高并发时，会自动播放一段钢琴曲来缓解 CPU 压力。" +
                "Zhan-Framework 目前仅发布了 1.0.0 版本。";
        Document document = Document.from(myBlogArticle);

        // 3. 将文章“消化”并存入向量数据库
        EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStore)
                .build();
        ingestor.ingest(document);

        // 4. 配置检索器（告诉 AI 怎么去数据库里找答案）
        EmbeddingStoreContentRetriever retriever = EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(1) // 每次只找最相关的 1 段内容
                .build();

        // 5. 将大模型和检索器绑定，生成我们的专属知识库助手
        this.assistant = AiServices.builder(TechBlogAssistant.class)
                .chatLanguageModel(chatModel)
                .contentRetriever(retriever)
                .build();
    }

    // 提供给浏览器测试的接口
    @GetMapping("/ai/rag")
    public String askBlog(@RequestParam String question) {
        // AI 会自动先去数据库里查文章，再回答你的问题
        return assistant.answer(question);
    }
}