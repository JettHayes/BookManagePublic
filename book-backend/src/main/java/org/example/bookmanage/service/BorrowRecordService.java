// Backend source file for BorrowRecordService.
package org.example.bookmanage.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.example.bookmanage.DTO.BorrowDTO;
import org.example.bookmanage.VO.BorrowRecordVO;
import org.example.bookmanage.constant.RoleConstant;
import org.example.bookmanage.entity.Book;
import org.example.bookmanage.entity.BorrowRecord;
import org.example.bookmanage.entity.User;
import org.example.bookmanage.enumClass.BorrowStatus;
import org.example.bookmanage.exception.ServiceException;
import org.example.bookmanage.mapper.BookMapper;
import org.example.bookmanage.mapper.BorrowRecordMapper;
import org.example.bookmanage.mapper.UserMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Calendar;
import java.util.List;

@Service
public class BorrowRecordService {
    @Resource
    private BorrowRecordMapper borrowRecordMapper;
    
    @Resource
    private BookMapper bookMapper;
    
    @Resource
    private UserMapper userMapper;
    
    @Resource
    private SysConfigService configService;
    
    @Resource
    private UserBehaviorService userBehaviorService;
    
    

    @CacheEvict(value = {"systemStats", "chartData", "hotBooks"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BorrowRecordVO borrowBook(Long userId, BorrowDTO borrowDTO) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new ServiceException("用户不存在");
        }
        
        Book book = bookMapper.selectById(borrowDTO.getBookId());
        if (book == null) {
            throw new ServiceException("图书不存在");
        }
        
        if (book.getStatus() != 1) {
            throw new ServiceException("图书已下架，无法借阅");
        }
        
        if (book.getStock() <= 0) {
            throw new ServiceException("图书库存不足，无法借阅");
        }
        
        LambdaQueryWrapper<BorrowRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BorrowRecord::getUserId, userId)
                .eq(BorrowRecord::getBookId, borrowDTO.getBookId())
                .in(BorrowRecord::getStatus, 
                    BorrowStatus.PENDING_APPROVAL.getValue(), 
                    BorrowStatus.OVERDUE.getValue(),
                    BorrowStatus.BORROWING.getValue());
        if (borrowRecordMapper.selectCount(queryWrapper) > 0) {
            throw new ServiceException("您已有该图书的借阅申请或已借阅该图书，无法重复借阅");
        }
        
