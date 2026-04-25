// Backend source file for SysConfig.
package org.example.bookmanage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.sql.Timestamp;

@Data
@Schema(description = "系统配置实体类")
public class SysConfig {
    @TableId(type = IdType.AUTO)
    @Schema(description = "自增主键")
    private Integer id;
    
    @Schema(description = "配置键")
    private String configKey;
    
    @Schema(description = "配置值")
    private String configValue;
    
    @Schema(description = "描述")
    private String description;
    
    @Schema(description = "创建时间")
    private Timestamp createTime;
    
    @Schema(description = "更新时间")
    private Timestamp updateTime;
} 