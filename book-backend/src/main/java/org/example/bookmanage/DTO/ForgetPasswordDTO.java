// Backend source file for ForgetPasswordDTO.
package org.example.bookmanage.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "忘记密码数据传输对象")
public class ForgetPasswordDTO {

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "用户ID")
    private Long userId;

    @NotBlank(message = "新密码不能为空")
    @Schema(description = "新密码")
    private String newPassword;
}
