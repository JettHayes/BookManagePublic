// Backend source file for RfmService.
package org.example.bookmanage.service;

import jakarta.annotation.Resource;
import org.example.bookmanage.mapper.BorrowRecordMapper;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class RfmService {

    @Resource
    private BorrowRecordMapper borrowRecordMapper;

    

    public String getUserSegment(Long userId) {

        
        
        
        
        int totalCount = borrowRecordMapper.selectUserTotalBorrowCount(userId);
        if (totalCount == 0) {
            return "新用户";
        }

        
        
        
        Map<String, Object> rfmData = borrowRecordMapper.selectUserRfmData(userId);

        
        int recency = ((Number) rfmData.get("recency")).intValue();

        
        int frequency = borrowRecordMapper.selectUserYearlyFrequency(userId);

        
        long monetary = ((Number) rfmData.get("monetary")).longValue();

        
        
        

        
        
        
        if (recency <= 30 && frequency >= 8 && monetary >= 60) {
            return "核心读者";
        }

        
        
        
        if (recency <= 60 && frequency >= 4) {
            return "活跃读者";
        }

        
        
        
        if (recency <= 30 && frequency <= 3) {
            return "回流读者";
        }

        
        
        
        
        if (recency > 90 && frequency <= 3) {
            return "沉睡读者";
        }

        
        
        
        return "普通读者";
    }
}
