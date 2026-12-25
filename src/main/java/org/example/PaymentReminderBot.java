package org.example;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;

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
            String callBackData = update.getCallbackQuery().getData();
            if (callBackData.equals("invoice_client") || callBackData.equals("invoice_service")
                    || callBackData.equals("invoice_amount") || callBackData.equals("invoice_deadline")) {
                SendMessage message = invoiceHandler.replyToInvoiceFieldCallback(update.getCallbackQuery());
                Message sentMessage = messageSender.executeMessage(message);
                if (sentMessage != null) {
                    Integer messageId = sentMessage.getMessageId();
                    long chatId = sentMessage.getChatId();
                    invoiceHandler.rememberInvoiceMessageId(chatId, messageId);
                }
            } else {
                EditMessageText editMessage = invoiceHandler.replyToCallback(update.getCallbackQuery());
                messageSender.executeEditMessage(editMessage);
            }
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
                EditMessageText editMessageText = invoiceHandler.handleText(chatId, userText);
                messageSender.executeEditMessage(editMessageText);
                return;
            }
            messageSender.executeMessage(message);
        }

    }
}