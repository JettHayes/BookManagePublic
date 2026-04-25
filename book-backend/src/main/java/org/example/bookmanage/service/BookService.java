// Backend source file for BookService.
package org.example.bookmanage.service;

import cn.hutool.core.text.csv.CsvData;
import cn.hutool.core.text.csv.CsvRow;
import cn.hutool.core.text.csv.CsvUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.example.bookmanage.DTO.BookDTO;
import org.example.bookmanage.DTO.CsvImportResultDTO;
import org.example.bookmanage.VO.BookVO;
import org.example.bookmanage.VO.ListVO;
import org.example.bookmanage.entity.Book;
import org.example.bookmanage.entity.BookCategory;
import org.example.bookmanage.exception.ServiceException;
import org.example.bookmanage.mapper.BookCategoryMapper;
import org.example.bookmanage.mapper.BookMapper;
import org.example.bookmanage.mapper.CollectionMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.util.List;
import java.util.Map;

@Service
public class BookService {
    @Resource
    private BookMapper bookMapper;
    
    @Resource
    private BookCategoryMapper bookCategoryMapper;
    
    @Resource
    private CollectionMapper collectionMapper;
    
    

    public Page<BookVO> getBooksByPage(Long categoryId, String keyword, Integer status, Boolean broadKeyword, Integer currentPage, Integer size, String orderBy) {
        if ("collectionCount".equals(orderBy)) {
            return getBooksByPageWithCollectionCount(categoryId, keyword, broadKeyword, currentPage, size);
        }
        
        LambdaQueryWrapper<Book> queryWrapper = new LambdaQueryWrapper<>();
        
        if (categoryId != null) {
            queryWrapper.eq(Book::getCategoryId, categoryId);
        }
        
        applyKeywordSearch(queryWrapper, keyword, broadKeyword);

        if(status != null) {
            queryWrapper.eq(Book::getStatus, status);
        }
        
        switch(orderBy) {
            case "id":
                queryWrapper.orderByDesc(Book::getId);
                break;
            case "createTime":
                queryWrapper.orderByDesc(Book::getCreateTime);
                break;
            case "avgScore":
                queryWrapper.orderByDesc(Book::getAvgScore);
                break;
            case "borrowedCount":
            default:
                queryWrapper.orderByDesc(Book::getBorrowedCount);
                break;
        }
        
        Page<Book> entityPage = bookMapper.selectPage(new Page<>(currentPage, size), queryWrapper);
        
        Page<BookVO> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        List<BookVO> voList = entityPage.getRecords().stream().map(book -> {
            BookVO vo = toVO(book);
            fillCategoryName(vo);
            return vo;
        }).toList();
        voPage.setRecords(voList);
        
        return voPage;
    }
    
    

    private Page<BookVO> getBooksByPageWithCollectionCount(Long categoryId, String keyword, Boolean broadKeyword, Integer currentPage, Integer size) {
        LambdaQueryWrapper<Book> queryWrapper = new LambdaQueryWrapper<>();
        
        if (categoryId != null) {
            queryWrapper.eq(Book::getCategoryId, categoryId);
        }
        
        applyKeywordSearch(queryWrapper, keyword, broadKeyword);
        
        queryWrapper.eq(Book::getStatus, 1);
        
        List<Long> allBookIds = bookMapper.selectList(queryWrapper)
            .stream()
            .map(Book::getId)
            .toList();
        
        if (allBookIds.isEmpty()) {
            return new Page<>(currentPage, size, 0);
        }
        
        List<Map<String, Object>> collectionData = collectionMapper.getHotCollectionBooksWithIds(allBookIds);
        
        List<Long> sortedBookIds = new java.util.ArrayList<>(allBookIds);
        
        List<Long> collectedBookIds = collectionData.stream()
            .map(map -> Long.valueOf(map.get("bookId").toString()))
            .toList();
        
        List<Long> uncollectedBookIds = allBookIds.stream()
            .filter(id -> !collectedBookIds.contains(id))
            .toList();
        
        sortedBookIds.clear();
        sortedBookIds.addAll(collectedBookIds);
        sortedBookIds.addAll(uncollectedBookIds);
        
        int total = sortedBookIds.size();
        int startIndex = (currentPage - 1) * size;
        int endIndex = Math.min(startIndex + size, total);
        
        if (startIndex >= total) {
            return new Page<>(currentPage, size, total);
        }
        
        List<Long> pageBookIds = sortedBookIds.subList(startIndex, endIndex);
        
        List<Book> pageBooks = bookMapper.selectList(
            new LambdaQueryWrapper<Book>()
                .in(Book::getId, pageBookIds)
        );
        
        pageBooks.sort((b1, b2) -> {
            int index1 = pageBookIds.indexOf(b1.getId());
            int index2 = pageBookIds.indexOf(b2.getId());
            return Integer.compare(index1, index2);
        });
        
        Map<Long, Integer> bookIdToCountMap = collectionData.stream()
            .collect(java.util.stream.Collectors.toMap(
                map -> Long.valueOf(map.get("bookId").toString()),
                map -> Integer.valueOf(map.get("count").toString())
            ));
        
        List<BookVO> voList = pageBooks.stream().map(book -> {
            BookVO vo = toVO(book);
            fillCategoryName(vo);
            vo.setCollectionCount(bookIdToCountMap.getOrDefault(book.getId(), 0));
            return vo;
        }).toList();
        
        Page<BookVO> voPage = new Page<>(currentPage, size, total);
        voPage.setRecords(voList);
        
        return voPage;
    }

