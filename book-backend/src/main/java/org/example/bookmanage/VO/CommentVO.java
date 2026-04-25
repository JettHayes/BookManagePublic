// Backend source file for CommentVO.
package org.example.bookmanage.VO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.sql.Timestamp;
import java.util.List;

@Data
@Schema(description = "评论视图对象")
public class CommentVO {
    @Schema(description = "自增主键")
    private Long id;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "图书ID")
    private Long bookId;

    @Schema(description = "父评论ID(回复)")
    private Long parentId;

    @Schema(description = "评论内容")
    private String content;

    @Schema(description = "状态(0:已删除,1:正常)")
    private Integer status;

    @Schema(description = "创建时间")
    private Timestamp createTime;

    @Schema(description = "更新时间")
    private Timestamp updateTime;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "用户头像")
    private String avatar;

    @Schema(description = "书名")
    private String bookTitle;

    @Schema(description = "图书封面")
    private String bookCover;

    @Schema(description = "回复列表")
    private List<CommentVO> replies;
}
