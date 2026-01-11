package com.company.mail.worker.service;

import com.company.mail.worker.dto.OutgoingMailEvent;
import com.company.mail.worker.entity.MessageEntity;
import com.company.mail.worker.entity.MessageStatus;
import com.company.mail.worker.repository.MessageRepository;
import jakarta.mail.MessagingException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class MailWorkerService {

    private static final Logger log = LoggerFactory.getLogger(MailWorkerService.class);

    private final JavaMailSender mailSender;
    private final MessageRepository messageRepository;

    public MailWorkerService(JavaMailSender mailSender, MessageRepository messageRepository) {
        this.mailSender = mailSender;
        this.messageRepository = messageRepository;
    }

    public void process(OutgoingMailEvent event) {
        if (event == null || event.messageId() == null) {
            log.warn("Received invalid mail event: {}", event);
            return;
        }

        try {
            sendEmail(event);
            updateMessageStatus(event.messageId(), MessageStatus.SENT, Instant.now());
            log.info("Mail {} sent to {}", event.messageId(), event.to());
        } catch (MessagingException | MailException ex) {
            updateMessageStatus(event.messageId(), MessageStatus.FAILED, null);
            log.error("Failed to send mail {}: {}", event.messageId(), ex.getMessage(), ex);
            throw new IllegalStateException("Failed to process outgoing mail %s".formatted(event.messageId()), ex);
        }
    }

    private void sendEmail(OutgoingMailEvent event) throws MessagingException {
        var mimeMessage = mailSender.createMimeMessage();
        var helper = new MimeMessageHelper(mimeMessage, false, StandardCharsets.UTF_8.name());
        helper.setFrom(event.from());
        helper.setTo(event.to());
        helper.setSubject(event.subject());
        helper.setText(event.body(), false);
        mailSender.send(mimeMessage);
    }

    private void updateMessageStatus(Long messageId, MessageStatus status, Instant sentAt) {
        Optional<MessageEntity> message = messageRepository.findById(messageId);
        if (message.isEmpty()) {
            log.warn("Message {} not found in metadata store", messageId);
            return;
        }

        MessageEntity entity = message.get();
        entity.setStatus(status);
        entity.setSentAt(sentAt);
        messageRepository.save(entity);
    }
}
