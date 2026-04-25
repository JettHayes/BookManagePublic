// Backend source file for CommentMapper.
package org.example.bookmanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.bookmanage.entity.Comment;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {
    
    

    @Select("SELECT c.* FROM comment c " +
            "WHERE c.book_id = #{bookId} AND c.parent_id IS NULL AND c.status = 1 " +
            "ORDER BY c.create_time DESC")
    Page<Comment> getCommentsByBookId(Page<Comment> page, @Param("bookId") Long bookId);
} 