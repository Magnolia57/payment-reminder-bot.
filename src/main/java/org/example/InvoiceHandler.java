package org.example;

import org.example.entities.Invoice;
import org.example.entities.InvoiceStatus;
import org.example.entities.User;
import org.example.repositories.InvoiceRepository;
import org.example.repositories.UserRepository;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;


@Component
public class InvoiceHandler {
    private final Keyboard keyboard;
    private final Map<Long, UserStatus> chatState;
    private final Map<Long, Invoice> dataMemory;
    private final UserRepository userRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceService invoiceService;
    private NoticeService noticeService;

    private final static String START_TEXT = "Привет! нажмите на кнопку, что бы создать новый счет";
    private final static String ADD_CLIENT_NAME = "Введите ФИО клиента";
    private final static String ADD_SERVICE = "Введите услугу";
    private final static String ADD_AMOUNT = "Введите сумму в рублях, например: 1500.50";
    private final static String ADD_DEADLINE = "Введите срок оплаты в формате ДД.ММ.ГГГГ, например: 30.12.2026";
    private final static String NO_START = "Для того чтобы продолжить работу в боте, вызовите команду /start";
    private final static String NO_CLICK = "Для того чтобы продолжить работу в боте, нажмите на кнопку Создать счёт";
    private final static String BOT_LINK_PREFIX = "https://t.me/";
    private final static String BOT_NAME = "paymentReminder1_bot";
    private final static String INVOICE_START_PREFIX = "?start=invoice_";
    private final static String INVITE_CODE_PREFIX = "/start invoice_";


    public InvoiceHandler(Keyboard keyboard, Map<Long, UserStatus> chatState, Map<Long, Invoice> dataMemory, UserRepository userRepository, InvoiceRepository invoiceRepository, InvoiceService invoiceService, NoticeService noticeService) {
        this.keyboard = keyboard;
        this.chatState = chatState;
        this.dataMemory = dataMemory;
        this.userRepository = userRepository;
        this.invoiceRepository = invoiceRepository;
        this.invoiceService = invoiceService;
        this.noticeService = noticeService;
    }

    public SendMessage replyToStart(long chatId, long telegramUserId, String userName) {
        Optional<User> userOptional = userRepository.findByTelegramId(telegramUserId);
        if (userOptional.isEmpty()) {
            User user = new User();
            user.setTelegramId(telegramUserId);
            user.setUserName(userName);
            userRepository.save(user);
        }
        return SendMessage.builder()
                .chatId(chatId)
                .text(START_TEXT)
                .replyMarkup(keyboard.createInvoiceKeyboard())
                .build();
    }

    public SendMessage replyToInvoiceLink(long chatId, String userText, long telegramUserId, String userName) {
        String inviteCode = userText.substring(INVITE_CODE_PREFIX.length());
        switch (invoiceService.invoiceLink(inviteCode, telegramUserId, userName)) {
            case INVOICE_NOT_FOUND -> {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Счёт не найден")
                        .build();
            }
            case SELF_LINK -> {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Перешлите ссылку клиенту!")
                        .build();
            }
            case CLIENT_ATTACHED -> {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Ссылка на счёт распознана")
                        .build();
            }
        }
        return SendMessage.builder()
                .chatId(chatId)
                .text("Ссылка на счёт не распознана")
                .build();
    }

