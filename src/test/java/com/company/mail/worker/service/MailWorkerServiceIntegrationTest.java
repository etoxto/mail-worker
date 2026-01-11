package com.company.mail.worker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.company.mail.worker.dto.OutgoingMailEvent;
import com.company.mail.worker.entity.MessageEntity;
import com.company.mail.worker.entity.MessageStatus;
import com.company.mail.worker.repository.MessageRepository;
import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.Message;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
class MailWorkerServiceIntegrationTest {

    @RegisterExtension
    static final GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP)
            .withConfiguration(new GreenMailConfiguration().withUser("test", "test"))
            .withPerMethodLifecycle(true);

    @Autowired
    private MailWorkerService mailWorkerService;

    @Autowired
    private MessageRepository messageRepository;

    @Test
    void sendsMailAndUpdatesStatus() throws Exception {
        MessageEntity entity = new MessageEntity();
        entity.setRecipient("user@example.com");
        entity.setSubject("Test subject");
        entity.setBody("Test body");
        entity.setStatus(MessageStatus.PENDING);
        MessageEntity persisted = messageRepository.save(entity);

        OutgoingMailEvent event = new OutgoingMailEvent(
                persisted.getId(),
                "no-reply@example.com",
                "user@example.com",
                "Test subject",
                "Test body");

        mailWorkerService.process(event);
        greenMail.waitForIncomingEmail(2000, 1);
        MimeMessage[] messages = greenMail.getReceivedMessages();
        assertThat(messages).hasSize(1);
        assertThat(messages[0].getRecipients(Message.RecipientType.TO)[0].toString()).isEqualTo("user@example.com");

        MessageEntity updated = messageRepository.findById(persisted.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(MessageStatus.SENT);
        assertThat(updated.getSentAt()).isNotNull();
    }

    @Test
    void marksMessageAsFailedWhenSendThrowsException() {
        MessageEntity entity = new MessageEntity();
        entity.setRecipient("user@example.com");
        entity.setSubject("Test subject");
        entity.setBody("Test body");
        entity.setStatus(MessageStatus.PENDING);
        MessageEntity persisted = messageRepository.save(entity);

        OutgoingMailEvent event = new OutgoingMailEvent(
                persisted.getId(),
                "no-reply@example.com",
                "user@example.com",
                "Test subject",
                "Test body");

        greenMail.stop();

        assertThatThrownBy(() -> mailWorkerService.process(event))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to process outgoing mail");

        MessageEntity updated = messageRepository.findById(persisted.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(MessageStatus.FAILED);
        assertThat(updated.getSentAt()).isNull();
    }
}
