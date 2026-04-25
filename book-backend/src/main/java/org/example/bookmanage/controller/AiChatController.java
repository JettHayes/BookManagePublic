// Backend source file for AiChatController.
package org.example.bookmanage.controller;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import org.example.bookmanage.DTO.RecommendationDTO;
import org.example.bookmanage.entity.User;
import org.example.bookmanage.mapper.UserMapper;
import org.example.bookmanage.service.RecommendationService;
import org.example.bookmanage.service.RfmService;
import org.example.bookmanage.service.AiService;
import org.example.bookmanage.util.JwtTokenUtils;
import org.example.bookmanage.service.ExternalSearchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.example.bookmanage.DTO.AiChatRequestDTO;
import org.example.bookmanage.exception.ServiceException;
import org.example.bookmanage.service.AiChatRateLimiter;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "AI助手接口")
@RestController
@RequestMapping("/ai")
public class AiChatController {

    private static final Logger LOGGER = LoggerFactory.getLogger(AiChatController.class);

    @Resource
    private AiService aiService;
    @Resource
    private RecommendationService recommendationService;
    @Resource
    private RfmService rfmService;
    @Resource
    private UserMapper userMapper;
    @Resource
    private ExternalSearchService externalSearchService;
    @Resource
    private AiChatRateLimiter aiChatRateLimiter;

    @PostMapping(value = "/stream")
    @Operation(summary = "AI流式对话")
    public void chat(@RequestBody AiChatRequestDTO request, HttpServletResponse response) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        Long userId = currentUser != null ? currentUser.getId() : null;
        String message = request.getMessage();
        String history = request.getHistory();
        Boolean thinking = request.getThinking() != null ? request.getThinking() : false;
        Boolean webSearch = request.getWebSearch() != null ? request.getWebSearch() : false;

        
        response.setContentType("text/event-stream");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Connection", "keep-alive");
        response.setHeader("X-Accel-Buffering", "no");

