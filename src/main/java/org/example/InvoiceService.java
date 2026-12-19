package org.example;

import jakarta.persistence.criteria.CriteriaBuilder;
import org.example.entities.Invoice;
import org.example.entities.InvoiceStatus;
import org.example.entities.User;
import org.example.repositories.InvoiceRepository;
import org.example.repositories.UserRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class InvoiceService {
    private final UserRepository userRepository;
    private final InvoiceRepository invoiceRepository;

    public InvoiceService(UserRepository userRepository, InvoiceRepository invoiceRepository) {
        this.userRepository = userRepository;
        this.invoiceRepository = invoiceRepository;
    }

    public InvoiceLinkResult invoiceLink(String inviteCode, long telegramUserId, String userName) {
        Optional<Invoice> invoiceOptional = invoiceRepository.findByInviteCode(inviteCode);
        if (invoiceOptional.isEmpty()) {
            return InvoiceLinkResult.INVOICE_NOT_FOUND;
        }
        Invoice invoice = invoiceOptional.get();
        Long freelancerTelegramId = invoice.getFreelancer().getTelegramId();
        if (freelancerTelegramId.equals(telegramUserId)) {
            return InvoiceLinkResult.SELF_LINK;
        }
        User client;
        Optional<User> clientOptional = userRepository.findByTelegramId(telegramUserId);
        if (clientOptional.isEmpty()) {
            client = new User();
            client.setTelegramId(telegramUserId);
            client.setUserName(userName);
            userRepository.save(client);
        } else {
            client = clientOptional.get();
        }
        invoice.setClient(client);
        invoiceRepository.save(invoice);
        return InvoiceLinkResult.CLIENT_ATTACHED;
    }

    public Optional<Invoice> createInvoice(long telegramUserId) {
        Invoice invoice = new Invoice();
        UUID randomUUID = UUID.randomUUID();
        String inviteCode = randomUUID.toString();
        invoice.setInviteCode(inviteCode);
        Optional<User> userOptional = userRepository.findByTelegramId(telegramUserId);
        if (userOptional.isEmpty()) {
            return Optional.empty();
        }
        User user = userOptional.get();
        invoice.setFreelancer(user);
        invoice.setPaidSum(BigDecimal.ZERO);
        invoice.setDateOfCreation(LocalDate.now());
        invoice.setStatus(InvoiceStatus.CREATED);
        return Optional.of(invoice);

    }

    public AmountResult setAmount(Invoice invoice, String userText) {
        String normalizedText = userText.replace(',', '.');
        try {
            BigDecimal amount = new BigDecimal(normalizedText.trim());
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                return AmountResult.INVALID_AMOUNT;
            }
            invoice.setTotalSum(amount);
            return AmountResult.AMOUNT_SAVED;
        } catch (NumberFormatException e) {
            return AmountResult.INVALID_FORMAT;
        }
    }

    public DateResult setDate(Invoice invoice, String userText) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        try {
            LocalDate deadline = LocalDate.parse(userText.trim(), formatter);
            if (deadline.isBefore(LocalDate.now())) {
                return DateResult.PAST_DATE;
            }
            invoice.setDateExpiration(deadline);
            return DateResult.SAVED_DATE;
        } catch (DateTimeParseException e) {
            return DateResult.INVALID_FORMAT;
        }
    }

    public boolean trySaveInvoice(Invoice invoice) {
        if (invoice.getClientName() != null && !invoice.getClientName().isBlank() && invoice.getFreelancer() != null
                && invoice.getService() != null && !invoice.getService().isBlank()
                && invoice.getDateOfCreation() != null && invoice.getDateExpiration() != null
                && invoice.getPaidSum() != null && invoice.getTotalSum() != null) {
            invoiceRepository.save(invoice);
            return true;
        } else {
            return false;
        }
    }

    public List<Invoice> getInvoicesByFreelancer(long telegramUserId) {
        Optional<User> userOptional = userRepository.findByTelegramId(telegramUserId);
        if (userOptional.isEmpty()) {
            return List.of();
        }
        User user = userOptional.get();
        List<Invoice> freelancerInvoices = invoiceRepository.findByFreelancer(user);
        return freelancerInvoices;

    }

    public List<Invoice> getInvoicesByClient(long telegramUserId) {
        Optional<User> userOptional = userRepository.findByTelegramId(telegramUserId);
        if (userOptional.isEmpty()) {
            return List.of();
        }
        User user = userOptional.get();
        List<Invoice> clientInvoices = invoiceRepository.findByStatusNotAndClient(InvoiceStatus.PAYMENT_ACCEPTED, user);
        return clientInvoices;
    }

    public void markPaymentSent (Invoice invoice){
        invoice.setStatus(InvoiceStatus.PAYMENT_SENT);
        invoiceRepository.save(invoice);
    }
    public void confirmPayment (Invoice invoice){
        invoice.setStatus(InvoiceStatus.PAYMENT_ACCEPTED);
        invoice.setPaidSum(invoice.getTotalSum());
        invoiceRepository.save(invoice);
    }
    public void rejectPayment (Invoice invoice){
        invoice.setStatus(InvoiceStatus.CREATED);
        invoiceRepository.save(invoice);
    }
}