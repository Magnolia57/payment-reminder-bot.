package org.example;

import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;

import java.util.Map;


@Component
public class InvoiceHandler {
    private final Keyboard keyboard;
    private final Map<Long,UserStatus> chatState;

    private final static String START_TEXT = "Привет! нажмите на кнопку, что бы создать новый счет";
    private final static String ADD_CLIENT_NAME = "Добавьте ФИО клиента";
    private final static String ADD_SERVICE = "Введите услугу";

    public InvoiceHandler(Keyboard keyboard, Map<Long,UserStatus> chatState) {
        this.keyboard = keyboard;
        this.chatState = chatState;
    }

    public SendMessage replyToStart(long chatId) {
        return SendMessage.builder()
                .chatId(chatId)
                .text(START_TEXT)
                .replyMarkup(keyboard.createInvoiceKeyboard())
                .build();
    }

    public SendMessage replyToCreateInvoice(long chatId) {
        return SendMessage.builder()
                .chatId(chatId)
                .text("Для того, чтобы создать счёт заполните следующие данные")
                .replyMarkup(keyboard.createInvoiceFieldsKeyboard())
                .build();
    }

    public SendMessage replyToCallback(CallbackQuery callbackQuery) {
        String callBackData = callbackQuery.getData();
        long chatId = callbackQuery.getMessage().getChatId();


        if (callBackData.equals("invoice_client")) {
            return SendMessage.builder()
                    .chatId(chatId)
                    .text(ADD_CLIENT_NAME)
                    .build();
        }
        if (callBackData.equals("invoice_service")) {
            return SendMessage.builder()
                    .chatId(chatId)
                    .text(ADD_SERVICE)
                    .build();
        }
        return SendMessage.builder()
                .chatId(chatId)
                .text("Неизвестная кнопка")
                .build();


    }

}

