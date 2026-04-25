// Backend source file for MailService.
package org.example.bookmanage.service;

import jakarta.annotation.Resource;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.example.bookmanage.exception.ServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

@Service
public class MailService {
    private static final Logger LOGGER = LoggerFactory.getLogger(MailService.class);

    @Resource
    private JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromAddress;

    @Value("${mail.forget-code.subject}")
    private String forgetCodeSubject;

    @Value("${mail.forget-code.from-name}")
    private String fromName;

    public void sendForgetPasswordCode(String toEmail, String code, long ttlMinutes) {
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(new InternetAddress(fromAddress, fromName, StandardCharsets.UTF_8.name()));
            helper.setTo(toEmail);
            helper.setSubject(forgetCodeSubject);
            helper.setText(buildHtmlBody(code, ttlMinutes), true);
            mailSender.send(message);
            LOGGER.info("忘记密码验证码邮件已发送: ttl={}min", ttlMinutes);
        } catch (MessagingException | UnsupportedEncodingException e) {
            LOGGER.error("忘记密码验证码邮件发送失败", e);
            throw new ServiceException("验证码邮件发送失败，请稍后重试");
        }
    }

    private String buildHtmlBody(String code, long ttlMinutes) {
        return "<div style=\"font-family:-apple-system,Segoe UI,PingFang SC,Microsoft YaHei,sans-serif;"
                + "max-width:480px;margin:0 auto;padding:32px 24px;color:#1F2937;background:#F8FAFC;"
                + "border-radius:12px;\">"
                + "<h2 style=\"margin:0 0 16px;font-size:20px;color:#0F172A;\">图书管理系统</h2>"
                + "<p style=\"margin:0 0 12px;font-size:14px;line-height:1.6;color:#475569;\">"
                + "您正在重置账号密码，请在重置页面输入下方验证码完成操作：</p>"
                + "<div style=\"margin:20px 0;padding:18px 24px;background:#FFFFFF;border:1px solid #E2E8F0;"
                + "border-radius:8px;text-align:center;letter-spacing:8px;font-size:30px;font-weight:600;"
                + "color:#0F172A;font-family:Menlo,Consolas,monospace;\">" + code + "</div>"
                + "<p style=\"margin:0 0 8px;font-size:13px;color:#64748B;line-height:1.6;\">"
                + "验证码 " + ttlMinutes + " 分钟内有效，请勿泄露给他人。</p>"
                + "<p style=\"margin:0;font-size:13px;color:#64748B;line-height:1.6;\">"
                + "若非本人操作，请忽略本邮件，您的账号仍是安全的。</p>"
                + "</div>";
    }
}
