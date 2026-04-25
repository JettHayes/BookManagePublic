// Backend source file for RedisConfig.
package org.example.bookmanage.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableCaching
public class RedisConfig {

    private static final Logger logger = LoggerFactory.getLogger(RedisConfig.class);

    

    @Bean
    public ApplicationRunner redisConnectionCheck(RedisConnectionFactory connectionFactory) {
        return args -> {
            try {
                connectionFactory.getConnection().ping();
                logger.info("Redis连接检查成功！缓存服务已就绪。");
            } catch (Exception e) {
                logger.error("=========================================================");
                logger.error("【致命错误】Redis 服务未启动或连接失败！");
                logger.error("Redis 连接配置不可用，请检查当前环境配置。");
                logger.error("请确保缓存服务已启动并允许当前应用连接。");
                logger.error("=========================================================");
                throw new RuntimeException("Redis 服务未启动，阻止应用继续启动！", e);
            }
        };
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.afterPropertiesSet();
        return template;
    }

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(30))
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(new GenericJackson2JsonRedisSerializer()));

        
        Map<String, RedisCacheConfiguration> cacheConfigs = new HashMap<>();
        
        cacheConfigs.put("userCFRecommendations", defaultConfig.entryTtl(Duration.ofMinutes(15)));
        cacheConfigs.put("itemCFRecommendations", defaultConfig.entryTtl(Duration.ofMinutes(15)));
        cacheConfigs.put("contentBasedRecommendations", defaultConfig.entryTtl(Duration.ofMinutes(15)));
        
        cacheConfigs.put("sysConfig", defaultConfig.entryTtl(Duration.ofHours(1)));
        cacheConfigs.put("sysConfigValue", defaultConfig.entryTtl(Duration.ofHours(1)));
        
        cacheConfigs.put("categories", defaultConfig.entryTtl(Duration.ofHours(1)));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(cacheConfigs)
                .build();
    }
}
