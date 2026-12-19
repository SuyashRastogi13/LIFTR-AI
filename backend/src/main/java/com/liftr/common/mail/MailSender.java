package com.liftr.common.mail;

/** Sends one email. Two versions: Brevo (real email) and a log-only one for local use. */
public interface MailSender {

    void send(String toEmail, String toName, String subject, String text, String html);

    /** Same, with one file attached (for example the data export PDF). */
    void send(String toEmail, String toName, String subject, String text, String html, Attachment attachment);

    record Attachment(String fileName, byte[] content) {
    }

    /** False when no email service is set up, so links only appear in the server log. */
    boolean isConfigured();
}