    public SendMessage replyToCreateInvoice(long chatId, long telegramUserId) {
        Optional<Invoice> invoice = invoiceService.createInvoice(telegramUserId);
        if (invoice.isEmpty()) {
            return SendMessage.builder()
                    .chatId(chatId)
                    .text(" Не удалось определить ваш профиль. Создание счёта сейчас недоступно")
                    .build();
        } else {
            dataMemory.put(chatId, invoice.get());
        }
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
        } else if (invoice == null) {
            text = NO_CLICK;
        } else {
            switch (currentStatus) {
                case WAITING_FOR_CLIENT -> {
                    invoice.setClientName(userText);
                    chatState.put(chatId, UserStatus.CREATE_INVOICE);
                    text = "ФИО клиента добавлено!";
                }
                case WAITING_FOR_SERVICE -> {
                    invoice.setService(userText);
                    chatState.put(chatId, UserStatus.CREATE_INVOICE);
                    text = "Услуга добавлена!";
                }
                case WAITING_FOR_AMOUNT -> {
                    switch (invoiceService.setAmount(invoice, userText)) {
                        case INVALID_AMOUNT -> {
                            return SendMessage.builder()
                                    .chatId(chatId)
                                    .text("Введите положительную сумму")
                                    .build();
                        }
                        case AMOUNT_SAVED -> {
                            chatState.put(chatId, UserStatus.CREATE_INVOICE);
                            text = " Сумма сохранена";
                        }
                        case INVALID_FORMAT -> {
                            return SendMessage.builder()
                                    .chatId(chatId)
                                    .text("Не удалось распознать сумму. Введите положительное число, например: 1500.50")
                                    .build();
                        }
                    }
                }
                case WAITING_FOR_DEADLINE -> {
                    switch (invoiceService.setDate(invoice, userText)) {
                        case PAST_DATE -> {
                            return SendMessage.builder()
                                    .chatId(chatId)
                                    .text("Эта дата уже прошла. Укажите сегодняшний или будущий срок оплаты")
                                    .build();
                        }
                        case SAVED_DATE -> {
                            chatState.put(chatId, UserStatus.CREATE_INVOICE);
                            text = "Срок оплаты сохранён";
                        }
                        case INVALID_FORMAT -> {
                            return SendMessage.builder()
                                    .chatId(chatId)
                                    .text("Неверный формат даты. Используйте ДД.ММ.ГГГГ, например: 30.12.2026")
                                    .build();
                        }
                    }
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

    public SendMessage replyToMyInvoices(long chatId) {
        return SendMessage.builder()
                .chatId(chatId)
                .text("Какие счета вы хотите посмотреть? \n" +
                        " \n" +
                        "  Выставленные — счета, которые вы создали для клиентов. \n" +
                        "  К оплате — счета, которые прислали вам.\n")
                .replyMarkup(keyboard.myInvoicesKeyboard())
                .build();
    }

    public SendMessage replyToIssuedInvoices(long chatId, long telegramUserId) {
        List<Invoice> invoices = invoiceService.getInvoicesByFreelancer(telegramUserId);
        if (invoices.isEmpty()) {
            return SendMessage.builder()
                    .chatId(chatId)
                    .text("У вас пока нет счетов")
                    .build();
        }
        StringBuilder text = new StringBuilder("Ваши счета:\n");
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        for (Invoice invoice : invoices) {
            text.append("👤 Клиент: ").append(invoice.getClientName()).append("\n");
            text.append("🛠️Услуга: ").append(invoice.getService()).append("\n");
            text.append("📅 Создан - Дедлайн: ").append(invoice.getDateOfCreation().format(formatter) + " - " + invoice.getDateExpiration().format(formatter)).append("\n");
            text.append("💰 Внесено: ").append(invoice.getPaidSum()).append("\n");
            text.append("💵 Итого: ").append(invoice.getTotalSum()).append("\n" + "\n");
        }
        return SendMessage.builder()
                .chatId(chatId)
                .text(text.toString())
                .build();
    }

    public SendMessage replyToInvoicesToPay(long chatId, long telegramUserId) {
        List<Invoice> invoices = invoiceService.getInvoicesByClient(telegramUserId);
        if (invoices.isEmpty()) {
            return SendMessage.builder()
                    .chatId(chatId)
                    .text("К вам пока не привязаны счета")
                    .build();
        }
        return SendMessage.builder()
                .chatId(chatId)
                .text("Выберите счет")
                .replyMarkup(keyboard.invoicesToPayKeyboard(invoices))
                .build();
    }

    public SendMessage replyToInvoiceDetails(long chatId, Invoice invoice) {
        StringBuilder text = new StringBuilder("Ваши счета:\n");
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        text.append("👤 Исполнитель: ").append(invoice.getFreelancer().getUserName()).append("\n");
        text.append("🛠️Услуга: ").append(invoice.getService()).append("\n");
        text.append("📅 Создан - Дедлайн: ").append(invoice.getDateOfCreation().format(formatter) + " - " + invoice.getDateExpiration().format(formatter)).append("\n");
        text.append("💰 Внесено: ").append(invoice.getPaidSum()).append("\n");
        text.append("💵 Итого: ").append(invoice.getTotalSum()).append("\n" + "\n");
        return SendMessage.builder()
                .chatId(chatId)
                .text(text.toString())
                .replyMarkup(keyboard.paidInvoiceKeyboard(invoice.getId()))
                .build();
    }


    public SendMessage replyToCallback(CallbackQuery callbackQuery) {
        String callBackData = callbackQuery.getData();
        long chatId = callbackQuery.getMessage().getChatId();
        long telegramUserId = callbackQuery.getFrom().getId();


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
        if (callBackData.equals("invoice_amount")) {
            chatState.put(chatId, UserStatus.WAITING_FOR_AMOUNT);
            return SendMessage.builder()
                    .chatId(chatId)
                    .text(ADD_AMOUNT)
                    .build();
        }
        if (callBackData.equals("invoice_deadline")) {
            chatState.put(chatId, UserStatus.WAITING_FOR_DEADLINE);
            return SendMessage.builder()
                    .chatId(chatId)
                    .text(ADD_DEADLINE)
                    .build();
        }
        if (callBackData.equals("invoice_ready")) {
            Invoice invoice = dataMemory.get(chatId);
            if (invoice == null) {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Счет не найден")
                        .build();
            }
            if (invoiceService.trySaveInvoice(invoice)) {
                chatState.put(chatId, UserStatus.MAIN_MENU);
                dataMemory.remove(chatId);
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Счёт успешно добавлен! Отправьте эту ссылку заказчику, что бы прекрепить счёт: " + BOT_LINK_PREFIX + BOT_NAME + INVOICE_START_PREFIX + invoice.getInviteCode())
                        .build();
            } else {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Не удалось создать счёт! Данные незаполнены!")
                        .build();
            }

        }
        if (callBackData.equals("issued_invoices")) {
            return replyToIssuedInvoices(chatId, telegramUserId);
        }
        if (callBackData.equals("invoice_to_pay")) {
            return replyToInvoicesToPay(chatId, telegramUserId);
        }
        if (callBackData.startsWith(Keyboard.VIEW_INVOICE_PREFIX)) {
            String invoiceIdStr = callBackData.substring(Keyboard.VIEW_INVOICE_PREFIX.length());
            Long invoiceId = Long.valueOf(invoiceIdStr);
            Optional<Invoice> invoiceOptional = invoiceRepository.findById(invoiceId);
            if (invoiceOptional.isEmpty()) {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Не удалось найти данный счёт")
                        .build();
            }
            Invoice invoice = invoiceOptional.get();
            User client = invoice.getClient();
            if (client == null) {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Пользователь не найден")
                        .build();
            }
            Long userTelegramId = client.getTelegramId();
            if (userTelegramId.equals(telegramUserId)) {
                return replyToInvoiceDetails(chatId, invoice);
            } else {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Счёт недоступен")
                        .build();
            }

        }
        if (callBackData.startsWith(Keyboard.PAID_INVOICE_PREFIX)) {
            String invoiceIdStr = callBackData.substring(Keyboard.PAID_INVOICE_PREFIX.length());
            long invoiceId = Long.valueOf(invoiceIdStr);
            Optional<Invoice> invoiceOptional = invoiceRepository.findById(invoiceId);
            if (invoiceOptional.isEmpty()) {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Счёт не найден")
                        .build();
            }
            Invoice invoice = invoiceOptional.get();
            User client = invoice.getClient();
            if (client == null) {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Пользователь не найден")
                        .build();
            }
            Long clientTelegramId = client.getTelegramId();
            if (clientTelegramId.equals(telegramUserId)) {
                if (!invoice.getStatus().equals(InvoiceStatus.CREATED)){
                    return  SendMessage.builder()
                            .chatId(chatId)
                            .text("Оплата уже отмечена")
                            .build();
                }
                invoiceService.markPaymentSent(invoice);
                noticeService.sendPaymentConfirmationRequest(invoice);
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Вы сообщили об оплате")
                        .build();
            } else {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Счёт недоступен")
                        .build();
            }
        }
        if (callBackData.startsWith(Keyboard.PAYMENT_CONFIRMATION)) {
            String invoiceIdStr = callBackData.substring(Keyboard.PAYMENT_CONFIRMATION.length());
            Long invoiceId = Long.valueOf(invoiceIdStr);
            Optional<Invoice> invoiceOptional = invoiceRepository.findById(invoiceId);
            if (invoiceOptional.isEmpty()) {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Невозможно подтвердить платёж, счёт не найден")
                        .build();
            }
            Invoice invoice = invoiceOptional.get();
            Long freelancerTelegramId = invoice.getFreelancer().getTelegramId();
            if (freelancerTelegramId.equals(telegramUserId)) {
                if (!invoice.getStatus().equals(InvoiceStatus.PAYMENT_SENT)) {
                    return SendMessage.builder()
                            .chatId(chatId)
                            .text("Счёт не ожидает подтверждение оплаты")
                            .build();
                }
                invoiceService.confirmPayment(invoice);
                noticeService.sendPaymentConfirmationNotice(invoice);
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Платёж подтвержден")
                        .build();
            } else {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Счёт недоступен")
                        .build();
            }
        }
        if (callBackData.startsWith(Keyboard.PAYMENT_FAILED)) {
            String invoiceIdStr = callBackData.substring(Keyboard.PAYMENT_FAILED.length());
            Long invoiceId = Long.valueOf(invoiceIdStr);
            Optional<Invoice> invoiceOptional = invoiceRepository.findById(invoiceId);
            if (invoiceOptional.isEmpty()) {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Невозможно отклонить платёж, счёт не найден")
                        .build();
            }
            Invoice invoice = invoiceOptional.get();
            Long freelancerTelegramId = invoice.getFreelancer().getTelegramId();
            if (freelancerTelegramId.equals(telegramUserId)) {
                if (!invoice.getStatus().equals(InvoiceStatus.PAYMENT_SENT)) {
                    return SendMessage.builder()
                        .chatId(chatId)
                            .text("Счёт не ожидает подтверждение оплаты")
                            .build();
                }
                invoiceService.rejectPayment(invoice);
                noticeService.sendPaymentRejectionNotice(invoice);
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Вы отклонили платёж")
                        .build();
            } else {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Счёт недоступен")
                        .build();
            }
        }
        return SendMessage.builder()
                .chatId(chatId)
                .text("Неизвестная кнопка")
                .build();


    }
}