        int maxBorrowBooks = Integer.parseInt(configService.getConfigValue("borrow.max_books", "5"));
        queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BorrowRecord::getUserId, userId)
                .in(BorrowRecord::getStatus, 
                    BorrowStatus.PENDING_APPROVAL.getValue(), 
                    BorrowStatus.OVERDUE.getValue(),
                    BorrowStatus.BORROWING.getValue());
        if (borrowRecordMapper.selectCount(queryWrapper) >= maxBorrowBooks) {
            throw new ServiceException("您的借阅申请或借阅数量已达上限，无法继续借阅");
        }
        
        int borrowDays = borrowDTO.getDays() != null ? borrowDTO.getDays() : 
                Integer.parseInt(configService.getConfigValue("borrow.max_days", "30"));
        
        BorrowRecord borrowRecord = new BorrowRecord();
        borrowRecord.setUserId(userId);
        borrowRecord.setBookId(borrowDTO.getBookId());
        borrowRecord.setBorrowTime(Timestamp.valueOf(LocalDateTime.now()));
        
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DATE, borrowDays);
        borrowRecord.setPlanReturnTime(new Timestamp(calendar.getTimeInMillis()));
        
        borrowRecord.setRenewCount(0);
        borrowRecord.setStatus(BorrowStatus.PENDING_APPROVAL.getValue());
        
        borrowRecordMapper.insert(borrowRecord);
        
        book.setStock(book.getStock() - 1);
        bookMapper.updateById(book);
        
        userBehaviorService.recordBehavior(userId, borrowDTO.getBookId(), 2);
        
        BorrowRecordVO vo = toVO(borrowRecord);
        vo.setBookTitle(book.getTitle());
        vo.setCoverUrl(book.getCoverUrl());
        vo.setAuthor(book.getAuthor());
        return vo;
    }
    
    

    @CacheEvict(value = {"systemStats", "chartData", "hotBooks"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BorrowRecordVO returnBook(Long userId, Long borrowId) {
        BorrowRecord borrowRecord = borrowRecordMapper.selectById(borrowId);
        if (borrowRecord == null) {
            throw new ServiceException("借阅记录不存在");
        }
        
        if (!borrowRecord.getUserId().equals(userId)) {
            throw new ServiceException("无权操作此借阅记录");
        }
        
        if (borrowRecord.getStatus() != BorrowStatus.BORROWING.getValue() &&
            borrowRecord.getStatus() != BorrowStatus.OVERDUE.getValue()) {
            throw new ServiceException("该图书尚未借出或已归还，无需归还");
        }
        
        borrowRecord.setActualReturnTime(Timestamp.valueOf(LocalDateTime.now()));
        borrowRecord.setStatus(BorrowStatus.RETURNED.getValue());
        borrowRecordMapper.updateById(borrowRecord);
        
        Book book = bookMapper.selectById(borrowRecord.getBookId());
        if (book != null) {
            book.setStock(book.getStock() + 1);
            bookMapper.updateById(book);
        }
        
        return toVO(borrowRecord);
    }
    
    

    @Transactional(rollbackFor = Exception.class)
    public BorrowRecordVO renewBook(Long userId, Long borrowId) {
        BorrowRecord borrowRecord = borrowRecordMapper.selectById(borrowId);
        if (borrowRecord == null) {
            throw new ServiceException("借阅记录不存在");
        }
        
        if (!borrowRecord.getUserId().equals(userId)) {
            throw new ServiceException("无权操作此借阅记录");
        }
        
        if (borrowRecord.getStatus() != BorrowStatus.BORROWING.getValue()) {
            throw new ServiceException("只有借阅中的图书才能续借");
        }
        
        int maxRenew = Integer.parseInt(configService.getConfigValue("borrow.max_renew", "2"));
        if (borrowRecord.getRenewCount() >= maxRenew) {
            throw new ServiceException("续借次数已达上限，无法继续续借");
        }
        
        int borrowDays = Integer.parseInt(configService.getConfigValue("borrow.max_days", "30"));
        
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(borrowRecord.getPlanReturnTime().getTime());
        calendar.add(Calendar.DATE, borrowDays);
        borrowRecord.setPlanReturnTime(new Timestamp(calendar.getTimeInMillis()));
        
        borrowRecord.setRenewCount(borrowRecord.getRenewCount() + 1);
        borrowRecordMapper.updateById(borrowRecord);
        
        return toVO(borrowRecord);
    }
    
    

    @Transactional(rollbackFor = Exception.class)
    public BorrowRecordVO cancelBorrow(Long userId, Long borrowId) {
        BorrowRecord borrowRecord = borrowRecordMapper.selectById(borrowId);
        if (borrowRecord == null) {
            throw new ServiceException("借阅记录不存在");
        }
        
        if (!borrowRecord.getUserId().equals(userId)) {
            throw new ServiceException("无权操作此借阅记录");
        }
        
        if (borrowRecord.getStatus() != BorrowStatus.PENDING_APPROVAL.getValue() && 
            borrowRecord.getStatus() != BorrowStatus.REJECTED.getValue()) {
            throw new ServiceException("只有待审核或已审核的记录才能取消借阅申请");
        }
        
        borrowRecord.setStatus(BorrowStatus.CANCELED.getValue());
        borrowRecordMapper.updateById(borrowRecord);
        
        Book book = bookMapper.selectById(borrowRecord.getBookId());
        if (book != null) {
            book.setStock(book.getStock() + 1);
            bookMapper.updateById(book);
        }
        
        return toVO(borrowRecord);
    }
    
    

    public Page<BorrowRecordVO> getUserBorrowRecords(Long userId, Integer status, Integer currentPage, Integer size) {
        LambdaQueryWrapper<BorrowRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BorrowRecord::getUserId, userId);
        
        if (status != null) {
            queryWrapper.eq(BorrowRecord::getStatus, status);
        }
        
        queryWrapper.orderByDesc(BorrowRecord::getCreateTime);
        
        Page<BorrowRecord> entityPage = borrowRecordMapper.selectPage(new Page<>(currentPage, size), queryWrapper);
        
        List<BorrowRecordVO> voList = entityPage.getRecords().stream().map(record -> {
            BorrowRecordVO vo = toVO(record);
            fillBookInfo(vo, record.getBookId());
            return vo;
        }).toList();
        
        Page<BorrowRecordVO> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        voPage.setRecords(voList);
        return voPage;
    }
    
    

    public Page<BorrowRecordVO> getAllBorrowRecords(Long userId, String username, Long bookId, String bookName, Integer status, Integer currentPage, Integer size) {
        LambdaQueryWrapper<BorrowRecord> queryWrapper = new LambdaQueryWrapper<>();
        
        if (userId != null) {
            queryWrapper.eq(BorrowRecord::getUserId, userId);
        }

        if (StringUtils.isNotBlank(username)) {
            List<Long> userIds = userMapper.selectList(
                    new LambdaQueryWrapper<User>().like(User::getUsername, username)
            ).stream().map(User::getId).toList();
            if (userIds.isEmpty()) {
                return new Page<>(currentPage, size, 0);
            }
            queryWrapper.in(BorrowRecord::getUserId, userIds);
        }
        
        if (bookId != null) {
            queryWrapper.eq(BorrowRecord::getBookId, bookId);
        }
        
        if (status != null) {
            queryWrapper.eq(BorrowRecord::getStatus, status);
        }
        if (StringUtils.isNotBlank(bookName)) {
            List<Long> bookIds = bookMapper.selectList(
                    new LambdaQueryWrapper<Book>().like(Book::getTitle, bookName)
            ).stream().map(Book::getId).toList();
            if (bookIds.isEmpty()) {
                return new Page<>(currentPage, size, 0);
            }
            queryWrapper.in(BorrowRecord::getBookId, bookIds);
        }
        
        queryWrapper.orderByDesc(BorrowRecord::getCreateTime);
        
        Page<BorrowRecord> entityPage = borrowRecordMapper.selectPage(new Page<>(currentPage, size), queryWrapper);
        
        List<BorrowRecordVO> voList = entityPage.getRecords().stream().map(record -> {
            BorrowRecordVO vo = toVO(record);
            fillBookInfo(vo, record.getBookId());
            fillUsername(vo, record.getUserId());
            return vo;
        }).toList();
        
        Page<BorrowRecordVO> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        voPage.setRecords(voList);
        return voPage;
    }
    
    

    public void checkAndUpdateOverdueStatus() {
        LambdaQueryWrapper<BorrowRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BorrowRecord::getStatus, BorrowStatus.BORROWING.getValue())
                .lt(BorrowRecord::getPlanReturnTime, new Timestamp(System.currentTimeMillis()));
        
        List<BorrowRecord> overdueRecords = borrowRecordMapper.selectList(queryWrapper);
        
        for (BorrowRecord record : overdueRecords) {
            record.setStatus(BorrowStatus.OVERDUE.getValue());
            borrowRecordMapper.updateById(record);
        }
    }
    
    

    public List<BorrowRecordVO> getSoonToExpireBorrows(Long userId, Integer daysThreshold) {
        if (daysThreshold == null) {
            daysThreshold = Integer.parseInt(configService.getConfigValue("borrow.expiry_reminder_days", "7"));
        }
        
        Timestamp now = new Timestamp(System.currentTimeMillis());
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DATE, daysThreshold);
        Timestamp deadline = new Timestamp(calendar.getTimeInMillis());
        
        LambdaQueryWrapper<BorrowRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BorrowRecord::getUserId, userId)
                .eq(BorrowRecord::getStatus, BorrowStatus.BORROWING.getValue())
                .gt(BorrowRecord::getPlanReturnTime, now)
                .le(BorrowRecord::getPlanReturnTime, deadline)
                .orderByAsc(BorrowRecord::getPlanReturnTime);
        
        List<BorrowRecord> records = borrowRecordMapper.selectList(queryWrapper);
        
        return records.stream().map(record -> {
            BorrowRecordVO vo = toVO(record);
            fillBookInfo(vo, record.getBookId());
            return vo;
        }).toList();
    }
    
    

    public List<BorrowRecordVO> getOverdueBorrows(Long userId) {
        LambdaQueryWrapper<BorrowRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BorrowRecord::getUserId, userId)
                .eq(BorrowRecord::getStatus, BorrowStatus.OVERDUE.getValue())
                .orderByAsc(BorrowRecord::getPlanReturnTime);
        
        List<BorrowRecord> records = borrowRecordMapper.selectList(queryWrapper);
        
        return records.stream().map(record -> {
            BorrowRecordVO vo = toVO(record);
            fillBookInfo(vo, record.getBookId());
            return vo;
        }).toList();
    }
    
    

    public BorrowRecordVO getBorrowRecordById(Long id, User viewer) {
        BorrowRecord borrowRecord = borrowRecordMapper.selectById(id);
        if (borrowRecord == null) {
            throw new ServiceException("借阅记录不存在");
        }
        assertViewerCanAccessBorrowRecord(borrowRecord, viewer);

        BorrowRecordVO vo = toVO(borrowRecord);
        fillBookInfo(vo, borrowRecord.getBookId());
        fillUsername(vo, borrowRecord.getUserId());
        return vo;
    }

    private void assertViewerCanAccessBorrowRecord(BorrowRecord record, User viewer) {
        if (viewer == null) {
            throw new ServiceException("未登录或登录已失效");
        }
        String role = viewer.getRoleType();
        if (RoleConstant.ADMIN.equals(role) || RoleConstant.LIBRARIAN.equals(role)) {
            return;
        }
        if (record.getUserId().equals(viewer.getId())) {
            return;
        }
        throw new ServiceException("无权查看此借阅记录");
    }

    

    @CacheEvict(value = {"systemStats", "chartData", "hotBooks"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BorrowRecordVO approveBook(Long borrowId) {
        BorrowRecord borrowRecord = borrowRecordMapper.selectById(borrowId);
        if (borrowRecord == null) {
            throw new ServiceException("借阅记录不存在");
        }
        
        if (borrowRecord.getStatus() != BorrowStatus.PENDING_APPROVAL.getValue()) {
            throw new ServiceException("只有待审核的借阅记录才能审核通过");
        }
        
        borrowRecord.setStatus(BorrowStatus.BORROWING.getValue());
        
        borrowRecord.setBorrowTime(Timestamp.valueOf(LocalDateTime.now()));
        
        Calendar calendar = Calendar.getInstance();
        int borrowDays = (int) ChronoUnit.DAYS.between(
            borrowRecord.getBorrowTime().toLocalDateTime(),
            borrowRecord.getPlanReturnTime().toLocalDateTime());
        if (borrowDays <= 0) {
            borrowDays = Integer.parseInt(configService.getConfigValue("borrow.max_days", "30"));
        }
        calendar.add(Calendar.DATE, borrowDays);
        borrowRecord.setPlanReturnTime(new Timestamp(calendar.getTimeInMillis()));
        
        borrowRecordMapper.updateById(borrowRecord);
        
        Book book = bookMapper.selectById(borrowRecord.getBookId());
        if (book != null) {
            book.setBorrowedCount(book.getBorrowedCount() + 1);
            bookMapper.updateById(book);
        }
        
        return toVO(borrowRecord);
    }

    

    @Transactional(rollbackFor = Exception.class)
    public BorrowRecordVO rejectBook(Long borrowId) {
        BorrowRecord borrowRecord = borrowRecordMapper.selectById(borrowId);
        if (borrowRecord == null) {
            throw new ServiceException("借阅记录不存在");
        }
        
        if (borrowRecord.getStatus() != BorrowStatus.PENDING_APPROVAL.getValue()) {
            throw new ServiceException("只有待审核的借阅记录才能审核拒绝");
        }
        
        borrowRecord.setStatus(BorrowStatus.REJECTED.getValue());
        borrowRecordMapper.updateById(borrowRecord);
        
        Book book = bookMapper.selectById(borrowRecord.getBookId());
        if (book != null) {
            book.setStock(book.getStock() + 1);
            bookMapper.updateById(book);
        }
        
        return toVO(borrowRecord);
    }
    
    

    public BorrowRecordVO toVO(BorrowRecord record) {
        if (record == null) {
            return null;
        }
        BorrowRecordVO vo = new BorrowRecordVO();
        BeanUtils.copyProperties(record, vo);
        return vo;
    }
    
    private void fillBookInfo(BorrowRecordVO vo, Long bookId) {
        if (vo == null || bookId == null) {
            return;
        }
        Book book = bookMapper.selectById(bookId);
        if (book != null) {
            vo.setBookTitle(book.getTitle());
            vo.setCoverUrl(book.getCoverUrl());
            vo.setAuthor(book.getAuthor());
        }
    }
    
    private void fillUsername(BorrowRecordVO vo, Long userId) {
        if (vo == null || userId == null) {
            return;
        }
        User user = userMapper.selectById(userId);
        if (user != null) {
            vo.setUsername(user.getUsername());
        }
    }
} 
