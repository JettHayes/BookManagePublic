// Backend source file for ChartDataDTO.
package org.example.bookmanage.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Schema(description = "图表数据 DTO")
public class ChartDataDTO {

    public static ChartDataDTOBuilder builder() {
        return new ChartDataDTOBuilder();
    }

    public static class ChartDataDTOBuilder {
        public ChartDataDTO build() {
            return new ChartDataDTO();
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "分类分布数据项")
    public static class CategoryItem {
        @Schema(description = "分类 ID")
        private Long id;

        @Schema(description = "分类名称")
        private String name;

        @Schema(description = "图书数量")
        private Integer value;

        @Schema(description = "子分类列表")
        private List<CategoryItem> children;

        public CategoryItem(String name, Integer value) {
            this.name = name;
            this.value = value;
        }

        public CategoryItem(Long id, String name, Integer value) {
            this.id = id;
            this.name = name;
            this.value = value;
        }
    }

    @Data
    @Schema(description = "借阅趋势数据")
    public static class BorrowTrendData {
        @Schema(description = "月份")
        private List<String> months;

        @Schema(description = "借出数据")
        private List<Integer> borrowData;

        @Schema(description = "归还数据")
        private List<Integer> returnData;

        public BorrowTrendData() {
        }

        public BorrowTrendData(List<String> months, List<Integer> borrowData, List<Integer> returnData) {
            this.months = months;
            this.borrowData = borrowData;
            this.returnData = returnData;
        }

        public static BorrowTrendDataBuilder builder() {
            return new BorrowTrendDataBuilder();
        }

        public static class BorrowTrendDataBuilder {
            private List<String> months;
            private List<Integer> borrowData;
            private List<Integer> returnData;

            public BorrowTrendDataBuilder months(List<String> months) {
                this.months = months;
                return this;
            }

            public BorrowTrendDataBuilder borrowData(List<Integer> borrowData) {
                this.borrowData = borrowData;
                return this;
            }

            public BorrowTrendDataBuilder returnData(List<Integer> returnData) {
                this.returnData = returnData;
                return this;
            }

            public BorrowTrendData build() {
                return new BorrowTrendData(months, borrowData, returnData);
            }
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "热门图书数据项")
    public static class HotBookItem {
        @Schema(description = "图书名称")
        private String name;

        @Schema(description = "借阅次数")
        private Integer count;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "高分图书项")
    public static class TopRatedBookItem {
        @Schema(description = "图书名称")
        private String name;

        @Schema(description = "评分")
        private Double rating;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "借阅状态数据项")
    public static class BorrowStatusItem {
        @Schema(description = "状态名称")
        private String name;

        @Schema(description = "数量")
        private Integer value;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "借阅时间热力图数据")
    public static class HeatmapItem {
        @Schema(description = "星期索引 (0=周日, 6=周六)")
        private Integer weekday;

        @Schema(description = "小时 (0-23)")
        private Integer hour;

        @Schema(description = "借阅次数")
        private Integer count;
    }

    @Data
    @Schema(description = "用户注册趋势数据")
    public static class UserGrowthTrendData {
        @Schema(description = "月份")
        private List<String> months;

        @Schema(description = "新增用户数")
        private List<Integer> newUserData;

        public UserGrowthTrendData() {
        }

        public UserGrowthTrendData(List<String> months, List<Integer> newUserData) {
            this.months = months;
            this.newUserData = newUserData;
        }

        public static UserGrowthTrendDataBuilder builder() {
            return new UserGrowthTrendDataBuilder();
        }

        public static class UserGrowthTrendDataBuilder {
            private List<String> months;
            private List<Integer> newUserData;

            public UserGrowthTrendDataBuilder months(List<String> months) {
                this.months = months;
                return this;
            }

            public UserGrowthTrendDataBuilder newUserData(List<Integer> newUserData) {
                this.newUserData = newUserData;
                return this;
            }

            public UserGrowthTrendData build() {
                return new UserGrowthTrendData(months, newUserData);
            }
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "活跃用户分层数据项")
    public static class UserActivitySegmentItem {
        @Schema(description = "分层名称")
        private String name;

        @Schema(description = "用户数")
        private Integer value;
    }
}
