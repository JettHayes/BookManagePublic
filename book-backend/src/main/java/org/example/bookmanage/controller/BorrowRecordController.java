// Backend source file for BorrowRecordController.
package org.example.bookmanage.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.example.bookmanage.DTO.BorrowDTO;
import org.example.bookmanage.VO.BorrowRecordVO;
import org.example.bookmanage.common.Result;
import org.example.bookmanage.service.BorrowRecordService;
import org.example.bookmanage.util.AuthUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "借阅管理接口")
@RestController
@RequestMapping("/borrow")
public class BorrowRecordController {
    @Resource
    private BorrowRecordService borrowRecordService;
    
    @Operation(summary = "借阅图书")
    @PostMapping("/book")
    public Result<?> borrowBook(@RequestParam Long userId, @RequestBody @Valid BorrowDTO borrowDTO) {
        Long actingUserId = AuthUtils.resolveActingUserId(userId);
        BorrowRecordVO borrowRecord = borrowRecordService.borrowBook(actingUserId, borrowDTO);
        return Result.success(borrowRecord);
    }
    
    @Operation(summary = "归还图书")
    @PostMapping("/return")
    public Result<?> returnBook(@RequestParam Long userId, @RequestBody BorrowDTO borrowDTO) {
        if (borrowDTO.getId() == null) {
            return Result.error("借阅记录ID不能为空");
        }
        Long actingUserId = AuthUtils.resolveActingUserId(userId);
        BorrowRecordVO borrowRecord = borrowRecordService.returnBook(actingUserId, borrowDTO.getId());
        return Result.success(borrowRecord);
    }
    
    @Operation(summary = "续借图书")
    @PostMapping("/renew")
    public Result<?> renewBook(@RequestParam Long userId, @RequestBody BorrowDTO borrowDTO) {
        if (borrowDTO.getId() == null) {
            return Result.error("借阅记录ID不能为空");
        }
        Long actingUserId = AuthUtils.resolveActingUserId(userId);
        BorrowRecordVO borrowRecord = borrowRecordService.renewBook(actingUserId, borrowDTO.getId());
        return Result.success(borrowRecord);
    }

    @Operation(summary = "取消借阅")
    @PostMapping("/cancel")
    public Result<?> cancelBorrow(@RequestParam Long userId, @RequestBody BorrowDTO borrowDTO) {
        if (borrowDTO.getId() == null) {
            return Result.error("借阅记录ID不能为空");
        }
        Long actingUserId = AuthUtils.resolveActingUserId(userId);
        BorrowRecordVO borrowRecord = borrowRecordService.cancelBorrow(actingUserId, borrowDTO.getId());
        return Result.success(borrowRecord);
    }
    
    @Operation(summary = "查询用户借阅记录")
    @GetMapping("/user/records")
    public Result<?> getUserBorrowRecords(
            @RequestParam Long userId,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") Integer currentPage,
            @RequestParam(defaultValue = "10") Integer size) {
        Long actingUserId = AuthUtils.resolveActingUserId(userId);
        return Result.success(borrowRecordService.getUserBorrowRecords(actingUserId, status, currentPage, size));
    }
    
    @Operation(summary = "查询借阅记录详情")
    @GetMapping("/{id}")
    public Result<?> getBorrowRecordById(@PathVariable Long id) {
        return Result.success(borrowRecordService.getBorrowRecordById(id, AuthUtils.requireCurrentUser()));
    }
    
    @Operation(summary = "管理员查询所有借阅记录")
    @GetMapping("/admin/records")
    public Result<?> getAllBorrowRecords(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Long bookId,
            @RequestParam(required = false) String bookTitle,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") Integer currentPage,
            @RequestParam(defaultValue = "10") Integer size) {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        return Result.success(borrowRecordService.getAllBorrowRecords(userId, username, bookId, bookTitle, status, currentPage, size));
    }
    
    @Operation(summary = "检查并更新逾期状态")
    @PostMapping("/check-overdue")
    public Result<?> checkAndUpdateOverdueStatus() {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        borrowRecordService.checkAndUpdateOverdueStatus();
        return Result.success();
    }

    @Operation(summary = "审批借阅申请")
    @PostMapping("/approve")
    public Result<?> approveBook(@RequestBody @Valid BorrowDTO borrowDTO) {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        BorrowRecordVO borrowRecord = borrowRecordService.approveBook(borrowDTO.getId());
        return Result.success(borrowRecord);
    }

    @Operation(summary = "拒绝借阅申请")
    @PostMapping("/reject")
    public Result<?> rejectBook(@RequestBody @Valid BorrowDTO borrowDTO) {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        BorrowRecordVO borrowRecord = borrowRecordService.rejectBook(borrowDTO.getId());
        return Result.success(borrowRecord);
    }

    @Operation(summary = "获取用户即将到期的借阅记录")
    @GetMapping("/soon-to-expire")
    public Result<?> getSoonToExpireBorrows(
            @RequestParam Long userId,
            @RequestParam(required = false) Integer daysThreshold) {
        Long actingUserId = AuthUtils.resolveActingUserId(userId);
        List<BorrowRecordVO> records = borrowRecordService.getSoonToExpireBorrows(actingUserId, daysThreshold);
        return Result.success(records);
    }

    @Operation(summary = "获取用户已逾期的借阅记录")
    @GetMapping("/overdue")
    public Result<?> getOverdueBorrows(@RequestParam Long userId) {
        Long actingUserId = AuthUtils.resolveActingUserId(userId);
        List<BorrowRecordVO> records = borrowRecordService.getOverdueBorrows(actingUserId);
        return Result.success(records);
    }
} 
