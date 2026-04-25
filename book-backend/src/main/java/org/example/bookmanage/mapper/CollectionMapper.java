// Backend source file for CollectionMapper.
package org.example.bookmanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.bookmanage.entity.Collection;

import java.util.List;
import java.util.Map;

@Mapper
public interface CollectionMapper extends BaseMapper<Collection> {
    
    

    @Select("SELECT book_id as bookId, COUNT(*) as count FROM collection GROUP BY book_id ORDER BY count DESC LIMIT #{limit}")
    List<Map<String, Object>> getHotCollectionBooks(@Param("limit") Integer limit);
    
    

    @Select("<script>SELECT book_id as bookId, COUNT(*) as count FROM collection WHERE book_id IN " +
            "<foreach item='item' collection='bookIds' open='(' separator=',' close=')'>" +
            "#{item}" +
            "</foreach>" +
            " GROUP BY book_id ORDER BY count DESC</script>")
    List<Map<String, Object>> getHotCollectionBooksWithIds(@Param("bookIds") List<Long> bookIds);
} 