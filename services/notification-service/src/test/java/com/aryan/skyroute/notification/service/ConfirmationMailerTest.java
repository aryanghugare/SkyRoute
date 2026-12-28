package com.aryan.skyroute.notification.service;

import com.aryan.skyroute.common.dto.BaggagePolicyResponse;
import com.aryan.skyroute.common.dto.FareBenefits;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.event.BookedPassenger;
import com.aryan.skyroute.common.event.BookingConfirmedEvent;
import com.aryan.skyroute.notification.config.MailSettings;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ConfirmationMailerTest {

    private final JavaMailSender sender = mock(JavaMailSender.class);
    private final ConfirmationMailer mailer =
            new ConfirmationMailer(sender, templates(), new MailSettings("SkyRoute <bookings@skyroute.local>"));

    private static SpringTemplateEngine templates() {
        ClassLoaderTemplateResolver files = new ClassLoaderTemplateResolver();
        files.setPrefix("templates/");
        files.setSuffix(".html");
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(files);
        return engine;
    }

    private static BookingConfirmedEvent.BookingConfirmedEventBuilder booking() {
        return BookingConfirmedEvent.builder().bookingReference("K7QX2M").contactName("Asha <b>Rao</b>")
                .contactEmail("asha@example.com").airlineName("Sky").flightNumber("SR101")
                .cabinClass(CabinClassType.ECONOMY)
                .departureCity("Delhi").departureAirportCode("DEL").departureTime(LocalDateTime.of(2027, 1, 4, 9, 30))
                .arrivalCity("Mumbai").arrivalAirportCode("BOM").arrivalTime(LocalDateTime.of(2027, 1, 4, 11, 45))
                .passengers(List.of(new BookedPassenger("Asha Rao", true, "1234567890123", "3A"),
                        new BookedPassenger("Ravi Rao", false, "1234567890124", "3B")))
                .fareName("Saver").fareTotal(new BigDecimal("9338.40")).seatTotal(BigDecimal.ZERO)
                .addOnTotal(new BigDecimal("350")).totalAmount(new BigDecimal("9688.40")).currency("INR")
                .razorpayPaymentId("pay_1");
    }

    @Test
    void theMailGoesToTheContactWithBothVersions() throws Exception {
        when(sender.createMimeMessage()).thenReturn(new JavaMailSenderImpl().createMimeMessage());

        mailer.send(booking().build());

        ArgumentCaptor<MimeMessage> mail = ArgumentCaptor.forClass(MimeMessage.class);
        verify(sender).send(mail.capture());
        assertThat(mail.getValue().getAllRecipients()[0]).hasToString("asha@example.com");
        assertThat(mail.getValue().getSubject()).isEqualTo("Booking K7QX2M confirmed: Delhi to Mumbai");
        assertThat(ConfirmationText.plain(booking().build()))
                .contains("Ravi Rao, seat 3B, ticket 1234567890124", "₹9,688.40");
    }

    @Test
    void optionalPartsAreLeftOutAndNamesAreEscaped() {
        String html = mailer.html(booking().build());

        assertThat(html).contains("K7QX2M", "09:30", "Delhi (DEL)", "1234567890123", "₹9,688.40", "Meals and extras",
                "Asha &lt;b&gt;Rao&lt;/b&gt;", "(child)");
        assertThat(html).doesNotContain("Baggage per traveler", "Included in your fare", "Terminal", "Seat selection",
                "null");
    }

    @Test
    void baggageBenefitsAndGateAreShownWhenKnown() {
        String html = mailer.html(booking().departureTerminal("T3").departureGate("22").durationMinutes(135)
                .benefits(FareBenefits.builder().fullRefund(true).partialRefund(true).loungeAccess(true).build())
                .baggagePolicy(BaggagePolicyResponse.builder().cabinPieces(1)
                        .cabinWeightPerPiece(new BigDecimal("7.00")).checkInPieces(0).build()).build());

        assertThat(html).contains("Terminal T3, Gate 22", "Sky SR101, Economy, 2 h 15 min", "Cabin: 1 bag, 7 kg each",
                "Check-in: not included", "Full refund, Lounge access");
    }

    @Test
    void aMailServerThatIsDownIsReportedSoTheEventIsRetried() {
        when(sender.createMimeMessage()).thenReturn(new JavaMailSenderImpl().createMimeMessage());
        doThrow(new MailSendException("down")).when(sender).send(any(MimeMessage.class));

        assertThatThrownBy(() -> mailer.send(booking().build())).isInstanceOf(MailSendException.class);
    }
}
