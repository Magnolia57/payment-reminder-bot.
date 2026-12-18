package org.example;

import org.example.entities.Invoice;
import org.example.entities.User;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.math.BigDecimal;

@Component
public class NoticeHandler {
    private final Keyboard keyboard;

    public NoticeHandler(Keyboard keyboard) {
        this.keyboard = keyboard;
    }

    public SendMessage assembleNotice(Invoice invoice) {
        User client = invoice.getClient();
        Long clientTelegramId = client.getTelegramId();
        return SendMessage.builder()
                .chatId(clientTelegramId)
                .text("Скоро закончится срок оплаты!")
                .build();
    }

    public SendMessage assemblePaymentConfirmationRequest(Invoice invoice) {
        User freelancer = invoice.getFreelancer();
        Long freelancerTelegramId = freelancer.getTelegramId();
        String service = invoice.getService();
        String clientName = invoice.getClientName();
        BigDecimal sum = invoice.getTotalSum();
        String sumStr = String.valueOf(sum);
        long invoiceId = invoice.getId();
        return SendMessage.builder()
                .chatId(freelancerTelegramId)
                .text("Клиент " + clientName + " запросил подтверждение на оплату услуги " + service +
                        "\nНа сумму: " + sumStr)
                .replyMarkup(keyboard.paymentConfirmationRequestKeyboard(invoiceId))
                .build();
    }
}
