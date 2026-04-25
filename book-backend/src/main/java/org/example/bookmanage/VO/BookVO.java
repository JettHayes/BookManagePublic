// Backend source file for BookVO.
package org.example.bookmanage.VO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;

@Data
@Schema(description = "图书视图对象")
public class BookVO {
    @Schema(description = "图书ID")
    private Long id;

    @Schema(description = "ISBN编号")
    private String isbn;

    @Schema(description = "图书标题")
    private String title;

    @Schema(description = "作者")
    private String author;

    @Schema(description = "出版社")
    private String publisher;

    @Schema(description = "出版日期")
    private Date publishDate;

    @Schema(description = "分类ID")
    private Long categoryId;

    @Schema(description = "图书描述")
    private String description;

    @Schema(description = "封面图片URL")
    private String coverUrl;

    @Schema(description = "库存数量")
    private Integer stock;

    @Schema(description = "被借阅次数")
    private Integer borrowedCount;

    @Schema(description = "被收藏次数")
    private Integer collectionCount;

    @Schema(description = "平均评分")
    private BigDecimal avgScore;

    @Schema(description = "状态(0:下架,1:上架)")
    private Integer status;

    @Schema(description = "创建时间")
    private Timestamp createTime;

    @Schema(description = "更新时间")
    private Timestamp updateTime;

    @Schema(description = "分类名称")
    private String categoryName;
}
