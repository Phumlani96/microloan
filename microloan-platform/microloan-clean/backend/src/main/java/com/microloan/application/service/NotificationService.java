package com.microloan.application.service;
import com.microloan.domain.entity.*;
import com.microloan.domain.enums.NotificationType;
import com.microloan.domain.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.util.*;

@Service @RequiredArgsConstructor @Slf4j
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final JavaMailSender mailSender;

    public void notifyLoanApproved(Loan loan) {
        String msg = String.format("Congratulations %s! Your loan of R%.2f has been approved and disbursed.",
            loan.getUser().getFullName(), loan.getApprovedAmount());
        save(loan.getUser(), NotificationType.LOAN_APPROVED, "Loan Approved", msg, loan.getId());
        sendEmail(loan.getUser().getEmail(), "Loan Approved - MicroLend", msg);
    }

    public void notifyLoanRejected(Loan loan) {
        String msg = String.format("Hi %s, your loan application has been declined. Reason: %s",
            loan.getUser().getFullName(), loan.getRejectionReason());
        save(loan.getUser(), NotificationType.LOAN_REJECTED, "Application Declined", msg, loan.getId());
        sendEmail(loan.getUser().getEmail(), "Loan Update - MicroLend", msg);
    }

    public void notifyLoanDisbursed(Loan loan) {
        String msg = String.format("R%.2f has been credited to your MicroLend wallet.", loan.getApprovedAmount());
        save(loan.getUser(), NotificationType.LOAN_DISBURSED, "Funds Disbursed", msg, loan.getId());
        sendEmail(loan.getUser().getEmail(), "Loan Disbursed - MicroLend", msg);
    }

    public void sendRepaymentReminder(Repayment r) {
        String msg = String.format("Reminder: R%.2f due on %s (installment #%d).",
            r.getTotalAmount(), r.getDueDate(), r.getInstallmentNumber());
        save(r.getLoan().getUser(), NotificationType.REPAYMENT_DUE, "Repayment Due Soon", msg, r.getId());
        sendEmail(r.getLoan().getUser().getEmail(), "Repayment Reminder - MicroLend", msg);
    }

    public void sendRepaymentSuccess(Repayment r) {
        String msg = String.format("Payment collected: R%.2f for installment #%d. Outstanding: R%.2f.",
            r.getTotalAmount(), r.getInstallmentNumber(), r.getLoan().getOutstandingBalance());
        save(r.getLoan().getUser(), NotificationType.REPAYMENT_SUCCESS, "Payment Collected", msg, r.getId());
    }

    public void sendRepaymentFailed(Repayment r) {
        String msg = String.format("URGENT: Could not collect R%.2f. Please top up your wallet.", r.getTotalAmount());
        save(r.getLoan().getUser(), NotificationType.REPAYMENT_FAILED, "Payment Failed", msg, r.getId());
        sendEmail(r.getLoan().getUser().getEmail(), "URGENT: Payment Failed - MicroLend", msg);
    }

    public void sendOverdueWarning(Repayment r) {
        String msg = String.format("WARNING: Repayment of R%.2f due %s is overdue.", r.getTotalAmount(), r.getDueDate());
        save(r.getLoan().getUser(), NotificationType.OVERDUE_WARNING, "Overdue Repayment", msg, r.getId());
        sendEmail(r.getLoan().getUser().getEmail(), "Overdue Notice - MicroLend", msg);
    }

    public void notifyOverdue(Loan loan) {
        String msg = String.format("Your loan %s has been marked DEFAULTED due to repeated payment failures.", loan.getId());
        save(loan.getUser(), NotificationType.OVERDUE_WARNING, "Loan Default Notice", msg, loan.getId());
        sendEmail(loan.getUser().getEmail(), "Loan Default Notice - MicroLend", msg);
    }

    public List<Notification> getUserNotifications(UUID userId) {
        return notificationRepository.findByUserIdOrderBySentAtDesc(userId);
    }

    public long getUnreadCount(UUID userId) { return notificationRepository.countByUserIdAndReadFalse(userId); }

    public void markRead(UUID id) {
        notificationRepository.findById(id).ifPresent(n -> { n.setRead(true); notificationRepository.save(n); });
    }

    private Notification save(User user, NotificationType type, String title, String message, UUID refId) {
        return notificationRepository.save(Notification.builder()
            .user(user).type(type).title(title).message(message).referenceId(refId).build());
    }

    @Async
    protected void sendEmail(String to, String subject, String body) {
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setTo(to); msg.setSubject(subject); msg.setText(body);
            msg.setFrom("noreply@microlend.com");
            mailSender.send(msg);
        } catch (Exception e) { log.warn("Email failed to {}: {}", to, e.getMessage()); }
    }
}
