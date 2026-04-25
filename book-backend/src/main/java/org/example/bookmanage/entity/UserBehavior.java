// Backend source file for UserBehavior.
package org.example.bookmanage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.sql.Timestamp;

@Data
@TableName("user_behavior")
@Schema(description = "用户行为记录")
public class UserBehavior {
    @TableId(type = IdType.AUTO)
    @Schema(description = "自增主键")
    private Long id;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "图书ID")
    private Long bookId;

    @Schema(description = "行为类型(1:浏览,2:借阅,3:收藏,4:评分,5:评论)")
    private Integer behaviorType;

    @Schema(description = "创建时间")
    private Timestamp createTime;
}
