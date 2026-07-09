package com.thosem.abiijava.service.email;

public record AfterCommitEmailEvent(String to, String subject, String body) {
}
