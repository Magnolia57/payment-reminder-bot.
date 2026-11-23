package org.example;

import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;


@Component
public class InvoiceHandler {
    private final Keyboard keyboard;

    private final static String START_TEXT = "Привет! нажми на кнопку, что бы создать новый счет";

    public InvoiceHandler(Keyboard keyboard) {
        this.keyboard = keyboard;
    }

    public SendMessage replyToStart(long chatId) {
        return SendMessage.builder()
                .chatId(chatId)
                .text(START_TEXT)
                .replyMarkup(keyboard.createInvoiceKeyboard())
                .build();
    }

}

