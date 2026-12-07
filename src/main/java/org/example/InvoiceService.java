package org.example;

import org.example.entities.Invoice;
import org.example.entities.User;
import org.example.repositories.InvoiceRepository;
import org.example.repositories.UserRepository;

import java.util.Optional;

public class InvoiceService {
    private final UserRepository userRepository;
    private final InvoiceRepository invoiceRepository;

    public InvoiceService(UserRepository userRepository, InvoiceRepository invoiceRepository) {
        this.userRepository = userRepository;
        this.invoiceRepository = invoiceRepository;
    }
    public InvoiceLinkResult invoiceLink(String inviteCode,long telegramUserId) {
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
            userRepository.save(client);
        } else {
            client = clientOptional.get();
        }
        invoice.setClient(client);
        invoiceRepository.save(invoice);
        return InvoiceLinkResult.CLIENT_ATTACHED;
    }
}
