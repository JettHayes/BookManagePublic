// Backend source file for BookMapper.
package org.example.bookmanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.bookmanage.entity.Book;

import java.util.List;
import java.util.Map;

@Mapper
public interface BookMapper extends BaseMapper<Book> {

    

    @Select("SELECT bc.id AS categoryId, bc.name AS categoryName, COUNT(b.id) AS bookCount " +
            "FROM book b " +
            "JOIN book_category bc ON b.category_id = bc.id " +
            "WHERE b.status = 1 " +
            "GROUP BY bc.id, bc.name " +
            "ORDER BY bookCount DESC")
    List<Map<String, Object>> selectCategoryDistribution();

    

    @Select("SELECT title, borrowed_count AS borrowCount " +
            "FROM book " +
            "WHERE status = 1 " +
            "ORDER BY borrowed_count DESC " +
            "LIMIT #{limit}")
    List<Map<String, Object>> selectHotBooks(@Param("limit") int limit);

    @Select("SELECT bc.name AS categoryName, COALESCE(SUM(b.borrowed_count), 0) AS borrowCount " +
            "FROM book b " +
            "JOIN book_category bc ON b.category_id = bc.id " +
            "WHERE b.status = 1 " +
            "GROUP BY bc.id, bc.name " +
            "HAVING COALESCE(SUM(b.borrowed_count), 0) > 0 " +
            "ORDER BY borrowCount DESC " +
            "LIMIT #{limit}")
    List<Map<String, Object>> selectHotCategoryWordCloud(@Param("limit") int limit);

    

    @Select("SELECT b.title, COALESCE(b.avg_score, 0) as rating " +
            "FROM book b " +
            "WHERE b.status = 1 " +
            "ORDER BY rating DESC " +
            "LIMIT #{limit}")
    List<Map<String, Object>> selectTopRatedBooks(@Param("limit") Integer limit);

}
