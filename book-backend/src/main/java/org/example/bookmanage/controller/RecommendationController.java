// Backend source file for RecommendationController.
package org.example.bookmanage.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.example.bookmanage.DTO.RecommendationDTO;
import org.example.bookmanage.common.Result;
import org.example.bookmanage.service.RecommendationService;
import org.example.bookmanage.util.AuthUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name="图书推荐接口")
@RestController
@RequestMapping("/recommendation")
public class RecommendationController {
    @Resource
    private RecommendationService recommendationService;
    
    @Operation(summary = "获取基于用户协同过滤的推荐")
    @GetMapping("/user-cf")
    public Result<?> getUserCFRecommendations(
            @RequestParam Long userId,
            @RequestParam(required = false, defaultValue = "10") Integer limit) {
        Long uid = AuthUtils.resolveRecommendationUserId(userId);
        return Result.success(recommendationService.getUserCFRecommendations(uid, limit).getItems());
    }
    
    @Operation(summary = "获取基于物品协同过滤的推荐")
    @GetMapping("/item-cf")
    public Result<?> getItemCFRecommendations(
            @RequestParam Long userId,
            @RequestParam(required = false, defaultValue = "10") Integer limit) {
        Long uid = AuthUtils.resolveRecommendationUserId(userId);
        return Result.success(recommendationService.getItemCFRecommendations(uid, limit).getItems());
    }
    
    @Operation(summary = "获取基于内容的推荐")
    @GetMapping("/content-based")
    public Result<?> getContentBasedRecommendations(
            @RequestParam Long userId,
            @RequestParam(required = false, defaultValue = "10") Integer limit) {
        Long uid = AuthUtils.resolveRecommendationUserId(userId);
        return Result.success(recommendationService.getContentBasedRecommendations(uid, limit).getItems());
    }
    
    @Operation(summary = "获取热门图书推荐")
    @GetMapping("/hot")
    public Result<?> getHotRecommendations(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false, defaultValue = "10") Integer limit) {
        Long uid = AuthUtils.resolveOptionalRecommendationUserId(userId);
        List<RecommendationDTO> recommendations = recommendationService.getHotRecommendations(uid, limit);
        return Result.success(recommendations);
    }
    
    @Operation(summary = "获取新书推荐")
    @GetMapping("/new")
    public Result<?> getNewRecommendations(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false, defaultValue = "10") Integer limit) {
        Long uid = AuthUtils.resolveOptionalRecommendationUserId(userId);
        List<RecommendationDTO> recommendations = recommendationService.getNewRecommendations(uid, limit);
        return Result.success(recommendations);
    }
    
    @Operation(summary = "获取混合推荐")
    @GetMapping("/hybrid")
    public Result<?> getHybridRecommendations(
            @RequestParam Long userId,
            @RequestParam(required = false, defaultValue = "12") Integer limit) {
        Long uid = AuthUtils.resolveRecommendationUserId(userId);
        List<RecommendationDTO> recommendations = recommendationService.getHybridRecommendations(uid, limit);
        return Result.success(recommendations);
    }
    
    @Operation(summary = "获取相似图书推荐")
    @GetMapping("/similar")
    public Result<?> getSimilarBookRecommendations(
            @RequestParam Long bookId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false, defaultValue = "6") Integer limit) {
        Long uid = AuthUtils.resolveOptionalRecommendationUserId(userId);
        List<RecommendationDTO> recommendations = recommendationService.getSimilarBookRecommendations(bookId, uid, limit);
        return Result.success(recommendations);
    }
} 