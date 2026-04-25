// Backend source file for RatingMapper.
package org.example.bookmanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.bookmanage.entity.Rating;

@Mapper
public interface RatingMapper extends BaseMapper<Rating> {
} 