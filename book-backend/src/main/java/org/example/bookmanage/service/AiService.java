// Backend source file for AiService.
package org.example.bookmanage.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class AiService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AiService.class);
    private static final int[] RATE_LIMIT_RETRY_DELAYS_MS = {1000, 2000, 4000};
    private static final int[] RETRYABLE_STATUS_CODES = {503, 504};

    @Value("${ai-chat.api-key}")
    private String apiKey;

    @Value("${ai-chat.model}")
    private String model;

    @Value("${ai-chat.base-url:https://api.example.com/v1}")
    private String baseUrl;

    @Value("${ai-chat.max-tokens:1024}")
    private int maxTokens;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    

    public void streamChat(List<Map<String, String>> messages, HttpServletResponse response, boolean thinking) {
        JSONObject requestBody = JSONUtil.createObj()
                .set("model", model)
                .set("messages", new JSONArray(messages))
                .set("stream", true)
                .set("max_tokens", maxTokens)
                .set("enable_thinking", thinking);

        if (!thinking) {
            requestBody.set("temperature", 0.7);
        }

        try {
            PrintWriter writer = response.getWriter();
            HttpResponse<InputStream> chatResponse = createChatCompletionWithRetry(requestBody.toString());
            streamProviderResponse(chatResponse.body(), writer, thinking);
        } catch (Exception e) {
            LOGGER.error("SSE stream error: {}", e.getMessage(), e);
            try {
                if (isRateLimitException(e)) {
                    response.getWriter().write("data:[RATE_LIMIT]\n\n");
                } else {
                    response.getWriter().write("data:[ERROR]\n\n");
                }
                response.getWriter().flush();
            } catch (Exception ex) {
                LOGGER.error("Error writing error event", ex);
            }
        }
    }

    private HttpResponse<InputStream> createChatCompletionWithRetry(String requestBody) throws IOException, InterruptedException {
        Exception lastException = null;

        for (int attempt = 0; attempt <= RATE_LIMIT_RETRY_DELAYS_MS.length; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(baseUrl + "/chat/completions"))
                        .timeout(Duration.ofMinutes(2))
                        .header("Content-Type", "application/json")
                        .header("Accept", "text/event-stream")
                        .header("Authorization", "Bearer " + apiKey)
                        .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                        .build();

                HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return response;
                }

                String errorBody = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
                throw new IllegalStateException("HTTP " + response.statusCode() + ": " + errorBody);
            } catch (Exception e) {
                lastException = e;
                if ((!isRateLimitException(e) && !isRetryableStatusException(e)) || attempt == RATE_LIMIT_RETRY_DELAYS_MS.length) {
                    break;
                }

                int delayMs = RATE_LIMIT_RETRY_DELAYS_MS[attempt];
                LOGGER.warn("AI API retryable failure, retry attempt {} after {} ms", attempt + 1, delayMs);
                Thread.sleep(delayMs);
            }
        }

        if (lastException instanceof RuntimeException runtimeException) {
            throw runtimeException;
        }
        throw new RuntimeException(lastException);
    }

    private void streamProviderResponse(InputStream inputStream, PrintWriter writer, boolean thinking) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.startsWith("data:")) {
                    continue;
                }

                String data = trimmed.startsWith("data: ") ? trimmed.substring(6) : trimmed.substring(5);
                if (data.isBlank()) {
                    continue;
                }
                if ("[DONE]".equals(data)) {
                    writer.write("data:[DONE]\n\n");
                    writer.flush();
                    return;
                }

                try {
                    JSONObject json = JSONUtil.parseObj(data);
                    JSONArray choices = json.getJSONArray("choices");
                    if (choices == null || choices.isEmpty()) {
                        continue;
                    }

                    JSONObject delta = choices.getJSONObject(0).getJSONObject("delta");
                    if (delta == null || delta.isEmpty()) {
                        continue;
                    }

                    String reasoning = delta.getStr("reasoning_content", "");
                    if (thinking && !reasoning.isBlank()) {
                        writer.write("data:【think】" + escapeForSse(reasoning) + "\n\n");
                        writer.flush();
                    }

                    String content = delta.getStr("content", "");
                    if (!content.isBlank()) {
                        writer.write("data:" + escapeForSse(content) + "\n\n");
                        writer.flush();
                    }
                } catch (Exception parseException) {
                    LOGGER.warn("Failed to parse AI SSE chunk: {}", data, parseException);
                }
            }
        }

        writer.write("data:[DONE]\n\n");
        writer.flush();
    }

    private String escapeForSse(String text) {
        return text.replace("\r\n", "\n").replace("\n", "\\n");
    }

    private boolean isRateLimitException(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && (message.contains("HTTP 429") || message.contains("Rate limit reached"))) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private boolean isRetryableStatusException(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            String message = current.getMessage();
            if (message != null) {
                for (int statusCode : RETRYABLE_STATUS_CODES) {
                    if (message.contains("HTTP " + statusCode)) {
                        return true;
                    }
                }
            }
            current = current.getCause();
        }
        return false;
    }
}
