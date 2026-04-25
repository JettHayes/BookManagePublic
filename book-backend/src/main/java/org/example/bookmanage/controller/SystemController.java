// Backend source file for SystemController.
package org.example.bookmanage.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.example.bookmanage.DTO.ChartDataDTO;
import org.example.bookmanage.DTO.SystemStatsDTO;
import org.example.bookmanage.common.Result;
import org.example.bookmanage.service.SystemService;
import org.example.bookmanage.util.AuthUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "系统管理接口")
@RestController
@RequestMapping("/system")
public class SystemController {

    private static final Logger LOGGER = LoggerFactory.getLogger(SystemController.class);

    @Resource
    private SystemService systemService;

    @Operation(summary = "获取系统统计数据")
    @GetMapping("/stats")
    public Result<SystemStatsDTO> getSystemStats() {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        LOGGER.info("获取系统统计数据");
        return Result.success(systemService.getSystemStats());
    }

    @Operation(summary = "获取图书分类分布数据")
    @GetMapping("/chart/category-distribution")
    public Result<List<ChartDataDTO.CategoryItem>> getCategoryDistribution() {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        LOGGER.info("获取图书分类分布数据");
        return Result.success(systemService.getCategoryDistribution().getItems());
    }

    @Operation(summary = "获取借阅趋势数据")
    @GetMapping("/chart/borrow-trend")
    public Result<ChartDataDTO.BorrowTrendData> getBorrowTrend() {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        LOGGER.info("获取借阅趋势数据");
        return Result.success(systemService.getBorrowTrend());
    }

    @Operation(summary = "获取高分图书数据")
    @GetMapping("/chart/top-rated-books")
    public Result<List<ChartDataDTO.TopRatedBookItem>> getTopRatedBooks() {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        LOGGER.info("获取高分图书数据");
        return Result.success(systemService.getTopRatedBooks().getItems());
    }

    @Operation(summary = "获取热门图书数据")
    @GetMapping("/chart/hot-books")
    public Result<List<ChartDataDTO.HotBookItem>> getHotBooks() {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        LOGGER.info("获取热门图书数据");
        return Result.success(systemService.getHotBooks().getItems());
    }

    @Operation(summary = "获取借阅状态分布数据")
    @GetMapping("/chart/borrow-status")
    public Result<List<ChartDataDTO.BorrowStatusItem>> getBorrowStatusDistribution() {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        LOGGER.info("获取借阅状态分布数据");
        return Result.success(systemService.getBorrowStatusDistribution().getItems());
    }

    @Operation(summary = "获取热门分类词云数据")
    @GetMapping("/chart/word-cloud")
    public Result<List<ChartDataDTO.CategoryItem>> getCategoryWordCloud() {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        LOGGER.info("获取热门分类词云数据");
        return Result.success(systemService.getCategoryWordCloud().getItems());
    }

    @Operation(summary = "获取借阅时间热力图数据")
    @GetMapping("/chart/heatmap")
    public Result<List<ChartDataDTO.HeatmapItem>> getBorrowTimeHeatmap() {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        LOGGER.info("获取借阅时间热力图数据");
        return Result.success(systemService.getBorrowTimeHeatmap().getItems());
    }

    @Operation(summary = "获取用户注册趋势")
    @GetMapping("/chart/user-growth")
    public Result<ChartDataDTO.UserGrowthTrendData> getUserGrowthTrend() {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        LOGGER.info("获取用户注册趋势");
        return Result.success(systemService.getUserGrowthTrend());
    }

    @Operation(summary = "获取活跃用户分层")
    @GetMapping("/chart/user-activity-distribution")
    public Result<List<ChartDataDTO.UserActivitySegmentItem>> getUserActivityDistribution() {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        LOGGER.info("获取活跃用户分层");
        return Result.success(systemService.getUserActivityDistribution().getItems());
    }
}
