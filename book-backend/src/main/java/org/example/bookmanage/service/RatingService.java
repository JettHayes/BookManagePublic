// Backend source file for RatingService.
package org.example.bookmanage.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.annotation.Resource;
import org.example.bookmanage.entity.Book;
import org.example.bookmanage.entity.Rating;
import org.example.bookmanage.exception.ServiceException;
import org.example.bookmanage.mapper.BookMapper;
import org.example.bookmanage.mapper.RatingMapper;
import org.example.bookmanage.util.JwtTokenUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class RatingService {
    @Resource
    private RatingMapper ratingMapper;
    
    @Resource
    private BookMapper bookMapper;
    
    @Resource
    private UserBehaviorService userBehaviorService;
    
    

    @Transactional(rollbackFor = Exception.class)
    public Long rateBook(Long bookId, Integer score) {
        
        Long userId = JwtTokenUtils.getCurrentUser().getId();
        
        
        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            throw new ServiceException("图书不存在");
        }
        
        
        if (score < 1 || score > 5) {
            throw new ServiceException("评分必须在1-5之间");
        }
        
        
        Rating existRating = ratingMapper.selectOne(
            new LambdaQueryWrapper<Rating>()
                .eq(Rating::getUserId, userId)
                .eq(Rating::getBookId, bookId)
        );
        
        if (existRating != null) {
            
            existRating.setScore(score);
            if (ratingMapper.updateById(existRating) <= 0) {
                throw new ServiceException("评分更新失败");
            }
            
            
            updateBookAvgScore(bookId);
            
            
            userBehaviorService.recordBehavior(userId, bookId, 4);
            
            return existRating.getId();
        } else {
            
            Rating rating = new Rating();
            rating.setUserId(userId);
            rating.setBookId(bookId);
            rating.setScore(score);
            
            if (ratingMapper.insert(rating) <= 0) {
                throw new ServiceException("评分失败");
            }
            
            
            updateBookAvgScore(bookId);
            
            
            userBehaviorService.recordBehavior(userId, bookId, 4);
            
            return rating.getId();
        }
    }
    
    

    public Integer getUserRating(Long bookId) {
        
        Long userId = JwtTokenUtils.getCurrentUser().getId();
        
        Rating rating = ratingMapper.selectOne(
            new LambdaQueryWrapper<Rating>()
                .eq(Rating::getUserId, userId)
                .eq(Rating::getBookId, bookId)
                .select(Rating::getScore)
        );
        
        return rating != null ? rating.getScore() : null;
    }
    
    

    @Transactional(rollbackFor = Exception.class)
    public void updateBookAvgScore(Long bookId) {
        
        List<Rating> ratings = ratingMapper.selectList(
            new LambdaQueryWrapper<Rating>()
                .eq(Rating::getBookId, bookId)
                .select(Rating::getScore)
        );
        
        if (ratings.isEmpty()) {
            
            Book book = new Book();
            book.setId(bookId);
            book.setAvgScore(BigDecimal.ZERO);
            bookMapper.updateById(book);
            return;
        }
        
        
        double avgScore = ratings.stream()
            .mapToInt(Rating::getScore)
            .average()
            .orElse(0);
        
        
        BigDecimal roundedAvgScore = BigDecimal.valueOf(avgScore)
            .setScale(1, RoundingMode.HALF_UP);
        
        
        Book book = new Book();
        book.setId(bookId);
        book.setAvgScore(roundedAvgScore);
        bookMapper.updateById(book);
    }
    
    

    public List<Long> getUserRatedBookIds(Long userId) {
        return ratingMapper.selectList(
            new LambdaQueryWrapper<Rating>()
                .eq(Rating::getUserId, userId)
                .select(Rating::getBookId)
        ).stream().map(Rating::getBookId).toList();
    }
} 