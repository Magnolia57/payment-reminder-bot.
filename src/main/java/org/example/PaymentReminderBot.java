package org.example;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.generics.TelegramClient;

@Component
public class PaymentReminderBot implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {
    private final TelegramClient telegramClient;
    private final String botToken;
    private final InvoiceHandler invoiceHandler;


    public PaymentReminderBot(TelegramClient telegramClient, @Value("${telegram.bot.token}") String botToken, InvoiceHandler invoiceHandler) {
        this.telegramClient = telegramClient;
        this.botToken = botToken;
        this.invoiceHandler = invoiceHandler;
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
            executeMessage(message);
            answerCallbackQuery(update.getCallbackQuery().getId());
            return;
        }

        if (update.hasMessage() && update.getMessage().hasText()) {
            long chatId = update.getMessage().getChatId();
            String userText = update.getMessage().getText();
            long telegramUserId = update.getMessage().getFrom().getId();
            String userName = update.getMessage().getFrom().getUserName();
            SendMessage message;
            if (userText.equals("/start")) {
                message = invoiceHandler.replyToStart(chatId, telegramUserId,userName);
            } else if (userText.startsWith("/start invoice_")) {
                message = invoiceHandler.replyToInvoiceLink(chatId, userText, telegramUserId,userName);

            } else if (userText.equals("Создать счёт")) {
                message = invoiceHandler.replyToCreateInvoice(chatId, telegramUserId);
            } else if (userText.equals("Мои счета")) {
                message = invoiceHandler.replyToMyInvoices(chatId);
            } else {
                message = invoiceHandler.handleText(chatId, userText);
            }
            executeMessage(message);
        }

    }

    public void executeMessage(SendMessage message) {
        try {
            telegramClient.execute(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void answerCallbackQuery(String callbackQueryId) {
        AnswerCallbackQuery answer = AnswerCallbackQuery.builder()
                .callbackQueryId(callbackQueryId)
                .build();
        try {
            telegramClient.execute(answer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}