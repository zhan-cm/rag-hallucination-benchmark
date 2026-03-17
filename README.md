# RAG Hallucination Benchmark

基于 Spring Boot 3 和 LangChain4j 构建的简易 RAG（检索增强生成）测试框架。本项目主要用于实证评估在接入大语言模型（如 DeepSeek）时，系统的并发处理能力以及不同上下文长度对响应延迟的影响。

## 技术栈
* **后端框架:** Spring Boot 3.x
* **AI 编排:** LangChain4j 0.36.0
* **大语言模型:** DeepSeek (OpenAI 兼容接口)
* **向量检索:** All-MiniLM-L6-v2 (本地运行) + 内存向量库

## 核心功能
1. **幻觉对抗测试:** 通过注入相似的干扰文本，测试大模型在面对信息冲突时的信息提取准确率。
2. **并发压力测试:** 原生 Java 原生 `CountDownLatch` 实现绝对并发发车，评估系统在多用户同时提问时的吞吐量与平均延迟。

## 实验数据参考
在单机环境下（测试模型：DeepSeek-Chat，向量库：InMemoryEmbeddingStore）的基准测试结果：

| 并发请求数 | 召回上下文段落 (Top-K) | 平均响应延迟 (ms) | 成功率 |
| :---: | :---: | :---: | :---: |
| 20 | 3 | 3,333 | 100% |
| 20 | 20 | 3,385 | 100% |
| 500 | 3 | 6,693 | 100% |

> **初步结论:** 增加检索上下文长度（Top-K 从 3 升至 20）对单次请求延迟的影响极小（<2%）。系统在 500 高并发下未出现请求失败，但平均延迟因排队效应增加约 1 倍。

## 快速启动
1. 确保已安装 JDK 17 及以上版本。
2. 在 `src/main/resources/application.properties` 中填入你的 API Key：
   `langchain4j.open-ai.chat-model.api-key=YOUR_API_KEY`
3. 启动 `RagHallucinationBenchmarkApplication`。
4. 运行 `test` 目录下的 `StressTestRunner` 执行并发压测。