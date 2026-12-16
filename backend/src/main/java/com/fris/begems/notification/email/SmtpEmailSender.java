package com.fris.begems.notification.email;

import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

public class SmtpEmailSender implements EmailSender {

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String fromName;

    public SmtpEmailSender(JavaMailSender mailSender, String fromAddress, String fromName) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.fromName = fromName;
    }

    @Override
    public void send(EmailMessage message) {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        try {
            boolean multipart = message.html() != null;
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, multipart);
            if (fromAddress != null && !fromAddress.isBlank()) {
                helper.setFrom(fromAddress, fromName);
            }
            helper.setTo(message.toAddress());
            helper.setSubject(message.subject());
            if (multipart) {
                helper.setText(message.text(), message.html());
            } else {
                helper.setText(message.text());
            }
        } catch (jakarta.mail.MessagingException | java.io.UnsupportedEncodingException e) {
            throw new MailException("Failed to build SMTP message", e) {
            };
        }
        mailSender.send(mimeMessage);
    }
}
