package com.company.mail.worker.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OutgoingMailEvent(
        Long messageId,
        String from,
        String to,
        String subject,
        String body
) {
}
