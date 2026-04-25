// Backend source file for UserBehaviorService.
package org.example.bookmanage.service;

import jakarta.annotation.Resource;
import org.example.bookmanage.entity.UserBehavior;
import org.example.bookmanage.mapper.UserBehaviorMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class UserBehaviorService {
    private static final Logger logger = LoggerFactory.getLogger(UserBehaviorService.class);

    @Resource
    private UserBehaviorMapper userBehaviorMapper;

    

    public void recordBehavior(Long userId, Long bookId, Integer behaviorType) {
        try {
            UserBehavior behavior = new UserBehavior();
            behavior.setUserId(userId);
            behavior.setBookId(bookId);
            behavior.setBehaviorType(behaviorType);
            userBehaviorMapper.insert(behavior);
        } catch (Exception e) {
            logger.error("记录用户行为失败: userId={}, bookId={}, type={}, error={}",
                    userId, bookId, behaviorType, e.getMessage());
        }
    }
}
