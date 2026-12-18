package org.example;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;

@Component
public class PaymentReminderBot implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {
    private final String botToken;
    private final InvoiceHandler invoiceHandler;
    private final MessageSender messageSender;

    public PaymentReminderBot(@Value("${telegram.bot.token}") String botToken, InvoiceHandler invoiceHandler, MessageSender messageSender) {
        this.botToken = botToken;
        this.invoiceHandler = invoiceHandler;
        this.messageSender = messageSender;
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    @Override
    public LongPollingSingleThreadUpdateConsumer getUpdatesConsumer() {
        return this;
    }

    @Override
    public void consume(Update update) {
        if (update.hasCallbackQuery()) {
            SendMessage message = invoiceHandler.replyToCallback(update.getCallbackQuery());
            messageSender.executeMessage(message);
            messageSender.answerCallbackQuery(update.getCallbackQuery().getId());
            return;
        }

        if (update.hasMessage() && update.getMessage().hasText()) {
            long chatId = update.getMessage().getChatId();
            String userText = update.getMessage().getText();
            long telegramUserId = update.getMessage().getFrom().getId();
            String userName = update.getMessage().getFrom().getUserName();
            SendMessage message;
            if (userText.equals("/start")) {
                message = invoiceHandler.replyToStart(chatId, telegramUserId, userName);
            } else if (userText.startsWith("/start invoice_")) {
                message = invoiceHandler.replyToInvoiceLink(chatId, userText, telegramUserId, userName);

            } else if (userText.equals("Создать счёт")) {
                message = invoiceHandler.replyToCreateInvoice(chatId, telegramUserId);
            } else if (userText.equals("Мои счета")) {
                message = invoiceHandler.replyToMyInvoices(chatId);
            } else {
                message = invoiceHandler.handleText(chatId, userText);
            }
            messageSender.executeMessage(message);
        }

    }
}