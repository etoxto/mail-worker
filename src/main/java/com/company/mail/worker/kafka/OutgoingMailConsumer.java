package com.company.mail.worker.kafka;

import com.company.mail.worker.dto.OutgoingMailEvent;
import com.company.mail.worker.service.MailWorkerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OutgoingMailConsumer {

    private static final Logger log = LoggerFactory.getLogger(OutgoingMailConsumer.class);

    private final MailWorkerService mailWorkerService;

    public OutgoingMailConsumer(MailWorkerService mailWorkerService) {
        this.mailWorkerService = mailWorkerService;
    }

    @KafkaListener(topics = "${worker.kafka.topics.outgoing:outgoing-mail}", groupId = "${spring.kafka.consumer.group-id:mail-worker}")
    public void onMessage(OutgoingMailEvent event) {
        log.debug("Received mail event {}", event);
        mailWorkerService.process(event);
    }
}
