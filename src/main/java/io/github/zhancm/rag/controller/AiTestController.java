package io.github.zhancm.rag.controller;

import dev.langchain4j.model.chat.ChatLanguageModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AiTestController {

    // Spring Boot 自动帮你把配置好的大模型注入进来
    private final ChatLanguageModel chatModel;

    public AiTestController(ChatLanguageModel chatModel) {
        this.chatModel = chatModel;
    }

    // 提供一个可以通过浏览器访问的测试接口
    @GetMapping("/ai/chat")
    public String chatWithAi(@RequestParam String message) {
        return chatModel.generate(message);
    }
}