// Backend source file for BookCategoryService.
package org.example.bookmanage.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.annotation.Resource;
import org.example.bookmanage.VO.ListVO;
import org.example.bookmanage.entity.Book;
import org.example.bookmanage.entity.BookCategory;
import org.example.bookmanage.exception.ServiceException;
import org.example.bookmanage.mapper.BookCategoryMapper;
import org.example.bookmanage.mapper.BookMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BookCategoryService {
    @Resource
    private BookCategoryMapper bookCategoryMapper;
    
    @Resource
    private BookMapper bookMapper;
    
    

    @Cacheable(value = "categories", key = "'all'")
    public ListVO<BookCategory> getAllCategories() {
        List<BookCategory> list = bookCategoryMapper.selectList(new LambdaQueryWrapper<BookCategory>()
                .orderByAsc(BookCategory::getSort));
        return new ListVO<>(list);
    }
    
    

    @Cacheable(value = "categories", key = "'tree'")
    public ListVO<BookCategory> getCategoryTree() {
        List<BookCategory> allCategories = getAllCategories().getItems();
        
        
        Map<Long, List<BookCategory>> parentMap = allCategories.stream()
                .collect(Collectors.groupingBy(category -> 
                    category.getParentId() == null ? 0L : category.getParentId()));
        
        
        List<BookCategory> rootCategories = parentMap.getOrDefault(0L, new ArrayList<>());
        rootCategories.forEach(root -> buildCategoryTree(root, parentMap));
        
        return new ListVO<>(rootCategories);
    }
    
    

    private void buildCategoryTree(BookCategory parent, Map<Long, List<BookCategory>> parentMap) {
        List<BookCategory> children = parentMap.getOrDefault(parent.getId(), new ArrayList<>());
        parent.setChildren(children);
        
        
        children.forEach(child -> buildCategoryTree(child, parentMap));
    }
    
    

    @CacheEvict(value = {"categories", "systemStats"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public Long addCategory(BookCategory category) {
        
        if (bookCategoryMapper.selectOne(new LambdaQueryWrapper<BookCategory>()
                .eq(BookCategory::getName, category.getName())
                .eq(BookCategory::getParentId, category.getParentId())) != null) {
            throw new ServiceException("分类名称已存在");
        }
        
        
        if (category.getParentId() != null) {
            if (bookCategoryMapper.selectById(category.getParentId()) == null) {
                throw new ServiceException("父分类不存在");
            }
        }
        
        
        if (category.getSort() == null) {
            category.setSort(0);
        }
        
        if (bookCategoryMapper.insert(category) <= 0) {
            throw new ServiceException("添加分类失败");
        }
        
        return category.getId();
    }
    
    

    @CacheEvict(value = {"categories", "systemStats"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public void updateCategory(Long id, BookCategory category) {
        
        if (bookCategoryMapper.selectById(id) == null) {
            throw new ServiceException("要更新的分类不存在");
        }
        
        
        if (category.getName() != null) {
            BookCategory existCategory = bookCategoryMapper.selectOne(
                    new LambdaQueryWrapper<BookCategory>()
                    .eq(BookCategory::getName, category.getName())
                    .eq(BookCategory::getParentId, category.getParentId()));
            
            if (existCategory != null && !existCategory.getId().equals(id)) {
                throw new ServiceException("分类名称已被使用");
            }
        }
        
        
        if (category.getParentId() != null) {
            if (bookCategoryMapper.selectById(category.getParentId()) == null) {
                throw new ServiceException("父分类不存在");
            }
            
            
            if (id.equals(category.getParentId()) || isChildCategory(id, category.getParentId())) {
                throw new ServiceException("不能将分类的父级设置为自己或其子分类");
            }
        }
        
        category.setId(id);
        
        if (bookCategoryMapper.updateById(category) <= 0) {
            throw new ServiceException("更新分类失败");
        }
    }
    
    

    private boolean isChildCategory(Long parentId, Long childId) {
        List<BookCategory> children = bookCategoryMapper.selectList(
                new LambdaQueryWrapper<BookCategory>()
                .eq(BookCategory::getParentId, parentId));
        
        for (BookCategory child : children) {
            if (child.getId().equals(childId) || isChildCategory(child.getId(), childId)) {
                return true;
            }
        }
        
        return false;
    }
    
    

    @CacheEvict(value = {"categories", "systemStats"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(Long id) {
        
        if (bookCategoryMapper.selectById(id) == null) {
            throw new ServiceException("要删除的分类不存在");
        }
        
        
        if (bookCategoryMapper.selectCount(new LambdaQueryWrapper<BookCategory>()
                .eq(BookCategory::getParentId, id)) > 0) {
            throw new ServiceException("该分类下有子分类，不能删除");
        }
        
        
        if(bookMapper.selectCount(new LambdaQueryWrapper<Book>().eq(Book::getCategoryId, id)) > 0) {
            throw new ServiceException("该分类下有图书，不能删除");
        }
        
        if (bookCategoryMapper.deleteById(id) <= 0) {
            throw new ServiceException("删除分类失败");
        }
    }
    
    

    public BookCategory getCategoryById(Long id) {
        BookCategory category = bookCategoryMapper.selectById(id);
        if (category == null) {
            throw new ServiceException("分类不存在");
        }
        return category;
    }
    
    

    public List<Map<String, Object>> getCategoriesWithBookCount(Integer limit) {
        
        List<BookCategory> allCategories = getAllCategories().getItems();
        
        
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (BookCategory category : allCategories) {
            
            long bookCount = bookMapper.selectCount(new LambdaQueryWrapper<Book>()
                    .eq(Book::getCategoryId, category.getId())
                    .eq(Book::getStatus, 1)); 
            
            
            if (bookCount > 0) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", category.getId());
                item.put("name", category.getName());
                item.put("parentId", category.getParentId());
                item.put("bookCount", bookCount);
                result.add(item);
            }
        }
        
        
        result.sort((a, b) -> Long.compare((Long)b.get("bookCount"), (Long)a.get("bookCount")));
        
        
        if (limit != null && limit > 0 && limit < result.size()) {
            return new ArrayList<>(result.subList(0, limit));
        }
        
        return result;
    }
} 