        try {
            PrintWriter writer = response.getWriter();

            if (userId == null) {
                writer.write("data:请先登录后再使用AI助手。\n\n");
                writer.flush();
                writer.write("data:[DONE]\n\n");
                writer.flush();
                return;
            }

            try {
                aiChatRateLimiter.checkAndRecord(userId);
            } catch (ServiceException e) {
                writer.write("data:" + e.getMessage() + "\n\n");
                writer.flush();
                writer.write("data:[DONE]\n\n");
                writer.flush();
                return;
            }

            if (message == null || message.trim().isEmpty()) {
                writer.write("data:请输入消息内容。\n\n");
                writer.flush();
                writer.write("data:[DONE]\n\n");
                writer.flush();
                return;
            }

            
            User user = currentUser;
            String segment = rfmService.getUserSegment(userId);

            
            String recommendationContext = buildRecommendationContext(userId, message, history);
            String externalSearchContext = buildExternalSearchContext(message, history, recommendationContext, webSearch);

            
            String systemPrompt = buildSystemPrompt(user, segment, recommendationContext, externalSearchContext);

            
            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(createMessage("system", systemPrompt));

            
            if (history != null && !history.isEmpty()) {
                try {
                    JSONArray historyArray = JSONUtil.parseArray(history);
                    int start = Math.max(0, historyArray.size() - 20); 
                    for (int i = start; i < historyArray.size(); i++) {
                        JSONObject msg = historyArray.getJSONObject(i);
                        messages.add(createMessage(msg.getStr("role"), msg.getStr("content")));
                    }
                } catch (Exception e) {
                    LOGGER.warn("Failed to parse history: {}", e.getMessage());
                }
            }

            
            messages.add(createMessage("user", message));

            
            aiService.streamChat(messages, response, thinking);

        } catch (Exception e) {
            LOGGER.error("AI chat error: {}", e.getMessage(), e);
            try {
                PrintWriter writer = response.getWriter();
                writer.write("data:抱歉，系统出现异常，请稍后重试。\n\n");
                writer.flush();
                writer.write("data:[DONE]\n\n");
                writer.flush();
            } catch (IOException ex) {
                LOGGER.error("Error sending error response", ex);
            }
        }
    }

    

    private String buildRecommendationContext(Long userId, String message, String history) {
        List<RecommendationDTO> recommendations = null;
        String type = null;
        String intentText = buildIntentText(message, history);

        try {
            if (containsAny(intentText, "推荐", "有什么好书", "推荐几本", "适合我", "看什么书", "读什么")) {
                recommendations = recommendationService.getHybridRecommendations(userId, 10);
                type = "混合推荐";
            } else if (containsAny(intentText, "热门", "排行", "最火", "大家都在看", "畅销")) {
                recommendations = recommendationService.getHotRecommendations(userId, 10);
                type = "热门图书推荐";
            } else if (containsAny(intentText, "新书", "最新", "最近出的", "新上架", "上新")) {
                recommendations = recommendationService.getNewRecommendations(userId, 10);
                type = "新书推荐";
            } else if (containsAny(intentText, "类似", "相似", "像这样的", "同类")) {
                recommendations = recommendationService.getContentBasedRecommendations(userId, 10).getItems();
                type = "基于内容的相似推荐";
            } else if (containsAny(intentText, "协同过滤", "喜好相似的人", "同好")) {
                recommendations = recommendationService.getUserCFRecommendations(userId, 10).getItems();
                type = "用户协同过滤推荐";
            }
        } catch (Exception e) {
            LOGGER.warn("获取推荐数据失败: {}", e.getMessage());
            return "";
        }

        if (recommendations == null || recommendations.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("\n\n以下是系统生成的示例推荐数据：\n");
        sb.append("推荐类型：").append(type).append("\n");
        sb.append("序号 | 书名 | 作者 | 评分 | 推荐类型 | 推荐分数\n");
        for (int i = 0; i < recommendations.size(); i++) {
            RecommendationDTO dto = recommendations.get(i);
            sb.append(i + 1).append(" | 《").append(dto.getTitle()).append("》 | ")
                    .append(dto.getAuthor() != null ? dto.getAuthor() : "未知")
                    .append(" | ").append(dto.getAvgScore() != null ? dto.getAvgScore() : "暂无")
                    .append(" | ").append(dto.getRecommendationTypeDesc() != null ? dto.getRecommendationTypeDesc() : "-")
                    .append(" | ").append(dto.getRecommendationScore() != null ? dto.getRecommendationScore() : "-")
                    .append("\n");
        }
        return sb.toString();
    }

    private String buildIntentText(String message, String history) {
        String currentMessage = message == null ? "" : message.trim();
        if (currentMessage.isEmpty() || !shouldUseHistoryForIntent(currentMessage) || history == null || history.isEmpty()) {
            return currentMessage;
        }

        try {
            JSONArray historyArray = JSONUtil.parseArray(history);
            StringBuilder context = new StringBuilder(currentMessage);
            int appended = 0;

            for (int i = historyArray.size() - 1; i >= 0 && appended < 2; i--) {
                JSONObject msg = historyArray.getJSONObject(i);
                if (!"user".equals(msg.getStr("role"))) {
                    continue;
                }

                String content = msg.getStr("content");
                if (content == null || content.isBlank()) {
                    continue;
                }

                context.insert(0, content + " ");
                appended++;
            }
            return context.toString();
        } catch (Exception e) {
            LOGGER.warn("Failed to build intent text from history: {}", e.getMessage());
            return currentMessage;
        }
    }

    private boolean shouldUseHistoryForIntent(String message) {
        return message.length() <= 18
                || containsAny(message, "关于", "相关", "这本", "这类", "这种", "这个方向", "还有呢", "再来", "再推荐", "除了", "就要", "我想要");
    }

    private String buildExternalSearchContext(String message, String history, String recommendationContext, boolean webSearchEnabled) {
        String intentText = buildIntentText(message, history);
        if (!shouldUseExternalSearch(intentText, recommendationContext, webSearchEnabled)) {
            return "";
        }

        String searchQuery = buildSearchQuery(intentText, recommendationContext);
        String baikeKeyword = buildBaikeKeyword(intentText);
        if (searchQuery.isBlank() && baikeKeyword.isBlank()) {
            return "";
        }

        return externalSearchService.searchBooks(searchQuery, baikeKeyword);
    }

    private boolean shouldUseExternalSearch(String intentText, String recommendationContext, boolean webSearchEnabled) {
        return webSearchEnabled && intentText != null && !intentText.isBlank();
    }

    private String buildSearchQuery(String intentText, String recommendationContext) {
        if (containsAny(intentText, "推荐", "书单", "还有呢", "再推荐", "不限馆藏", "系统外", "馆外")) {
            return intentText + " 图书推荐 书籍 作者";
        }
        if (recommendationContext != null && !recommendationContext.isBlank()) {
            return intentText + " 图书 作者 奖项 评价 出版";
        }
        return intentText + " 图书 作者 内容 简介 评价";
    }

    private String buildBaikeKeyword(String intentText) {
        if (intentText == null || intentText.isBlank()) {
            return "";
        }

        int start = intentText.indexOf('《');
        int end = intentText.indexOf('》');
        if (start >= 0 && end > start) {
            return intentText.substring(start + 1, end).trim();
        }

        if (containsAny(intentText, "作者", "是谁写的", "讲了什么", "简介", "主题", "思想", "流派", "版本", "为什么经典")) {
            return intentText.length() <= 30 ? intentText : "";
        }
        return "";
    }

    private String buildSystemPrompt(User user, String segment, String recommendationContext, String externalSearchContext) {
        boolean hasRecommendation = recommendationContext != null && !recommendationContext.isEmpty();
        boolean hasExternalSearch = externalSearchContext != null && !externalSearchContext.isEmpty();

        StringBuilder p = new StringBuilder();
        p.append("你是图书管理系统的通用阅读助手。\n");
        p.append("只回答图书、作者、阅读、书单和系统图书功能相关问题。\n");
        p.append("保持简洁、准确、友好，不使用过度拟人化或个人化表达。\n");
        p.append("当前用户分组：").append(segment == null ? "普通用户" : segment).append("\n\n");

        if (hasRecommendation) {
            p.append("【系统推荐数据】\n");
            p.append("优先基于以下示例馆藏数据回答推荐类问题：\n");
            p.append(recommendationContext).append("\n\n");
        } else {
            p.append("【系统推荐数据】\n");
            p.append("当前没有注入推荐数据。推荐时可给出通用建议，但不要声称系统已有该书。\n\n");
        }

        if (hasExternalSearch) {
            p.append("【外部检索补充信息】\n");
            p.append("以下内容仅作为补充参考，不代表系统馆藏：\n");
            p.append(externalSearchContext).append("\n\n");
        }

        p.append("【工作规则】\n");
        p.append("1. 推荐类问题优先使用系统推荐数据。\n");
        p.append("2. 外部或不确定的图书必须标注：\"【系统暂未收录】\"。\n");
        p.append("3. 不虚构馆藏、库存、借阅记录、评分、作者、出版信息或推荐依据。\n");
        p.append("4. 用户追问较短时，结合最近上下文理解。\n");
        p.append("5. 超出图书和阅读范围时，简短引导回相关话题。\n\n");

        p.append("【输出要求】\n");
        p.append("回复通常控制在300字以内。\n");
        p.append("可使用简洁 Markdown。\n");
        p.append("推荐多本书时使用以下格式：\n");
        p.append("馆内图书：**《书名》** - 作者\n");
        p.append("馆外补充：**【系统暂未收录】《书名》** - 作者\n");
        p.append("评分仅在系统数据明确提供时输出。\n");

        return p.toString();
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) return true;
        }
        return false;
    }

    private Map<String, String> createMessage(String role, String content) {
        Map<String, String> message = new HashMap<>();
        message.put("role", role);
        message.put("content", content);
        return message;
    }
}
