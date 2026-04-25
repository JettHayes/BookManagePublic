// Backend source file for SystemService.
package org.example.bookmanage.service;

import jakarta.annotation.Resource;
import org.example.bookmanage.DTO.ChartDataDTO;
import org.example.bookmanage.DTO.SystemStatsDTO;
import org.example.bookmanage.VO.ListVO;
import org.example.bookmanage.entity.BookCategory;
import org.example.bookmanage.mapper.BookCategoryMapper;
import org.example.bookmanage.mapper.BookMapper;
import org.example.bookmanage.mapper.BorrowRecordMapper;
import org.example.bookmanage.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class SystemService {
    private static final Logger logger = LoggerFactory.getLogger(SystemService.class);

    @Resource
    private BookMapper bookMapper;

    @Resource
    private BookCategoryMapper bookCategoryMapper;

    @Resource
    private BorrowRecordMapper borrowRecordMapper;

    @Resource
    private UserMapper userMapper;

    

    @Cacheable(value = "systemStats", key = "'stats'")
    public SystemStatsDTO getSystemStats() {
        logger.info("正在获取系统统计数据");

        Integer bookCount = Math.toIntExact(bookMapper.selectCount(null));
        Integer categoryCount = Math.toIntExact(bookCategoryMapper.selectCount(null));
        Integer borrowCount = Math.toIntExact(borrowRecordMapper.selectCount(null));
        Integer userCount = Math.toIntExact(userMapper.selectCount(null));

        return SystemStatsDTO.builder()
                .bookCount(bookCount)
                .categoryCount(categoryCount)
                .borrowCount(borrowCount)
                .userCount(userCount)
                .build();
    }

    

    @Cacheable(value = "chartData", key = "'categoryDist'")
    public ListVO<ChartDataDTO.CategoryItem> getCategoryDistribution() {
        logger.info("正在获取图书分类分布数据");

        List<Map<String, Object>> categoryData = bookMapper.selectCategoryDistribution();
        if (categoryData == null || categoryData.isEmpty()) {
            return new ListVO<>(Collections.emptyList());
        }

        Map<Long, Integer> categoryCountMap = categoryData.stream()
                .collect(Collectors.toMap(
                        item -> ((Number) item.get("categoryId")).longValue(),
                        item -> ((Number) item.get("bookCount")).intValue(),
                        Integer::sum,
                        LinkedHashMap::new
                ));

        List<BookCategory> allCategories = bookCategoryMapper.selectList(null);
        if (allCategories == null || allCategories.isEmpty()) {
            return new ListVO<>(Collections.emptyList());
        }

        Map<Long, List<BookCategory>> parentMap = allCategories.stream()
                .collect(Collectors.groupingBy(category ->
                        category.getParentId() == null ? 0L : category.getParentId()));

        List<ChartDataDTO.CategoryItem> items = parentMap.getOrDefault(0L, Collections.emptyList()).stream()
                .map(category -> buildCategoryTreeItem(category, parentMap, categoryCountMap))
                .filter(item -> item != null && item.getValue() != null && item.getValue() > 0)
                .collect(Collectors.toList());
        return new ListVO<>(items);
    }

    private ChartDataDTO.CategoryItem buildCategoryTreeItem(
            BookCategory category,
            Map<Long, List<BookCategory>> parentMap,
            Map<Long, Integer> categoryCountMap
    ) {
        List<ChartDataDTO.CategoryItem> children = parentMap.getOrDefault(category.getId(), Collections.emptyList())
                .stream()
                .map(child -> buildCategoryTreeItem(child, parentMap, categoryCountMap))
                .filter(item -> item != null && item.getValue() != null && item.getValue() > 0)
                .collect(Collectors.toList());

        int selfCount = categoryCountMap.getOrDefault(category.getId(), 0);
        int childrenCount = children.stream()
                .map(ChartDataDTO.CategoryItem::getValue)
                .filter(value -> value != null)
                .mapToInt(Integer::intValue)
                .sum();
        int totalCount = selfCount + childrenCount;

        if (totalCount <= 0) {
            return null;
        }

        return new ChartDataDTO.CategoryItem(category.getId(), category.getName(), totalCount, children);
    }

    

    public ChartDataDTO.BorrowTrendData getBorrowTrend() {
        logger.info("正在获取借阅趋势数据");

        List<String> months = getRecentMonths(12);
        List<Map<String, Object>> borrowData = borrowRecordMapper.selectMonthlyBorrowData();
        List<Map<String, Object>> returnData = borrowRecordMapper.selectMonthlyReturnData();

        List<Integer> borrowCounts = new ArrayList<>();
        List<Integer> returnCounts = new ArrayList<>();

        for (String month : months) {
            Optional<Map<String, Object>> borrowItem = borrowData == null ? Optional.empty() :
                    borrowData.stream().filter(item -> month.equals(item.get("month"))).findFirst();
            Optional<Map<String, Object>> returnItem = returnData == null ? Optional.empty() :
                    returnData.stream().filter(item -> month.equals(item.get("month"))).findFirst();

            borrowCounts.add(borrowItem.map(item -> ((Number) item.get("count")).intValue()).orElse(0));
            returnCounts.add(returnItem.map(item -> ((Number) item.get("count")).intValue()).orElse(0));
        }

        List<String> formattedMonths = months.stream()
                .map(month -> month.substring(0, 4) + "年" + month.substring(5) + "月")
                .collect(Collectors.toList());

        return ChartDataDTO.BorrowTrendData.builder()
                .months(formattedMonths)
                .borrowData(borrowCounts)
                .returnData(returnCounts)
                .build();
    }

    

    @Cacheable(value = "chartData", key = "'hotBooks'")
    public ListVO<ChartDataDTO.HotBookItem> getHotBooks() {
        logger.info("正在获取热门图书数据");

        List<Map<String, Object>> hotBooksData = bookMapper.selectHotBooks(10);
        if (hotBooksData == null || hotBooksData.isEmpty()) {
            return new ListVO<>(Collections.emptyList());
        }

        List<ChartDataDTO.HotBookItem> items = hotBooksData.stream()
                .map(item -> new ChartDataDTO.HotBookItem(
                        (String) item.get("title"),
                        ((Number) item.get("borrowCount")).intValue()
                ))
                .collect(Collectors.toList());
        return new ListVO<>(items);
    }

    

    @Cacheable(value = "chartData", key = "'topRated'")
    public ListVO<ChartDataDTO.TopRatedBookItem> getTopRatedBooks() {
        logger.info("正在获取高分图书数据");

        List<Map<String, Object>> topRatedBooksData = bookMapper.selectTopRatedBooks(10);
        if (topRatedBooksData == null || topRatedBooksData.isEmpty()) {
            return new ListVO<>(Collections.emptyList());
        }

        List<ChartDataDTO.TopRatedBookItem> items = topRatedBooksData.stream()
                .map(item -> {
                    Object ratingObj = item.get("rating");
                    double rating = ratingObj instanceof Number ? ((Number) ratingObj).doubleValue() : 0D;
                    return new ChartDataDTO.TopRatedBookItem((String) item.get("title"), rating);
                })
                .collect(Collectors.toList());
        return new ListVO<>(items);
    }

    

    @Cacheable(value = "chartData", key = "'borrowStatusDist'")
    public ListVO<ChartDataDTO.BorrowStatusItem> getBorrowStatusDistribution() {
        logger.info("正在获取借阅状态分布数据");

        List<Map<String, Object>> statusData = borrowRecordMapper.selectBorrowStatusDistribution();
        if (statusData == null || statusData.isEmpty()) {
            return new ListVO<>(Collections.emptyList());
        }

        Map<Integer, String> statusMap = new LinkedHashMap<>();
        statusMap.put(0, "已取消");
        statusMap.put(1, "待审核");
        statusMap.put(2, "借阅中");
        statusMap.put(3, "已归还");
        statusMap.put(4, "已逾期");
        statusMap.put(5, "审核拒绝");

        List<ChartDataDTO.BorrowStatusItem> items = statusData.stream()
                .map(item -> {
                    Integer status = ((Number) item.get("status")).intValue();
                    Integer count = ((Number) item.get("count")).intValue();
                    return new ChartDataDTO.BorrowStatusItem(statusMap.getOrDefault(status, "未知状态"), count);
                })
                .collect(Collectors.toList());
        return new ListVO<>(items);
    }

    

    @Cacheable(value = "chartData", key = "'categoryWordCloud'")
    public ListVO<ChartDataDTO.CategoryItem> getCategoryWordCloud() {
        logger.info("正在获取热门分类词云数据");

        List<Map<String, Object>> categoryWordCloudData = bookMapper.selectHotCategoryWordCloud(30);
        if (categoryWordCloudData == null || categoryWordCloudData.isEmpty()) {
            return new ListVO<>(Collections.emptyList());
        }

        List<ChartDataDTO.CategoryItem> items = categoryWordCloudData.stream()
                .map(item -> new ChartDataDTO.CategoryItem(
                        (String) item.get("categoryName"),
                        ((Number) item.get("borrowCount")).intValue()
                ))
                .collect(Collectors.toList());
        return new ListVO<>(items);
    }

    

    @Cacheable(value = "chartData", key = "'heatmap'")
    public ListVO<ChartDataDTO.HeatmapItem> getBorrowTimeHeatmap() {
        logger.info("正在获取借阅时间热力图数据");

        List<Map<String, Object>> heatmapData = borrowRecordMapper.selectBorrowTimeHeatmap();
        if (heatmapData == null || heatmapData.isEmpty()) {
            return new ListVO<>(Collections.emptyList());
        }

        List<ChartDataDTO.HeatmapItem> items = heatmapData.stream()
                .map(item -> {
                    Integer mysqlDay = ((Number) item.get("weekday")).intValue();
                    Integer weekday = mysqlDay - 1;
                    Integer hour = ((Number) item.get("hour")).intValue();
                    Integer count = ((Number) item.get("count")).intValue();
                    return new ChartDataDTO.HeatmapItem(weekday, hour, count);
                })
                .collect(Collectors.toList());
        return new ListVO<>(items);
    }

    

    @Cacheable(value = "chartData", key = "'userGrowthTrend'")
    public ChartDataDTO.UserGrowthTrendData getUserGrowthTrend() {
        logger.info("正在获取用户注册趋势");

        List<String> months = getRecentMonths(12);
        List<Map<String, Object>> registerData = userMapper.selectMonthlyRegisterData();

        List<Integer> newUserCounts = new ArrayList<>();
        for (String month : months) {
            Optional<Map<String, Object>> registerItem = registerData == null ? Optional.empty() :
                    registerData.stream().filter(item -> month.equals(item.get("month"))).findFirst();
            newUserCounts.add(registerItem.map(item -> ((Number) item.get("count")).intValue()).orElse(0));
        }

        List<String> formattedMonths = months.stream()
                .map(month -> month.substring(0, 4) + "年" + month.substring(5) + "月")
                .collect(Collectors.toList());

        return ChartDataDTO.UserGrowthTrendData.builder()
                .months(formattedMonths)
                .newUserData(newUserCounts)
                .build();
    }

    

    @Cacheable(value = "chartData", key = "'userActivityDistribution'")
    public ListVO<ChartDataDTO.UserActivitySegmentItem> getUserActivityDistribution() {
        logger.info("正在获取活跃用户分层");

        List<Map<String, Object>> rawData = borrowRecordMapper.selectUserBorrowFrequencyDistribution();
        Map<String, Integer> countMap = new LinkedHashMap<>();
        countMap.put("1次", 0);
        countMap.put("2-3次", 0);
        countMap.put("4-6次", 0);
        countMap.put("7-10次", 0);
        countMap.put("10次以上", 0);

        if (rawData != null) {
            for (Map<String, Object> item : rawData) {
                String segment = String.valueOf(item.get("segment"));
                Integer count = ((Number) item.getOrDefault("count", 0)).intValue();
                if (countMap.containsKey(segment)) {
                    countMap.put(segment, count);
                }
            }
        }

        List<ChartDataDTO.UserActivitySegmentItem> items = countMap.entrySet().stream()
                .map(entry -> new ChartDataDTO.UserActivitySegmentItem(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
        return new ListVO<>(items);
    }

    private List<String> getRecentMonths(int n) {
        List<String> months = new ArrayList<>();
        LocalDate date = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");

        months.add(date.format(formatter));
        for (int i = 1; i < n; i++) {
            date = date.minusMonths(1);
            months.add(0, date.format(formatter));
        }
        return months;
    }
}
