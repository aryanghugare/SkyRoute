package com.aryan.skyroute.notification.service;

import com.aryan.skyroute.common.event.BookingConfirmedEvent;
import com.aryan.skyroute.notification.config.MailSettings;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.nio.charset.StandardCharsets;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConfirmationMailer {

    private final JavaMailSender mails;
    private final ITemplateEngine templates;
    private final MailSettings settings;

    /** Throws if the mail server does not take the mail, so that Kafka delivers the event again. */
    public void send(BookingConfirmedEvent booking) {
        MimeMessage mail = mails.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(mail, true, StandardCharsets.UTF_8.name());
            helper.setFrom(settings.from());
            helper.setTo(booking.contactEmail());
            helper.setSubject("Booking " + booking.bookingReference() + " confirmed: " + booking.departureCity()
                    + " to " + booking.arrivalCity());
            helper.setText(ConfirmationText.plain(booking), html(booking));
        } catch (MessagingException e) {
            throw new MailPreparationException("Confirmation of " + booking.bookingReference(), e);
        }
        mails.send(mail);
        log.info("Confirmation of booking {} sent", booking.bookingReference());
    }

    String html(BookingConfirmedEvent booking) {
        Context context = new Context();
        context.setVariable("b", booking);
        context.setVariable("text", new ConfirmationText(booking));
        return templates.process("booking-confirmed", context);
    }
}
