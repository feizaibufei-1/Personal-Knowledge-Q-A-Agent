package com.personal.knowledge.service;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.personal.knowledge.config.ZhipuConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
@RequiredArgsConstructor
public class VectorizationService {

    private final ZhipuConfig zhipuConfig;
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build();
    private final Gson gson = new Gson();
    
    private final AtomicBoolean apiAvailable = new AtomicBoolean(true);
    private long lastFailTime = 0;
    private static final long RETRY_INTERVAL = 60000;

    public List<Float> getEmbedding(String text) throws IOException {
        if (!apiAvailable.get() && (System.currentTimeMillis() - lastFailTime) < RETRY_INTERVAL) {
            throw new IOException("Embedding API暂时不可用");
        }

        JsonObject request = new JsonObject();
        request.addProperty("model", zhipuConfig.getEmbeddingModel());
        request.addProperty("input", text);

        RequestBody body = RequestBody.create(
                gson.toJson(request),
                MediaType.parse("application/json")
        );

        Request httpRequest = new Request.Builder()
                .url(zhipuConfig.getBaseUrl() + "/embeddings")
                .addHeader("Authorization", "Bearer " + zhipuConfig.getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();

        try (Response response = client.newCall(httpRequest).execute()) {
            if (!response.isSuccessful()) {
                apiAvailable.set(false);
                lastFailTime = System.currentTimeMillis();
                throw new IOException("Embedding API调用失败: " + response.code());
            }

            String responseBody = response.body().string();
            JsonObject jsonResponse = gson.fromJson(responseBody, JsonObject.class);
            JsonArray dataArray = jsonResponse.getAsJsonArray("data");
            JsonObject firstItem = dataArray.get(0).getAsJsonObject();
            JsonArray embeddingArray = firstItem.getAsJsonArray("embedding");

            apiAvailable.set(true);
            List<Float> embedding = new ArrayList<>();
            for (int i = 0; i < embeddingArray.size(); i++) {
                embedding.add(embeddingArray.get(i).getAsFloat());
            }

            return embedding;
        } catch (IOException e) {
            apiAvailable.set(false);
            lastFailTime = System.currentTimeMillis();
            throw e;
        }
    }

    public boolean isApiAvailable() {
        return apiAvailable.get() || (System.currentTimeMillis() - lastFailTime) >= RETRY_INTERVAL;
    }
}
