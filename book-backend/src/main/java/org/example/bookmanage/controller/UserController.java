// Backend source file for UserController.
package org.example.bookmanage.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.example.bookmanage.DTO.ForgetCodeSendDTO;
import org.example.bookmanage.DTO.ForgetPasswordDTO;
import org.example.bookmanage.DTO.ForgetResetDTO;
import org.example.bookmanage.DTO.UserRegisterDTO;
import org.example.bookmanage.VO.UserVO;
import org.example.bookmanage.common.Result;
import org.example.bookmanage.entity.User;
import org.example.bookmanage.DTO.UserLoginDTO;
import org.example.bookmanage.DTO.UserPasswordUpdateDTO;
import org.example.bookmanage.exception.ServiceException;
import org.example.bookmanage.service.ForgetPasswordCodeService;
import org.example.bookmanage.service.CaptchaService;
import org.example.bookmanage.service.MailService;
import org.example.bookmanage.service.UserService;
import org.example.bookmanage.util.AuthUtils;
import org.example.bookmanage.util.JwtTokenUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@Tag(name="用户管理接口")
@RestController
@RequestMapping("/user")
public class UserController {
    private static final Logger LOGGER = LoggerFactory.getLogger(UserController.class);

    @Resource
    private UserService userService;

    @Resource
    private ForgetPasswordCodeService forgetPasswordCodeService;

    @Resource
    private MailService mailService;

    @Resource
    private CaptchaService captchaService;

