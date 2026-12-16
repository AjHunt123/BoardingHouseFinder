package com.boardinghousefinder.service;

import com.boardinghousefinder.integration.email.EmailClient;
import com.boardinghousefinder.integration.email.EmailMessage;
import com.boardinghousefinder.integration.email.EmailResult;
import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.service.impl.ReservationEmailServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationEmailServiceImplTest {

    private static Reservation reservation() {
        return Reservation.builder().id("r1").studentId("s1").studentName("Maria <b>Cruz</b>").landlordId("l1")
                .boardingHouseName("Sunrise House").roomLabel("Single room").decisionNote("Full <script>").build();
    }

    private static UserRepository users(UserAccount account) {
        return new UserRepository() {
            public Optional<UserAccount> findById(String uid) { return Optional.ofNullable(account); }
            public void save(UserAccount a) { }
            public List<UserAccount> findAll(int limit) { return List.of(); }
            public List<UserAccount> findByAccountStatuses(List<com.boardinghousefinder.model.AccountStatus> s) { return List.of(); }
        };
    }

    @Test
    void approvalEmailGoesToTheStudentsAddress() {
        List<EmailMessage> sent = new ArrayList<>();
        EmailClient client = m -> { sent.add(m); return EmailResult.sent("id"); };
        UserAccount student = UserAccount.builder().uid("s1").email("maria@example.com").fullName("Maria").build();

        EmailResult result = new ReservationEmailServiceImpl(users(student), client).notifyStudentApproved(reservation());

        assertEquals(EmailResult.Status.SENT, result.status());
        assertEquals("maria@example.com", sent.get(0).toEmail());
        assertTrue(sent.get(0).subject().contains("approved"));
    }

    @Test
    void userTextIsEscapedSoItCannotInjectHtml() {
        List<EmailMessage> sent = new ArrayList<>();
        EmailClient client = m -> { sent.add(m); return EmailResult.sent("id"); };
        UserAccount student = UserAccount.builder().uid("s1").email("maria@example.com").fullName("Maria").build();

        new ReservationEmailServiceImpl(users(student), client).notifyStudentDeclined(reservation());

        assertFalse(sent.get(0).htmlBody().contains("<script>"));
        assertTrue(sent.get(0).htmlBody().contains("&lt;script&gt;"));
    }

    @Test
    void aUserWithoutAnEmailIsSkipped() {
        EmailClient client = m -> { throw new AssertionError("must not be called"); };
        UserAccount noEmail = UserAccount.builder().uid("s1").fullName("Maria").build();

        EmailResult result = new ReservationEmailServiceImpl(users(noEmail), client).notifyStudentApproved(reservation());

        assertEquals(EmailResult.Status.SKIPPED, result.status());
    }

    @Test
    void aBrokenLookupNeverThrows() {
        UserRepository broken = new UserRepository() {
            public Optional<UserAccount> findById(String uid) { throw new IllegalStateException("db down"); }
            public void save(UserAccount a) { }
            public List<UserAccount> findAll(int limit) { return List.of(); }
            public List<UserAccount> findByAccountStatuses(List<com.boardinghousefinder.model.AccountStatus> s) { return List.of(); }
        };

        EmailResult result = new ReservationEmailServiceImpl(broken, m -> EmailResult.sent("x")).notifyStudentApproved(reservation());

        assertEquals(EmailResult.Status.FAILED, result.status());
    }
}
