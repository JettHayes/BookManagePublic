// Backend source file for CommentService.
package org.example.bookmanage.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.example.bookmanage.VO.CommentVO;
import org.example.bookmanage.constant.CommentStatusConstant;
import org.example.bookmanage.entity.Book;
import org.example.bookmanage.entity.Comment;
import org.example.bookmanage.entity.User;
import org.example.bookmanage.exception.ServiceException;
import org.example.bookmanage.mapper.BookMapper;
import org.example.bookmanage.mapper.CommentMapper;
import org.example.bookmanage.mapper.UserMapper;
import org.example.bookmanage.util.JwtTokenUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CommentService {
    @Resource
    private CommentMapper commentMapper;
    
    @Resource
    private BookMapper bookMapper;
    @Autowired
    private UserMapper userMapper;
    
    @Resource
    private UserBehaviorService userBehaviorService;

    

    @Transactional(rollbackFor = Exception.class)
    public Long addComment(Long bookId, String content, Long parentId) {
        Long userId = JwtTokenUtils.getCurrentUser().getId();
        
        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            throw new ServiceException("图书不存在");
        }
        
        if (parentId != null) {
            Comment parentComment = commentMapper.selectById(parentId);
            if (parentComment == null || parentComment.getStatus().equals(CommentStatusConstant.DELETED)) {
                throw new ServiceException("回复的评论不存在或已被删除");
            }
            
            if (!parentComment.getBookId().equals(bookId)) {
                throw new ServiceException("回复评论与原评论不属于同一本书");
            }
        }
        
        Comment comment = new Comment();
        comment.setUserId(userId);
        comment.setBookId(bookId);
        comment.setContent(content);
        comment.setParentId(parentId);
        comment.setStatus(CommentStatusConstant.NORMAL);
        
        if (commentMapper.insert(comment) <= 0) {
            throw new ServiceException("评论失败");
        }
        
        userBehaviorService.recordBehavior(userId, bookId, 5);
        
        return comment.getId();
    }
    
    

    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long commentId) {
        Long userId = JwtTokenUtils.getCurrentUser().getId();
        
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new ServiceException("评论不存在");
        }
        
        if (!comment.getUserId().equals(userId)) {
            throw new ServiceException("没有权限删除该评论");
        }
        
        comment.setStatus(CommentStatusConstant.DELETED);
        if (commentMapper.updateById(comment) <= 0) {
            throw new ServiceException("删除评论失败");
        }
    }
    
    

    @Transactional(rollbackFor = Exception.class)
    public void adminDeleteComment(Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new ServiceException("评论不存在");
        }
        
        comment.setStatus(CommentStatusConstant.DELETED);
        if (commentMapper.updateById(comment) <= 0) {
            throw new ServiceException("删除评论失败");
        }
    }
    
    

    public Page<CommentVO> getBookComments(Long bookId, Integer currentPage, Integer size) {
        Page<Comment> commentPage = commentMapper.getCommentsByBookId(new Page<>(currentPage, size), bookId);
        List<Comment> mainComments = commentPage.getRecords();

        Page<CommentVO> voPage = new Page<>(commentPage.getCurrent(), commentPage.getSize(), commentPage.getTotal());
        if (mainComments.isEmpty()) {
            voPage.setRecords(Collections.emptyList());
            return voPage;
        }

        
        List<Long> mainIds = mainComments.stream().map(Comment::getId).toList();
        List<Comment> allReplies = commentMapper.selectList(
                new LambdaQueryWrapper<Comment>()
                        .in(Comment::getParentId, mainIds)
                        .eq(Comment::getStatus, CommentStatusConstant.NORMAL)
                        .orderByAsc(Comment::getCreateTime)
        );
        Map<Long, List<Comment>> repliesByParent = allReplies.stream()
                .collect(Collectors.groupingBy(Comment::getParentId));

        
        Set<Long> userIds = new HashSet<>();
        mainComments.forEach(c -> userIds.add(c.getUserId()));
        allReplies.forEach(c -> userIds.add(c.getUserId()));
        Map<Long, User> userMap = loadUserMap(userIds);

        List<CommentVO> voList = mainComments.stream().map(comment -> {
            CommentVO vo = toVO(comment);
            fillUserInfo(vo, userMap.get(comment.getUserId()));

            List<CommentVO> replyVOs = repliesByParent.getOrDefault(comment.getId(), Collections.emptyList())
                    .stream()
                    .map(reply -> {
                        CommentVO replyVO = toVO(reply);
                        fillUserInfo(replyVO, userMap.get(reply.getUserId()));
                        return replyVO;
                    }).toList();
            vo.setReplies(replyVOs);
            return vo;
        }).toList();

        voPage.setRecords(voList);
        return voPage;
    }
    
    

    public Page<CommentVO> getUserComments(Integer currentPage, Integer size) {
        Long userId = JwtTokenUtils.getCurrentUser().getId();

        Page<Comment> page = new Page<>(currentPage, size);
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<Comment>()
            .eq(Comment::getUserId, userId)
            .eq(Comment::getStatus, CommentStatusConstant.NORMAL)
            .orderByDesc(Comment::getCreateTime);

        Page<Comment> entityPage = commentMapper.selectPage(page, queryWrapper);
        List<Comment> records = entityPage.getRecords();

        Page<CommentVO> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        if (records.isEmpty()) {
            voPage.setRecords(Collections.emptyList());
            return voPage;
        }

        
        User user = userMapper.selectById(userId);
        Set<Long> bookIds = records.stream().map(Comment::getBookId).collect(Collectors.toSet());
        Map<Long, Book> bookMap = loadBookMap(bookIds);

        List<CommentVO> voList = records.stream().map(comment -> {
            CommentVO vo = toVO(comment);
            fillUserInfo(vo, user);
            fillBookInfo(vo, bookMap.get(comment.getBookId()));
            return vo;
        }).toList();

        voPage.setRecords(voList);
        return voPage;
    }
    
    

    public Page<CommentVO> getAllComments(String username, String bookTitle, Integer currentPage, Integer size) {
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<Comment>()
            .orderByDesc(Comment::getCreateTime);

        if (StringUtils.isNotBlank(username)) {
            List<Long> userIds = userMapper.selectList(
                new LambdaQueryWrapper<User>().like(User::getUsername, username)
            ).stream().map(User::getId).toList();
            if (userIds.isEmpty()) {
                return new Page<>(currentPage, size, 0);
            }
            queryWrapper.in(Comment::getUserId, userIds);
        }

        if (StringUtils.isNotBlank(bookTitle)) {
            List<Long> bookIds = bookMapper.selectList(
                new LambdaQueryWrapper<Book>().like(Book::getTitle, bookTitle)
            ).stream().map(Book::getId).toList();
            if (bookIds.isEmpty()) {
                return new Page<>(currentPage, size, 0);
            }
            queryWrapper.in(Comment::getBookId, bookIds);
        }

        Page<Comment> commentPage = commentMapper.selectPage(new Page<>(currentPage, size), queryWrapper);
        List<Comment> records = commentPage.getRecords();

        Page<CommentVO> voPage = new Page<>(commentPage.getCurrent(), commentPage.getSize(), commentPage.getTotal());
        if (records.isEmpty()) {
            voPage.setRecords(Collections.emptyList());
            return voPage;
        }

        Set<Long> userIdSet = records.stream().map(Comment::getUserId).collect(Collectors.toSet());
        Set<Long> bookIdSet = records.stream().map(Comment::getBookId).collect(Collectors.toSet());
        Map<Long, User> userMap = loadUserMap(userIdSet);
        Map<Long, Book> bookMap = loadBookMap(bookIdSet);

        List<CommentVO> voList = records.stream().map(comment -> {
            CommentVO vo = toVO(comment);
            fillUserInfo(vo, userMap.get(comment.getUserId()));
            fillBookInfo(vo, bookMap.get(comment.getBookId()));
            return vo;
        }).toList();

        voPage.setRecords(voList);
        return voPage;
    }

    

    public CommentVO toVO(Comment comment) {
        if (comment == null) {
            return null;
        }
        CommentVO vo = new CommentVO();
        BeanUtils.copyProperties(comment, vo);
        return vo;
    }

    private void fillUserInfo(CommentVO vo, User user) {
        if (vo == null || user == null) {
            return;
        }
        vo.setUsername(user.getUsername());
        vo.setAvatar(user.getAvatar());
    }

    private void fillBookInfo(CommentVO vo, Book book) {
        if (vo == null || book == null) {
            return;
        }
        vo.setBookTitle(book.getTitle());
        vo.setBookCover(book.getCoverUrl());
    }

    private Map<Long, User> loadUserMap(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return new HashMap<>();
        }
        return userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, Book> loadBookMap(Set<Long> bookIds) {
        if (bookIds == null || bookIds.isEmpty()) {
            return new HashMap<>();
        }
        return bookMapper.selectBatchIds(bookIds).stream()
                .collect(Collectors.toMap(Book::getId, Function.identity(), (a, b) -> a));
    }
} 
