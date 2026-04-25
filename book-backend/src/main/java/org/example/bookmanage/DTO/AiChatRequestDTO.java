// Backend source file for AiChatRequestDTO.
package org.example.bookmanage.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "AI对话请求数据传输对象")
public class AiChatRequestDTO {
    @Schema(description = "用户消息内容")
    private String message;
    
    @Schema(description = "用户ID")
    private Long userId;
    
    @Schema(description = "历史会话内容（JSON）")
    private String history;
    
    @Schema(description = "是否开启深度思考")
    private Boolean thinking = false;

    @Schema(description = "是否开启联网搜索")
    private Boolean webSearch = false;
}
