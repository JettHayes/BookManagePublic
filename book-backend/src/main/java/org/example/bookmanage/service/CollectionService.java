// Backend source file for CollectionService.
package org.example.bookmanage.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.example.bookmanage.VO.BookVO;
import org.example.bookmanage.entity.Book;
import org.example.bookmanage.entity.Collection;
import org.example.bookmanage.entity.User;
import org.example.bookmanage.exception.ServiceException;
import org.example.bookmanage.mapper.BookMapper;
import org.example.bookmanage.mapper.CollectionMapper;
import org.example.bookmanage.util.JwtTokenUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CollectionService {
    @Resource
    private CollectionMapper collectionMapper;
    
    @Resource
    private BookMapper bookMapper;
    
    @Resource
    private UserBehaviorService userBehaviorService;
    
    @Resource
    private BookService bookService;
    
    

    @Transactional(rollbackFor = Exception.class)
    public Long addCollection(Long bookId) {
        
        User currentUser = JwtTokenUtils.getCurrentUser();
        if(currentUser == null) {
            throw new ServiceException("用户未登录！");
        }
        Long userId = currentUser.getId();

        
        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            throw new ServiceException("图书不存在");
        }
        
        
        Collection existCollection = collectionMapper.selectOne(
            new LambdaQueryWrapper<Collection>()
                .eq(Collection::getUserId, userId)
                .eq(Collection::getBookId, bookId)
        );
        
        if (existCollection != null) {
            throw new ServiceException("已经收藏过该图书");
        }
        
        
        Collection collection = new Collection();
        collection.setUserId(userId);
        collection.setBookId(bookId);
        
        if (collectionMapper.insert(collection) <= 0) {
            throw new ServiceException("收藏失败");
        }
        
        
        userBehaviorService.recordBehavior(userId, bookId, 3);
        
        return collection.getId();
    }
    
    

    @Transactional(rollbackFor = Exception.class)
    public void cancelCollection(Long bookId) {
        
        User currentUser = JwtTokenUtils.getCurrentUser();
        if(currentUser == null) {
            throw new ServiceException("用户未登录！");
        }
        Long userId = currentUser.getId();

        
        Collection collection = collectionMapper.selectOne(
            new LambdaQueryWrapper<Collection>()
                .eq(Collection::getUserId, userId)
                .eq(Collection::getBookId, bookId)
        );
        
        if (collection == null) {
            throw new ServiceException("未收藏该图书");
        }
        
        
        if (collectionMapper.deleteById(collection.getId()) <= 0) {
            throw new ServiceException("取消收藏失败");
        }
    }
    
    

    public boolean isCollected(Long bookId) {
        
        User currentUser = JwtTokenUtils.getCurrentUser();
        Long userId = 0L;
        if(currentUser!=null) {
           userId = currentUser.getId();
        }

        
        
        return collectionMapper.selectCount(
            new LambdaQueryWrapper<Collection>()
                .eq(Collection::getUserId, userId)
                .eq(Collection::getBookId, bookId)
        ) > 0;
    }
    
    

    public Page<BookVO> getUserCollections(Integer currentPage, Integer size) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if(currentUser == null) {
            throw new ServiceException("用户未登录！");
        }
        Long userId = currentUser.getId();

        Page<Collection> collectionPage = collectionMapper.selectPage(
            new Page<>(currentPage, size),
            new LambdaQueryWrapper<Collection>()
                .eq(Collection::getUserId, userId)
                .orderByDesc(Collection::getCreateTime)
        );
        
        Page<BookVO> bookPage = new Page<>(currentPage, size, collectionPage.getTotal());
        List<BookVO> books = collectionPage.getRecords().stream()
            .map(collection -> bookMapper.selectById(collection.getBookId()))
            .filter(book -> book != null)
            .map(bookService::toVO)
            .toList();
        
        bookPage.setRecords(books);
        return bookPage;
    }
    
    

    public List<Long> getUserCollectionBookIds(Long userId) {
        return collectionMapper.selectList(
            new LambdaQueryWrapper<Collection>()
                .eq(Collection::getUserId, userId)
                .select(Collection::getBookId)
        ).stream().map(Collection::getBookId).toList();
    }
} 