// Backend source file for BookCategoryMapper.
package org.example.bookmanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.example.bookmanage.entity.BookCategory;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BookCategoryMapper extends BaseMapper<BookCategory> {
} 