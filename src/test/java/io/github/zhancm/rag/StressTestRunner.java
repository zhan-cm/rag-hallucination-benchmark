package io.github.zhancm.rag;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class StressTestRunner {

    // 设定并发人数：20人同时提问
    private static final int CONCURRENT_USERS = 500;

    public static void main(String[] args) throws Exception {
        System.out.println("🚀 压测准备就绪，目标并发数: " + CONCURRENT_USERS);

        // 创建一个能容纳 20 个线程的池子
        ExecutorService threadPool = Executors.newFixedThreadPool(CONCURRENT_USERS);
        // 发令枪：让所有线程就位后一起跑
        CountDownLatch startGate = new CountDownLatch(1);
        // 结束哨：等所有人跑完再统计总成绩
        CountDownLatch endGate = new CountDownLatch(CONCURRENT_USERS);

        // 统计指标
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        AtomicLong totalResponseTime = new AtomicLong(0);

        // 我们要测试的问题（注意中文需要 URL 编码）
        String question = "Zhan-Framework的核心特性是什么？";
        String encodedQuestion = URLEncoder.encode(question, StandardCharsets.UTF_8);
        String targetUrl = "http://localhost:8080/ai/rag?question=" + encodedQuestion;

        HttpClient client = HttpClient.newHttpClient();

        // 安排 20 个“虚拟用户”就位
        for (int i = 0; i < CONCURRENT_USERS; i++) {
            final int userId = i + 1;
            threadPool.submit(() -> {
                try {
                    // 所有的线程都在这里卡住，等待发令枪响
                    startGate.await();
                    
                    long startTime = System.currentTimeMillis();
                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create(targetUrl))
                            .GET()
                            .build();

                    // 发送请求
                    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                    long costTime = System.currentTimeMillis() - startTime;

                    if (response.statusCode() == 200) {
                        successCount.incrementAndGet();
                        totalResponseTime.addAndGet(costTime);
                        System.out.println("✅ 用户 " + userId + " 请求成功 | 耗时: " + costTime + " ms");
                    } else {
                        failCount.incrementAndGet();
                        System.out.println("❌ 用户 " + userId + " 请求失败 | 状态码: " + response.statusCode());
                    }
                } catch (Exception e) {
                    failCount.incrementAndGet();
                    System.out.println("❌ 用户 " + userId + " 发生异常: " + e.getMessage());
                } finally {
                    // 跑完一个，结束哨减一
                    endGate.countDown();
                }
            });
        }

        System.out.println("💥 发令枪响！20 个请求同时发出...");
        long globalStartTime = System.currentTimeMillis();
        // 真正开跑（放开所有线程）
        startGate.countDown();

        // 等待所有人都跑完
        endGate.await();
        long globalCostTime = System.currentTimeMillis() - globalStartTime;
        threadPool.shutdown();

        // 打印最终的学术实验数据
        System.out.println("\n📊 ======== 压测报告 ========");
        System.out.println("总并发数: " + CONCURRENT_USERS);
        System.out.println("成功请求: " + successCount.get());
        System.out.println("失败请求: " + failCount.get());
        System.out.println("所有请求跑完总耗时: " + globalCostTime + " ms");
        if (successCount.get() > 0) {
            System.out.println("单次请求平均耗时: " + (totalResponseTime.get() / successCount.get()) + " ms");
        }
        System.out.println("吞吐量 (QPS): " + (CONCURRENT_USERS / (globalCostTime / 1000.0)));
        System.out.println("=============================");
    }
}