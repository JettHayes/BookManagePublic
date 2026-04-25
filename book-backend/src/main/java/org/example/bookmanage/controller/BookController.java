// Backend source file for BookController.
package org.example.bookmanage.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.example.bookmanage.DTO.BookDTO;
import org.example.bookmanage.DTO.CsvImportResultDTO;
import org.example.bookmanage.VO.BookVO;
import org.example.bookmanage.common.Result;
import org.example.bookmanage.entity.BookCategory;
import org.example.bookmanage.entity.User;
import org.example.bookmanage.mapper.BookCategoryMapper;
import org.example.bookmanage.service.BookService;
import org.example.bookmanage.service.UserBehaviorService;
import org.example.bookmanage.util.AuthUtils;
import org.example.bookmanage.util.JwtTokenUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.PrintWriter;
import java.util.List;
import java.util.stream.Collectors;

@Tag(name="图书管理接口")
@RestController
@RequestMapping("/book")
public class BookController {
    private static final Logger LOGGER = LoggerFactory.getLogger(BookController.class);
    
    @Resource
    private BookService bookService;
    
    @Resource
    private BookCategoryMapper bookCategoryMapper;
    
    @Resource
    private UserBehaviorService userBehaviorService;

    @Operation(summary = "分页查询图书")
    @GetMapping("/list")
    public Result<?> getBooksByPage(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") Integer currentPage,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "false") Boolean broadKeyword,
            @RequestParam(defaultValue = "id") String orderBy) {
        Page<BookVO> page = bookService.getBooksByPage(categoryId, keyword, status, broadKeyword, currentPage, size, orderBy);
        return Result.success(page);
    }
    
    @Operation(summary = "根据ID获取图书详情")
    @GetMapping("/{id}")
    public Result<?> getBookById(@PathVariable Long id) {
        BookVO book = bookService.getBookById(id);
        
        
        try {
            User currentUser = JwtTokenUtils.getCurrentUser();
            if (currentUser != null) {
                userBehaviorService.recordBehavior(currentUser.getId(), id, 1);
            }
        } catch (Exception ignored) {}
        
        return Result.success(book);
    }
    
    @Operation(summary = "添加图书")
    @PostMapping("/add")
    public Result<?> addBook(@RequestBody @Valid BookDTO bookDTO) {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        Long bookId = bookService.addBook(bookDTO);
        return Result.success("添加成功", bookId);
    }
    
    @Operation(summary = "更新图书")
    @PutMapping("/{id}")
    public Result<?> updateBook(@PathVariable Long id, @RequestBody @Valid BookDTO bookDTO) {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        bookService.updateBook(id, bookDTO);
        return Result.success("更新成功");
    }
    
    @Operation(summary = "删除图书")
    @DeleteMapping("/{id}")
    public Result<?> deleteBook(@PathVariable Long id) {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        bookService.deleteBook(id);
        return Result.success("删除成功");
    }
    
    @Operation(summary = "更新图书状态")
    @PutMapping("/{id}/status")
    public Result<?> updateBookStatus(@PathVariable Long id, @RequestParam Integer status) {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        bookService.updateBookStatus(id, status);
        return Result.success("状态更新成功");
    }
    
    @Operation(summary = "获取热门图书")
    @GetMapping("/hot")
    public Result<?> getHotBooks(@RequestParam(defaultValue = "10") Integer limit) {
        return Result.success(bookService.getHotBooks(limit).getItems());
    }
    
    @Operation(summary = "获取最新图书")
    @GetMapping("/new")
    public Result<?> getNewBooks(@RequestParam(defaultValue = "10") Integer limit) {
        List<BookVO> books = bookService.getNewBooks(limit);
        return Result.success(books);
    }
    
    @Operation(summary = "获取热门收藏图书")
    @GetMapping("/hot-collection")
    public Result<?> getHotCollectionBooks(@RequestParam(defaultValue = "10") Integer limit) {
        List<BookVO> books = bookService.getHotCollectionBooks(limit);
        return Result.success(books);
    }
    
    @Operation(summary = "获取评分最高图书")
    @GetMapping("/top-rated")
    public Result<?> getTopRatedBooks(@RequestParam(defaultValue = "10") Integer limit) {
        List<BookVO> books = bookService.getTopRatedBooks(limit);
        return Result.success(books);
    }
    
    @Operation(summary = "CSV批量导入图书")
    @PostMapping("/import")
    public Result<?> importBooks(@RequestParam("file") MultipartFile file) {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        CsvImportResultDTO result = bookService.importBooksFromCsv(file);
        return Result.success(result);
    }
    
    @Operation(summary = "下载CSV导入模板")
    @GetMapping("/import/template")
    public void downloadImportTemplate(HttpServletResponse response) throws Exception {
        AuthUtils.requireAdminOrLibrarian(AuthUtils.requireCurrentUser());
        
        List<BookCategory> allCategories = bookCategoryMapper.selectList(
                new LambdaQueryWrapper<BookCategory>().orderByAsc(BookCategory::getSort));
        String categoryNames = allCategories.stream()
                .map(BookCategory::getName)
                .collect(Collectors.joining(", "));
        
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=book_import_template.csv");
        
        PrintWriter writer = response.getWriter();
        
        writer.print("\uFEFF");
        writer.println("# 导入说明：请从第5行开始填写数据，前4行为说明、表头和示例行，上传时会自动跳过");
        writer.println("# 可用分类：" + categoryNames + "（如需新分类请先到分类管理中创建）");
        writer.println("isbn,title,author,publisher,publishDate,category,description,stock");
        writer.println("9787302423287,Java核心技术,Cay Horstmann,机械工业出版社,2024-01-15,计算机,经典Java教材,10");
        writer.flush();
    }
}
