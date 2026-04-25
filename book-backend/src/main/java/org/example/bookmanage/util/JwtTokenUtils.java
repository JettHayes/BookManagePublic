// Backend source file for JwtTokenUtils.
package org.example.bookmanage.util;

import cn.hutool.core.date.DateUtil;
import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTDecodeException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.example.bookmanage.entity.User;
import org.example.bookmanage.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Date;

@Component
public class JwtTokenUtils {
    private static UserService staticUserService;
    @Resource
    private UserService userService;
    public static final Logger LOGGER = LoggerFactory.getLogger(JwtTokenUtils.class);
    
    @PostConstruct
    public void setUserService() {
        staticUserService = userService;
    }
    
    public static String genToken(String userId, String sign) {
        return JWT.create()
                .withAudience(userId)
                .withExpiresAt(DateUtil.offsetHour(new Date(), 2))
                .sign(Algorithm.HMAC256(sign));
    }
    
    public static User getCurrentUser() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                LOGGER.error("获取当前请求上下文失败");
                return null;
            }
            
            HttpServletRequest request = attributes.getRequest();
            String token = request.getHeader("token");

            if (StringUtils.isBlank(token)) {
                LOGGER.warn("获取token失败，token为空");
                return null;
            }
            
            String userId;
            try {
                DecodedJWT jwt = JWT.decode(token);
                if (jwt.getAudience() == null || jwt.getAudience().isEmpty()) {
                    LOGGER.error("token中不包含用户ID信息");
                    return null;
                }
                userId = jwt.getAudience().get(0);
            } catch (JWTDecodeException e) {
                LOGGER.error("解析token失败，token可能已损坏", e);
                return null;
            }
            
            try {
                DecodedJWT jwt = JWT.decode(token);
                Date expiresAt = jwt.getExpiresAt();
                if (expiresAt != null && expiresAt.before(new Date())) {
                    LOGGER.warn("token已过期");
                    return null;
                }
            } catch (Exception e) {
                LOGGER.error("检查token过期失败", e);
                return null;
            }
            
            if (StringUtils.isBlank(userId)) {
                LOGGER.error("从token中获取的用户ID为空");
                return null;
            }
            
            Long userIdLong;
            try {
                userIdLong = Long.valueOf(userId);
            } catch (NumberFormatException e) {
                LOGGER.error("从token中获取的用户ID无效", e);
                return null;
            }
            
            return staticUserService.getUserById(userIdLong);
            
        } catch (Exception e) {
            LOGGER.error("获取当前用户信息失败", e);
            return null;
        }
    }
    
    public static boolean verifyToken(String token, String sign) {
        try {
            JWTVerifier verifier = JWT.require(Algorithm.HMAC256(sign)).build();
            verifier.verify(token);
            return true;
        } catch (JWTVerificationException e) {
            LOGGER.error("token验证失败", e);
            return false;
        }
    }

}
