package com.thosem.abiijava.service.email;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
public class AfterCommitEmailPublisher {
    private final ApplicationEventPublisher eventPublisher;

    public AfterCommitEmailPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void publish(String to, String subject, String body) {
        eventPublisher.publishEvent(new AfterCommitEmailEvent(to, subject, body));
    }
}
