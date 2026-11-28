package org.example;

import org.example.entities.Invoice;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


@Component
public class InvoiceHandler {
    private final Keyboard keyboard;
    private final Map<Long, UserStatus> chatState;
    private final Map<Long, Invoice> dataMemory;

    private final static String START_TEXT = "Привет! нажмите на кнопку, что бы создать новый счет";
    private final static String ADD_CLIENT_NAME = "Добавьте ФИО клиента";
    private final static String ADD_SERVICE = "Введите услугу";
    private final static String NO_START = "Для того чтобы продолжить работу в боте, вызовите команду /start";
    private final static String NO_CLICK ="Для того чтобы продолжить работу в боте, нажмите на кнопку Создать счйт";

    public InvoiceHandler(Keyboard keyboard, Map<Long, UserStatus> chatState, Map<Long, Invoice> dataMemory) {
        this.keyboard = keyboard;
        this.chatState = chatState;
        this.dataMemory = dataMemory;
    }

    public SendMessage replyToStart(long chatId) {
        return SendMessage.builder()
                .chatId(chatId)
                .text(START_TEXT)
                .replyMarkup(keyboard.createInvoiceKeyboard())
                .build();
    }

    public SendMessage replyToCreateInvoice(long chatId) {
        Invoice invoice = new Invoice();
        dataMemory.put(chatId, invoice);
        return SendMessage.builder()
                .chatId(chatId)
                .text("Для того, чтобы создать счёт заполните следующие данные")
                .replyMarkup(keyboard.createInvoiceFieldsKeyboard())
                .build();
    }

    public SendMessage handleText(long chatId, String userText) {
        String text = "";
        UserStatus currentStatus = chatState.get(chatId);
        Invoice invoice = dataMemory.get(chatId);
        if (currentStatus == null) {
            text = NO_START;
        }else if(invoice == null){
            text = NO_CLICK;
        }else {
        switch (currentStatus) {
            case WAITING_FOR_CLIENT -> {
                invoice.setClientName(userText);
                text = "ФИО клиента добавлено!";
            }
            case WAITING_FOR_SERVICE -> {
                invoice.setService(userText);
                chatState.put(chatId, UserStatus.CREATE_INVOICE);
                text = "Услуга добавлена!";
            }
            case CREATE_INVOICE -> {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Чтобы заполнить данные, воспользуйтесь кнопками.")
                        .build();
            }
        }
}
        return SendMessage.builder()
                .chatId(chatId)
                .text(text)
                .build();
    }


    public SendMessage replyToCallback(CallbackQuery callbackQuery) {
        String callBackData = callbackQuery.getData();
        long chatId = callbackQuery.getMessage().getChatId();


        if (callBackData.equals("invoice_client")) {
            chatState.put(chatId, UserStatus.WAITING_FOR_CLIENT);
            return SendMessage.builder()
                    .chatId(chatId)
                    .text(ADD_CLIENT_NAME)
                    .build();
        }
        if (callBackData.equals("invoice_service")) {
            chatState.put(chatId, UserStatus.WAITING_FOR_SERVICE);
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