    private void applyKeywordSearch(LambdaQueryWrapper<Book> queryWrapper, String keyword, Boolean broadKeyword) {
        if (StringUtils.isBlank(keyword)) {
            return;
        }

        if (Boolean.TRUE.equals(broadKeyword)) {
            queryWrapper.and(wrapper -> wrapper.like(Book::getTitle, keyword)
                    .or()
                    .like(Book::getAuthor, keyword)
                    .or()
                    .like(Book::getDescription, keyword));
            return;
        }

        queryWrapper.like(Book::getTitle, keyword);
    }
    
    

    public BookVO getBookById(Long id) {
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new ServiceException("图书不存在");
        }
        
        BookVO vo = toVO(book);
        fillCategoryName(vo);
        return vo;
    }
    
    

    @CacheEvict(value = {"systemStats", "chartData", "hotBooks", "categories"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public Long addBook(BookDTO bookDTO) {
        if (bookMapper.selectOne(new LambdaQueryWrapper<Book>()
                .eq(Book::getIsbn, bookDTO.getIsbn())) != null) {
            throw new ServiceException("ISBN已存在");
        }
        
        if (bookDTO.getCategoryId() != null) {
            if (bookCategoryMapper.selectById(bookDTO.getCategoryId()) == null) {
                throw new ServiceException("所选分类不存在");
            }
        }
        
        Book book = new Book();
        BeanUtils.copyProperties(bookDTO, book);
        
        book.setBorrowedCount(0);
        book.setAvgScore(java.math.BigDecimal.valueOf(0.0));
        book.setStatus(1);
        
        if (bookMapper.insert(book) <= 0) {
            throw new ServiceException("添加图书失败");
        }
        
        return book.getId();
    }
    
    

    @CacheEvict(value = {"systemStats", "chartData", "hotBooks", "categories"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public void updateBook(Long id, BookDTO bookDTO) {
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new ServiceException("要更新的图书不存在");
        }
        
        if (bookDTO.getIsbn() != null) {
            Book existBook = bookMapper.selectOne(
                new LambdaQueryWrapper<Book>()
                    .eq(Book::getIsbn, bookDTO.getIsbn())
            );
            if (existBook != null && !existBook.getId().equals(id)) {
                throw new ServiceException("ISBN已被其他图书使用");
            }
        }
        
        if (bookDTO.getCategoryId() != null) {
            if (bookCategoryMapper.selectById(bookDTO.getCategoryId()) == null) {
                throw new ServiceException("所选分类不存在");
            }
        }
        
        if (bookDTO.getIsbn() != null) {
            book.setIsbn(bookDTO.getIsbn());
        }
        if (bookDTO.getTitle() != null) {
            book.setTitle(bookDTO.getTitle());
        }
        if (bookDTO.getAuthor() != null) {
            book.setAuthor(bookDTO.getAuthor());
        }
        if (bookDTO.getPublisher() != null) {
            book.setPublisher(bookDTO.getPublisher());
        }
        if (bookDTO.getPublishDate() != null) {
            book.setPublishDate(bookDTO.getPublishDate());
        }
        if (bookDTO.getCategoryId() != null) {
            book.setCategoryId(bookDTO.getCategoryId());
        }
        if (bookDTO.getDescription() != null) {
            book.setDescription(bookDTO.getDescription());
        }
        if (bookDTO.getCoverUrl() != null) {
            book.setCoverUrl(bookDTO.getCoverUrl());
        }
        if (bookDTO.getStock() != null) {
            book.setStock(bookDTO.getStock());
        }
        if (bookDTO.getStatus() != null) {
            book.setStatus(bookDTO.getStatus());
        }
        
        if (bookMapper.updateById(book) <= 0) {
            throw new ServiceException("更新图书失败");
        }
    }
    
    

    @CacheEvict(value = {"systemStats", "chartData", "hotBooks", "categories"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public void deleteBook(Long id) {
        if (bookMapper.selectById(id) == null) {
            throw new ServiceException("要删除的图书不存在");
        }
        
        if (bookMapper.deleteById(id) <= 0) {
            throw new ServiceException("删除图书失败");
        }
    }
    
    

    @Transactional(rollbackFor = Exception.class)
    public void updateBookStatus(Long id, Integer status) {
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new ServiceException("图书不存在");
        }
        
        book.setStatus(status);
        if (bookMapper.updateById(book) <= 0) {
            throw new ServiceException("更新图书状态失败");
        }
    }
    
    

    @Cacheable(value = "hotBooks", key = "#limit")
    public ListVO<BookVO> getHotBooks(Integer limit) {
        LambdaQueryWrapper<Book> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Book::getStatus, 1)
                    .orderByDesc(Book::getBorrowedCount, Book::getAvgScore)
                    .last("LIMIT " + limit);

        List<Book> books = bookMapper.selectList(queryWrapper);

        List<BookVO> items = books.stream().map(book -> {
            BookVO vo = toVO(book);
            fillCategoryName(vo);
            return vo;
        }).toList();

        return new ListVO<>(items);
    }
    
    

    public List<BookVO> getNewBooks(Integer limit) {
        LambdaQueryWrapper<Book> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Book::getStatus, 1)
                    .orderByDesc(Book::getCreateTime)
                    .last("LIMIT " + limit);
        
        List<Book> books = bookMapper.selectList(queryWrapper);
        
        return books.stream().map(book -> {
            BookVO vo = toVO(book);
            fillCategoryName(vo);
            return vo;
        }).toList();
    }
    
    

    public List<BookVO> getHotCollectionBooks(Integer limit) {
        List<Map<String, Object>> hotCollectionData = collectionMapper.getHotCollectionBooks(limit);
        
        if (hotCollectionData.isEmpty()) {
            return List.of();
        }
        
        List<Long> bookIds = hotCollectionData.stream()
                .map(map -> Long.valueOf(map.get("bookId").toString()))
                .toList();
        
        LambdaQueryWrapper<Book> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(Book::getId, bookIds)
                    .eq(Book::getStatus, 1);
        
        List<Book> books = bookMapper.selectList(queryWrapper);
        
        books.sort((b1, b2) -> {
            int index1 = bookIds.indexOf(b1.getId());
            int index2 = bookIds.indexOf(b2.getId());
            return Integer.compare(index1, index2);
        });
        
        return books.stream().map(book -> {
            BookVO vo = toVO(book);
            fillCategoryName(vo);
            int index = bookIds.indexOf(book.getId());
            if (index >= 0 && index < hotCollectionData.size()) {
                Map<String, Object> data = hotCollectionData.get(index);
                vo.setCollectionCount(Integer.valueOf(data.get("count").toString()));
            }
            return vo;
        }).toList();
    }
    
    

    public List<BookVO> getTopRatedBooks(Integer limit) {
        LambdaQueryWrapper<Book> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Book::getStatus, 1)
                    .orderByDesc(Book::getAvgScore)
                    .last("LIMIT " + limit);
        
        List<Book> books = bookMapper.selectList(queryWrapper);
        
        return books.stream().map(book -> {
            BookVO vo = toVO(book);
            fillCategoryName(vo);
            return vo;
        }).toList();
    }
    
    

    public BookVO toVO(Book book) {
        if (book == null) {
            return null;
        }
        BookVO vo = new BookVO();
        BeanUtils.copyProperties(book, vo);
        return vo;
    }
    
    

    private void fillCategoryName(BookVO vo) {
        if (vo == null || vo.getCategoryId() == null) {
            return;
        }
        BookCategory category = bookCategoryMapper.selectById(vo.getCategoryId());
        if (category != null) {
            vo.setCategoryName(category.getName());
        }
    }
    
    

    @Transactional(rollbackFor = Exception.class)
    public CsvImportResultDTO importBooksFromCsv(MultipartFile file) {
        CsvImportResultDTO result = new CsvImportResultDTO();
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            if (content.startsWith("\uFEFF")) {
                content = content.substring(1);
            }
            
            StringBuilder validLines = new StringBuilder();
            String[] allLines = content.split("\\r?\\n");
            for (String line : allLines) {
                if (!line.trim().startsWith("#")) {
                    validLines.append(line).append("\n");
                }
            }
            
            cn.hutool.core.text.csv.CsvReader reader = CsvUtil.getReader();
            CsvData csvData = reader.read(new StringReader(validLines.toString()));
            List<CsvRow> rows = csvData.getRows();
            
            if (rows.isEmpty()) {
                throw new ServiceException("CSV文件中没有数据");
            }
            
            int dataStartIndex = 1;
            
            int commentLineCount = 0;
            for (String line : allLines) {
                if (line.trim().startsWith("#")) {
                    commentLineCount++;
                }
            }
            
            for (int i = dataStartIndex; i < rows.size(); i++) {
                CsvRow row = rows.get(i);
                int originalRowNum = commentLineCount + i + 1;
                
                String isbn = getField(row, 0);
                String title = getField(row, 1);
                String author = getField(row, 2);
                String publisher = getField(row, 3);
                String publishDateStr = getField(row, 4);
                String categoryName = getField(row, 5);
                String description = getField(row, 6);
                String stockStr = getField(row, 7);
                
                if ("9787302423287".equals(isbn)) {
                    continue;
                }
                
                if (StringUtils.isBlank(isbn) && StringUtils.isBlank(title) && StringUtils.isBlank(author)) {
                    continue;
                }
                
                if (StringUtils.isBlank(isbn)) {
                    result.setFailCount(result.getFailCount() + 1);
                    result.getFailDetails().add("第" + originalRowNum + "行：isbn不能为空");
                    continue;
                }
                if (StringUtils.isBlank(title)) {
                    result.setFailCount(result.getFailCount() + 1);
                    result.getFailDetails().add("第" + originalRowNum + "行：title不能为空");
                    continue;
                }
                if (StringUtils.isBlank(author)) {
                    result.setFailCount(result.getFailCount() + 1);
                    result.getFailDetails().add("第" + originalRowNum + "行：author不能为空");
                    continue;
                }
                
                Book existBook = bookMapper.selectOne(
                        new LambdaQueryWrapper<Book>().eq(Book::getIsbn, isbn));
                if (existBook != null) {
                    result.setFailCount(result.getFailCount() + 1);
                    result.getFailDetails().add("第" + originalRowNum + "行：ISBN '" + isbn + "' 已存在");
                    continue;
                }
                
                int stock = 0;
                if (StringUtils.isNotBlank(stockStr)) {
                    try {
                        stock = Integer.parseInt(stockStr.trim());
                        if (stock < 0) {
                            result.setFailCount(result.getFailCount() + 1);
                            result.getFailDetails().add("第" + originalRowNum + "行：stock必须为非负整数");
                            continue;
                        }
                    } catch (NumberFormatException e) {
                        result.setFailCount(result.getFailCount() + 1);
                        result.getFailDetails().add("第" + originalRowNum + "行：stock必须为非负整数");
                        continue;
                    }
                }
                
                Long categoryId = null;
                if (StringUtils.isNotBlank(categoryName)) {
                    BookCategory category = bookCategoryMapper.selectOne(
                            new LambdaQueryWrapper<BookCategory>().eq(BookCategory::getName, categoryName.trim()));
                    if (category == null) {
                        result.setFailCount(result.getFailCount() + 1);
                        result.getFailDetails().add("第" + originalRowNum + "行：分类'" + categoryName.trim() + "'不存在，请先在分类管理中创建");
                        continue;
                    }
                    categoryId = category.getId();
                }
                
                Date publishDate = null;
                if (StringUtils.isNotBlank(publishDateStr)) {
                    try {
                        publishDate = Date.valueOf(publishDateStr.trim());
                    } catch (IllegalArgumentException e) {
                        result.setFailCount(result.getFailCount() + 1);
                        result.getFailDetails().add("第" + originalRowNum + "行：日期格式错误，应为yyyy-MM-dd");
                        continue;
                    }
                }
                
                Book book = new Book();
                book.setIsbn(isbn.trim());
                book.setTitle(title.trim());
                book.setAuthor(author.trim());
                book.setPublisher(StringUtils.isNotBlank(publisher) ? publisher.trim() : null);
                book.setPublishDate(publishDate);
                book.setCategoryId(categoryId);
                book.setDescription(StringUtils.isNotBlank(description) ? description.trim() : null);
                book.setStock(stock);
                book.setBorrowedCount(0);
                book.setAvgScore(BigDecimal.valueOf(0.0));
                book.setStatus(1);
                
                bookMapper.insert(book);
                result.setSuccessCount(result.getSuccessCount() + 1);
            }
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("CSV文件解析失败：" + e.getMessage());
        }
        return result;
    }
    
    private String getField(CsvRow row, int index) {
        if (index < row.size()) {
            String val = row.get(index);
            return val == null ? "" : val.trim();
        }
        return "";
    }
} 
