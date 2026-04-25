// Backend source file for ExternalSearchService.
package org.example.bookmanage.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class ExternalSearchService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ExternalSearchService.class);

    @Value("${external-search.api-key:}")
    private String apiKey;

    @Value("${external-search.search-base-url:https://search-api.example.com}")
    private String searchBaseUrl;

    @Value("${external-search.knowledge-base-url:https://knowledge-api.example.com}")
    private String knowledgeBaseUrl;

    @Value("${external-search.max-results:3}")
    private int maxResults;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public String searchBooks(String webQuery, String baikeKeyword) {
        if (apiKey == null || apiKey.isBlank()) {
            return "";
        }

        StringBuilder result = new StringBuilder();
        String baikeResult = searchBaike(baikeKeyword);
        if (!baikeResult.isBlank()) {
            result.append(baikeResult).append("\n");
        }

        String webResult = searchWeb(webQuery);
        if (!webResult.isBlank()) {
            result.append(webResult);
        }
        return result.toString().trim();
    }

    public String searchWeb(String query) {
        if (query == null || query.isBlank()) {
            return "";
        }

        try {
            JSONArray messages = JSONUtil.createArray();
            messages.put(JSONUtil.createObj()
                    .set("content", query)
                    .set("role", "user"));

            JSONArray resourceTypeFilter = JSONUtil.createArray();
            resourceTypeFilter.put(JSONUtil.createObj().set("type", "web").set("top_k", clampMaxResults()));
            resourceTypeFilter.put(JSONUtil.createObj().set("type", "video").set("top_k", 0));
            resourceTypeFilter.put(JSONUtil.createObj().set("type", "image").set("top_k", 0));
            resourceTypeFilter.put(JSONUtil.createObj().set("type", "aladdin").set("top_k", 0));

            JSONObject body = JSONUtil.createObj()
                    .set("messages", messages)
                    .set("search_source", "generic_search")
                    .set("resource_type_filter", resourceTypeFilter);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(searchBaseUrl + "/v2/ai_search/web_search"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                LOGGER.warn("External web search failed, status: {}", response.statusCode());
                return "";
            }

            JSONObject json = JSONUtil.parseObj(response.body());
            JSONArray references = json.getJSONArray("references");
            if (references == null || references.isEmpty()) {
                return "";
            }

            StringBuilder result = new StringBuilder("【外部搜索补充】\n");
            int limit = Math.min(references.size(), clampMaxResults());
            for (int i = 0; i < limit; i++) {
                JSONObject item = references.getJSONObject(i);
                result.append(i + 1).append(". ")
                        .append(item.getStr("title", "未知标题"))
                        .append("\n来源：").append(item.getStr("url", "-"))
                        .append("\n摘要：").append(item.getStr("content", "-"))
                        .append("\n");
            }
            return result.toString();
        } catch (IOException | InterruptedException | RuntimeException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            LOGGER.warn("External web search error: {}", e.getMessage());
            return "";
        }
    }

    public String searchBaike(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return "";
        }

        try {
            String encodedKeyword = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(knowledgeBaseUrl + "/v2/knowledge/item?search_key=" + encodedKeyword))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + apiKey)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                LOGGER.warn("External knowledge search failed, status: {}", response.statusCode());
                return "";
            }

            JSONObject json = JSONUtil.parseObj(response.body());
            JSONObject resultObj = json.getJSONObject("result");
            if (resultObj == null || resultObj.isEmpty()) {
                return "";
            }

            StringBuilder result = new StringBuilder("【外部知识补充】\n");
            result.append("词条：").append(resultObj.getStr("lemma_title", keyword)).append("\n")
                    .append("摘要：").append(resultObj.getStr("summary", resultObj.getStr("abstract_plain", "-"))).append("\n")
                    .append("来源：").append(resultObj.getStr("url", "-")).append("\n");
            return result.toString();
        } catch (IOException | InterruptedException | RuntimeException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            LOGGER.warn("External knowledge search error: {}", e.getMessage());
            return "";
        }
    }

    private int clampMaxResults() {
        return Math.max(1, Math.min(maxResults, 10));
    }
}
