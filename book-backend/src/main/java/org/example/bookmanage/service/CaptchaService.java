// Backend source file for CaptchaService.
package org.example.bookmanage.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.bookmanage.exception.ServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

@Service
public class CaptchaService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CaptchaService.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Environment environment;

    @Value("${captcha.secret:}")
    private String secret;

    @Value("${captcha.verify-url:https://captcha.example.com/siteverify}")
    private String verifyUrl;

    public CaptchaService(Environment environment) {
        this.environment = environment;
    }

    private boolean isProdProfile() {
        for (String p : environment.getActiveProfiles()) {
            if ("prod".equalsIgnoreCase(p)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasSecret() {
        return secret != null && !secret.isBlank();
    }

    public boolean isVerificationRequired() {
        if (isProdProfile()) {
            return true;
        }
        return hasSecret();
    }

    

    public void requireValidToken(String token, String remoteIp) {
        if (isProdProfile() && !hasSecret()) {
            throw new ServiceException("服务器未正确配置人机验证，请联系管理员");
        }
        if (!isVerificationRequired()) {
            return;
        }
        if (token == null || token.isBlank()) {
            throw new ServiceException("请完成人机验证");
        }
        if (!verify(token.trim(), remoteIp)) {
            throw new ServiceException("人机验证失败，请重试");
        }
    }

    private boolean verify(String token, String remoteIp) {
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("secret", secret.trim());
            form.add("response", token);
            if (remoteIp != null && !remoteIp.isBlank()) {
                form.add("remoteip", remoteIp.trim());
            }
            String raw = RestClient.create()
                    .post()
                    .uri(verifyUrl)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(String.class);
            if (raw == null || raw.isBlank()) {
                LOGGER.warn("Captcha verification response is empty");
                return false;
            }
            JsonNode root = objectMapper.readTree(raw);
            boolean ok = root.path("success").asBoolean(false);
            if (!ok) {
                LOGGER.warn("Captcha verification failed");
            }
            return ok;
        } catch (Exception e) {
            LOGGER.warn("Captcha verification request failed", e);
            return false;
        }
    }
}
