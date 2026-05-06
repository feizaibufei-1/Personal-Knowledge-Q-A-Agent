package com.personal.knowledge.service;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.personal.knowledge.config.ZhipuConfig;
import com.personal.knowledge.model.ChatMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiService {

    private final ZhipuConfig zhipuConfig;
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build();
    private final Gson gson = new Gson();

    public String chat(List<ChatMessage> messages) throws IOException {
        JsonObject request = new JsonObject();
        request.addProperty("model", zhipuConfig.getModel());
        request.addProperty("temperature", 0.7);
        request.addProperty("max_tokens", 1024);

        JsonArray messagesArray = new JsonArray();
        for (ChatMessage message : messages) {
            JsonObject messageObj = new JsonObject();
            messageObj.addProperty("role", message.getRole());
            messageObj.addProperty("content", message.getContent());
            messagesArray.add(messageObj);
        }
        request.add("messages", messagesArray);

        log.info("调用AI API, 模型: {}, 消息数: {}", zhipuConfig.getModel(), messages.size());

        RequestBody body = RequestBody.create(
                gson.toJson(request),
                MediaType.parse("application/json")
        );

        Request httpRequest = new Request.Builder()
                .url(zhipuConfig.getBaseUrl() + "/chat/completions")
                .addHeader("Authorization", "Bearer " + zhipuConfig.getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();

        try (Response response = client.newCall(httpRequest).execute()) {
            ResponseBody responseBodyObj = response.body();
            String responseBody = responseBodyObj != null ? responseBodyObj.string() : "";
            
            if (!response.isSuccessful()) {
                log.error("AI API调用失败: {} - {}", response.code(), responseBody);
                throw new IOException("AI API调用失败: " + response.code());
            }

            log.info("AI API响应长度: {}", responseBody.length());
            
            JsonObject jsonResponse = gson.fromJson(responseBody, JsonObject.class);
            JsonArray choices = jsonResponse.getAsJsonArray("choices");
            
            if (choices == null || choices.size() == 0) {
                log.error("AI响应没有choices: {}", responseBody);
                return "抱歉，AI服务返回了空响应。";
            }
            
            JsonObject firstChoice = choices.get(0).getAsJsonObject();
            JsonObject message = firstChoice.getAsJsonObject("message");
            
            if (message == null || !message.has("content")) {
                log.error("AI响应格式错误: {}", firstChoice);
                return "抱歉，AI服务返回了无效响应。";
            }

            String content = message.get("content").getAsString();
            log.info("AI回答长度: {}", content.length());
            return content;
        }
    }
}
