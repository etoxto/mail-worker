package com.company.mail.worker.config;

import java.nio.charset.StandardCharsets;
import java.util.Properties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

@Configuration
public class MailSenderConfig {

    @Bean
    public JavaMailSender javaMailSender(
            @Value("${mail.smtp.host}") String host,
            @Value("${mail.smtp.port}") int port,
            @Value("${mail.smtp.username:}") String username,
            @Value("${mail.smtp.password:}") String password) {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost(host);
        mailSender.setPort(port);
        mailSender.setUsername(username);
        mailSender.setPassword(password);
        mailSender.setDefaultEncoding(StandardCharsets.UTF_8.name());

        Properties properties = mailSender.getJavaMailProperties();
        boolean authenticationEnabled = username != null && !username.isBlank();
        properties.put("mail.smtp.auth", Boolean.toString(authenticationEnabled));
        properties.put("mail.smtp.starttls.enable", Boolean.TRUE.toString());
        properties.put("mail.transport.protocol", "smtp");
        return mailSender;
    }
}
