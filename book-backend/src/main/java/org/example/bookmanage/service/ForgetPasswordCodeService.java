// Backend source file for ForgetPasswordCodeService.
package org.example.bookmanage.service;

import jakarta.annotation.Resource;
import org.example.bookmanage.exception.ServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ForgetPasswordCodeService {

    private static final String CODE_PREFIX = "forget:code:";
    private static final String SEND_LOCK_PREFIX = "forget:sendlock:";
    private static final String ATTEMPTS_PREFIX = "forget:attempts:";

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Value("${mail.forget-code.length}")
    private int codeLength;

    @Value("${mail.forget-code.ttl-minutes}")
    private long ttlMinutes;

    @Value("${mail.forget-code.send-interval-seconds}")
    private long sendIntervalSeconds;

    @Value("${mail.forget-code.max-attempts}")
    private int maxAttempts;

    

    public String generateAndStore(String email) {
        ValueOperations<String, String> ops = stringRedisTemplate.opsForValue();
        String lockKey = SEND_LOCK_PREFIX + email;
        Boolean locked = stringRedisTemplate.hasKey(lockKey);
        if (Boolean.TRUE.equals(locked)) {
            throw new ServiceException("发送过于频繁，请稍后再试");
        }

        String code = randomNumericCode(codeLength);
        ops.set(CODE_PREFIX + email, code, Duration.ofMinutes(ttlMinutes));
        stringRedisTemplate.delete(ATTEMPTS_PREFIX + email);
        ops.set(lockKey, "1", Duration.ofSeconds(sendIntervalSeconds));
        return code;
    }

    

    public void verify(String email, String inputCode) {
        if (inputCode == null || inputCode.isBlank()) {
            throw new ServiceException("请输入验证码");
        }
        String codeKey = CODE_PREFIX + email;
        String attemptsKey = ATTEMPTS_PREFIX + email;
        String storedCode = stringRedisTemplate.opsForValue().get(codeKey);
        if (storedCode == null) {
            throw new ServiceException("验证码不存在或已过期，请重新获取");
        }

        Long attempts = stringRedisTemplate.opsForValue().increment(attemptsKey);
        if (attempts != null && attempts == 1L) {
            Long codeTtl = stringRedisTemplate.getExpire(codeKey);
            if (codeTtl != null && codeTtl > 0) {
                stringRedisTemplate.expire(attemptsKey, Duration.ofSeconds(codeTtl));
            }
        }
        if (attempts != null && attempts > maxAttempts) {
            stringRedisTemplate.delete(codeKey);
            stringRedisTemplate.delete(attemptsKey);
            throw new ServiceException("尝试次数过多，请重新获取验证码");
        }

        if (!storedCode.equals(inputCode.trim())) {
            throw new ServiceException("验证码错误");
        }

        stringRedisTemplate.delete(codeKey);
        stringRedisTemplate.delete(attemptsKey);
    }

    public long getTtlMinutes() {
        return ttlMinutes;
    }

    private static String randomNumericCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ThreadLocalRandom.current().nextInt(10));
        }
        return sb.toString();
    }
}
