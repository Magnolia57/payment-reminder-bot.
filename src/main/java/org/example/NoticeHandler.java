package org.example;

import org.example.entities.Invoice;
import org.example.entities.User;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

@Component
public class NoticeHandler {
    public NoticeHandler(){

    }
    public SendMessage assembleNotice(Invoice invoice){
        User client = invoice.getClient();
        Long clientTelegramId = client.getTelegramId();
        return SendMessage.builder()
                .chatId(clientTelegramId)
                .text("Скоро закончится срок оплаты!")
                .build();
    }
}