    @Operation(summary = "获取当前登录用户信息")
    @GetMapping("/current")
    public Result<?> getCurrentUser() {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("获取当前用户信息失败，请确保已登录");
        }
        return Result.success(userService.toVO(currentUser));
    }

    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public Result<?> register(@RequestBody @Valid UserRegisterDTO registerDTO, HttpServletRequest request) {
        captchaService.requireValidToken(registerDTO.getCaptchaToken(), request.getRemoteAddr());
        Long userId = userService.register(registerDTO);
        return Result.success("注册成功", userId);
    }

    @Operation(summary = "根据id获取用户信息")
    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        AuthUtils.requireAdmin(AuthUtils.requireCurrentUser());
        return Result.success(userService.getUserVOById(id));
    }

    @Operation(summary = "根据username获取用户信息")
    @GetMapping("/username/{username}")
    public Result<?> getUserByUsername(@PathVariable String username) {
        AuthUtils.requireAdmin(AuthUtils.requireCurrentUser());
        return Result.success(userService.getUserVOByUsername(username));
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Result<?> login(@RequestBody @Valid UserLoginDTO loginDTO, HttpServletRequest request) {
        captchaService.requireValidToken(loginDTO.getCaptchaToken(), request.getRemoteAddr());
        User user = new User();
        user.setUsername(loginDTO.getUsername());
        user.setPassword(loginDTO.getPassword());
        UserVO loginUser = userService.login(user);
        return Result.success(loginUser);
    }

    @Operation(summary = "修改个人信息")
    @PutMapping("/profile/{id}")
    public Result<?> updateProfile(@PathVariable Long id, @RequestBody User user) {
        AuthUtils.requireSelfOrAdmin(AuthUtils.requireCurrentUser(), id);
        User updateUser = new User();
        updateUser.setName(user.getName());
        updateUser.setPhone(user.getPhone());
        updateUser.setEmail(user.getEmail());
        updateUser.setAvatar(user.getAvatar());

        if (user.getEmail() != null) {
            updateUser.setEmail(user.getEmail());
        }

        userService.updateUser(id, updateUser);
        return Result.success("个人信息修改成功");
    }

    @Operation(summary = "密码修改")
    @PutMapping("/password/{id}")
    public Result<?> updatePassword(@PathVariable Long id, @RequestBody @Valid UserPasswordUpdateDTO userPasswordUpdate) {
        AuthUtils.requireSelfOrAdmin(AuthUtils.requireCurrentUser(), id);
        userService.updatePassword(id, userPasswordUpdate);
        return Result.success("密码修改成功");
    }

    @Operation(summary = "管理员-按用户ID重置密码")
    @PostMapping("/forget")
    public Result<?> forgetPassword(@RequestBody @Valid ForgetPasswordDTO dto) {
        AuthUtils.requireAdmin(AuthUtils.requireCurrentUser());
        if (dto.getUserId() == null) {
            return Result.error("请提供用户ID");
        }
        userService.resetPasswordById(dto.getUserId(), dto.getNewPassword());
        return Result.success("密码重置成功");
    }

    @Operation(summary = "忘记密码-发送邮箱验证码")
    @PostMapping("/forget/send-code")
    public Result<?> sendForgetCode(@RequestBody @Valid ForgetCodeSendDTO dto, HttpServletRequest request) {
        captchaService.requireValidToken(dto.getCaptchaToken(), request.getRemoteAddr());
        String email = dto.getEmail().trim();
        if (!userService.existsByEmail(email)) {
            
            return Result.success("若邮箱已注册，验证码已发送，请查收邮箱");
        }
        String code = forgetPasswordCodeService.generateAndStore(email);
        mailService.sendForgetPasswordCode(email, code, forgetPasswordCodeService.getTtlMinutes());
        return Result.success("验证码已发送，请查收邮箱");
    }

    @Operation(summary = "忘记密码-校验验证码并重置密码")
    @PostMapping("/forget/reset")
    public Result<?> resetForgetPassword(@RequestBody @Valid ForgetResetDTO dto, HttpServletRequest request) {
        captchaService.requireValidToken(dto.getCaptchaToken(), request.getRemoteAddr());
        if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
            throw new ServiceException("两次输入的密码不一致");
        }
        String email = dto.getEmail().trim();
        forgetPasswordCodeService.verify(email, dto.getCode());
        userService.resetPasswordByEmail(email, dto.getNewPassword());
        return Result.success("密码重置成功");
    }

    @Operation(summary = "分页查询用户")
    @GetMapping("/page")
    public Result<?> getUsersByPage(
            @RequestParam(defaultValue = "") String username,
            @RequestParam(defaultValue = "") String sex,
            @RequestParam(defaultValue = "") String name,
            @RequestParam(defaultValue = "") String roleType,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") Integer currentPage,
            @RequestParam(defaultValue = "10") Integer size) {
        AuthUtils.requireAdmin(AuthUtils.requireCurrentUser());
        Page<UserVO> page = userService.getUsersByPage(username, sex, name, roleType, status, currentPage, size);
        return Result.success(page);
    }

    @Operation(summary = "根据角色获取用户列表")
    @GetMapping("/role/{roleType}")
    public Result<?> getUserByRole(@PathVariable String roleType) {
        AuthUtils.requireAdmin(AuthUtils.requireCurrentUser());
        List<UserVO> users = userService.getUserByRole(roleType);
        return Result.success(users);
    }

    @Operation(summary = "批量删除用户")
    @PostMapping("/batch-delete")
    public Result<?> deleteBatch(@RequestBody Map<String, List<Integer>> params) {
        AuthUtils.requireAdmin(AuthUtils.requireCurrentUser());
        List<Integer> ids = params.get("ids");
        if (ids == null || ids.isEmpty()) {
            return Result.error("未选择要删除的用户");
        }

        userService.deleteBatch(ids);
        return Result.success("批量删除成功");
    }

    @Operation(summary = "获取所有用户")
    @GetMapping("/all")
    public Result<?> getUserList() {
        AuthUtils.requireAdmin(AuthUtils.requireCurrentUser());
        List<UserVO> list = userService.getUserList();
        return Result.success(list);
    }

    @Operation(summary = "创建新用户")
    @PostMapping("/add")
    public Result<?> createUser(@RequestBody @Valid User user) {
        AuthUtils.requireAdmin(AuthUtils.requireCurrentUser());
        userService.createUser(user);
        return Result.success("创建成功");
    }

    @Operation(summary = "更新用户信息")
    @PutMapping("/{id}")
    public Result<?> updateUser(@PathVariable Long id, @RequestBody User user) {
        AuthUtils.requireAdmin(AuthUtils.requireCurrentUser());
        userService.updateUser(id, user);
        return Result.success("更新成功");
    }

    @Operation(summary = "根据id删除用户")
    @DeleteMapping("/delete/{id}")
    public Result<?> deleteUserById(@PathVariable Long id) {
        AuthUtils.requireAdmin(AuthUtils.requireCurrentUser());
        userService.deleteUserById(id);
        return Result.success("删除成功");
    }

    @Operation(summary = "更新用户状态")
    @PutMapping("/{id}/status")
    public Result<?> updateUserStatus(@PathVariable Long id, @RequestParam Integer status) {
        AuthUtils.requireAdmin(AuthUtils.requireCurrentUser());
        User user = new User();
        user.setStatus(status);
        userService.updateUser(id, user);
        return Result.success("状态更新成功");
    }

}
