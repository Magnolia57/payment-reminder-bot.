package org.example;

import jakarta.persistence.criteria.CriteriaBuilder;
import org.example.entities.Invoice;
import org.example.entities.InvoiceStatus;
import org.example.repositories.InvoiceRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.time.LocalDate;
import java.util.List;

@Service
public class NoticeService {
    private final InvoiceRepository invoiceRepository;
    private final NoticeHandler noticeHandler;
    private final MessageSender messageSender;

    public NoticeService(InvoiceRepository invoiceRepository, NoticeHandler noticeHandler,MessageSender messageSender) {
        this.invoiceRepository = invoiceRepository;
        this.noticeHandler = noticeHandler;
        this.messageSender = messageSender;
    }

    @Scheduled(cron = "0 0 10 * * *")
    public void checkInvoicesForReminder() {
        LocalDate today = LocalDate.now();
        LocalDate threeDaysFromNow = today.plusDays(3);
        List<Invoice> invoices = invoiceRepository.findByDateExpirationBetween(today, threeDaysFromNow);
        for (Invoice invoice : invoices) {
            if (invoice.getClient() != null) {
                if (invoice.getStatus().equals(InvoiceStatus.CREATED) || invoice.getStatus().equals(InvoiceStatus.PAYMENT_SENT) ){
                SendMessage noticeMessage = noticeHandler.assembleNotice(invoice);
                messageSender.executeMessage(noticeMessage);
                }
            }
        }
    }
    public void sendPaymentConfirmationRequest(Invoice invoice){
        SendMessage sendPaymentMessage = noticeHandler.assemblePaymentConfirmationRequest(invoice);
        messageSender.executeMessage(sendPaymentMessage);
    }
    public void sendPaymentConfirmationNotice (Invoice invoice){
        SendMessage sendConfirmMessage = noticeHandler.assemblePaymentConfirmationNotice(invoice);
        messageSender.executeMessage(sendConfirmMessage);
    }
    public void sendPaymentRejectionNotice (Invoice invoice){
        SendMessage sendFailedMessage = noticeHandler.assemblePaymentRejectionNotice(invoice);
        messageSender.executeMessage(sendFailedMessage);
    }
}
