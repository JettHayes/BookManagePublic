// Backend source file for SysConfigService.
package org.example.bookmanage.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.annotation.Resource;
import org.example.bookmanage.VO.ListVO;
import org.example.bookmanage.entity.SysConfig;
import org.example.bookmanage.mapper.SysConfigMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class SysConfigService {
    private static final Logger LOGGER = LoggerFactory.getLogger(SysConfigService.class);
    
    @Resource
    private SysConfigMapper sysConfigMapper;
    
    

    @Cacheable(value = "sysConfigValue", key = "#key")
    public String getConfigValue(String key, String defaultValue) {
        LambdaQueryWrapper<SysConfig> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysConfig::getConfigKey, key);
        
        SysConfig config = sysConfigMapper.selectOne(queryWrapper);
        return config != null ? config.getConfigValue() : defaultValue;
    }
    
    

    @CacheEvict(value = {"sysConfig", "sysConfigValue"}, allEntries = true)
    public void updateConfigValue(String key, String value) {
        LambdaQueryWrapper<SysConfig> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysConfig::getConfigKey, key);
        
        SysConfig config = sysConfigMapper.selectOne(queryWrapper);
        if (config != null) {
            config.setConfigValue(value);
            sysConfigMapper.updateById(config);
        } else {
            config = new SysConfig();
            config.setConfigKey(key);
            config.setConfigValue(value);
            config.setDescription(key);
            sysConfigMapper.insert(config);
        }
    }
    
    

    @Cacheable(value = "sysConfig", key = "'all'")
    public ListVO<SysConfig> getAllConfigs() {
        LOGGER.info("查询所有系统配置");
        return new ListVO<>(sysConfigMapper.selectList(null));
    }
    
    

    @Cacheable(value = "sysConfig", key = "#key")
    public SysConfig getConfigByKey(String key) {
        LOGGER.info("根据KEY查询配置: {}", key);
        LambdaQueryWrapper<SysConfig> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysConfig::getConfigKey, key);
        return sysConfigMapper.selectOne(queryWrapper);
    }
    
    

    @CacheEvict(value = {"sysConfig", "sysConfigValue"}, allEntries = true)
    public boolean updateConfig(SysConfig config) {
        LOGGER.info("更新配置: {}", config.getConfigKey());
        LambdaQueryWrapper<SysConfig> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysConfig::getConfigKey, config.getConfigKey());
        
        SysConfig existConfig = sysConfigMapper.selectOne(queryWrapper);
        if (existConfig != null) {
            config.setId(existConfig.getId()); 
            return sysConfigMapper.updateById(config) > 0;
        }
        return false;
    }
    
    

    @CacheEvict(value = {"sysConfig", "sysConfigValue"}, allEntries = true)
    public boolean addConfig(SysConfig config) {
        LOGGER.info("添加配置: {}", config.getConfigKey());
        return sysConfigMapper.insert(config) > 0;
    }
    
    

    @CacheEvict(value = {"sysConfig", "sysConfigValue"}, allEntries = true)
    public boolean deleteConfig(String key) {
        LOGGER.info("删除配置: {}", key);
        LambdaQueryWrapper<SysConfig> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysConfig::getConfigKey, key);
        return sysConfigMapper.delete(queryWrapper) > 0;
    }
} 
