// Backend source file for BorrowRecordMapper.
package org.example.bookmanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.bookmanage.entity.BorrowRecord;

import java.util.List;
import java.util.Map;

@Mapper
public interface BorrowRecordMapper extends BaseMapper<BorrowRecord> {

    

    @Select("SELECT DATE_FORMAT(borrow_time, '%Y-%m') AS month, COUNT(*) AS count " +
            "FROM borrow_record " +
            "WHERE borrow_time >= DATE_SUB(CURDATE(), INTERVAL 12 MONTH) " +
            "GROUP BY month " +
            "ORDER BY month ASC")
    List<Map<String, Object>> selectMonthlyBorrowData();

    

    @Select("SELECT DATE_FORMAT(actual_return_time, '%Y-%m') AS month, COUNT(*) AS count " +
            "FROM borrow_record " +
            "WHERE actual_return_time IS NOT NULL " +
            "AND actual_return_time >= DATE_SUB(CURDATE(), INTERVAL 12 MONTH) " +
            "GROUP BY month " +
            "ORDER BY month ASC")
    List<Map<String, Object>> selectMonthlyReturnData();

    

    @Select("SELECT book_id AS bookId, COUNT(*) AS cnt FROM borrow_record " +
            "WHERE borrow_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) " +
            "AND status IN (1, 2, 3) GROUP BY book_id")
    List<Map<String, Object>> selectRecentBorrowCounts();

    

    @Select("SELECT " +
            "COALESCE(DATEDIFF(CURDATE(), MAX(borrow_time)), 9999) AS recency, " +
            "COUNT(*) AS frequency, " +
            "COALESCE(SUM(DATEDIFF(COALESCE(actual_return_time, CURDATE()), borrow_time)), 0) AS monetary " +
            "FROM borrow_record " +
            "WHERE user_id = #{userId} AND status IN (1, 2, 3)")
    Map<String, Object> selectUserRfmData(@Param("userId") Long userId);

    

    @Select("SELECT COUNT(*) FROM borrow_record " +
            "WHERE user_id = #{userId} " +
            "AND borrow_time >= DATE_SUB(CURDATE(), INTERVAL 1 YEAR) " +
            "AND status IN (1, 2, 3)")
    int selectUserYearlyFrequency(@Param("userId") Long userId);

    

    @Select("SELECT COUNT(*) FROM borrow_record " +
            "WHERE user_id = #{userId} AND status IN (1, 2, 3)")
    int selectUserTotalBorrowCount(@Param("userId") Long userId);

    

    @Select("SELECT status, COUNT(*) AS count FROM borrow_record GROUP BY status")
    List<Map<String, Object>> selectBorrowStatusDistribution();

    

    @Select("SELECT DAYOFWEEK(borrow_time) AS weekday, HOUR(borrow_time) AS hour, COUNT(*) AS count " +
            "FROM borrow_record " +
            "WHERE borrow_time IS NOT NULL " +
            "GROUP BY DAYOFWEEK(borrow_time), HOUR(borrow_time)")
    List<Map<String, Object>> selectBorrowTimeHeatmap();

    

    @Select("SELECT segment, COUNT(*) AS count " +
            "FROM (" +
            "SELECT CASE " +
            "WHEN borrowCount = 1 THEN '1次' " +
            "WHEN borrowCount BETWEEN 2 AND 3 THEN '2-3次' " +
            "WHEN borrowCount BETWEEN 4 AND 6 THEN '4-6次' " +
            "WHEN borrowCount BETWEEN 7 AND 10 THEN '7-10次' " +
            "ELSE '10次以上' END AS segment " +
            "FROM (" +
            "SELECT user_id, COUNT(*) AS borrowCount " +
            "FROM borrow_record " +
            "WHERE status IN (1, 2, 3) " +
            "GROUP BY user_id" +
            ") userBorrow" +
            ") grouped " +
            "GROUP BY segment")
    List<Map<String, Object>> selectUserBorrowFrequencyDistribution();
}
