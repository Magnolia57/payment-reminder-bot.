package org.example;

import org.example.entities.Invoice;
import org.example.entities.InvoiceStatus;
import org.example.entities.User;
import org.example.repositories.InvoiceRepository;
import org.example.repositories.UserRepository;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;


@Component
public class InvoiceHandler {
    private final Keyboard keyboard;
    private final Map<Long, UserStatus> chatState;
    private final Map<Long, Invoice> dataMemory;
    private final UserRepository userRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceService invoiceService;

    private final static String START_TEXT = "Привет! нажмите на кнопку, что бы создать новый счет";
    private final static String ADD_CLIENT_NAME = "Введите ФИО клиента";
    private final static String ADD_SERVICE = "Введите услугу";
    private final static String ADD_AMOUNT = "Введите сумму в рублях, например: 1500.50";
    private final static String ADD_DEADLINE = "nfВведите срок оплаты в формате ДД.ММ.ГГГГ, например: 30.12.2026";
    private final static String NO_START = "Для того чтобы продолжить работу в боте, вызовите команду /start";
    private final static String NO_CLICK = "Для того чтобы продолжить работу в боте, нажмите на кнопку Создать счёт";
    private final static String BOT_LINK_PREFIX = "https://t.me/";
    private final static String BOT_NAME = "paymentReminder1_bot";
    private final static String INVOICE_START_PREFIX = "?start=invoice_";
    private final static String INVITE_CODE_PREFIX = "/start invoice_";


    public InvoiceHandler(Keyboard keyboard, Map<Long, UserStatus> chatState, Map<Long, Invoice> dataMemory, UserRepository userRepository, InvoiceRepository invoiceRepository,InvoiceService invoiceService) {
        this.keyboard = keyboard;
        this.chatState = chatState;
        this.dataMemory = dataMemory;
        this.userRepository = userRepository;
        this.invoiceRepository = invoiceRepository;
        this.invoiceService = invoiceService;
    }

    public SendMessage replyToStart(long chatId, long telegramUserId) {
        Optional<User> userOptional = userRepository.findByTelegramId(telegramUserId);
        if (userOptional.isEmpty()) {
            User user = new User();
            user.setTelegramId(telegramUserId);
            userRepository.save(user);
        }
        return SendMessage.builder()
                .chatId(chatId)
                .text(START_TEXT)
                .replyMarkup(keyboard.createInvoiceKeyboard())
                .build();
    }

    public SendMessage replyToInvoiceLink(long chatId, String userText, long telegramUserId) {
        String inviteCode = userText.substring(INVITE_CODE_PREFIX.length());
        switch (invoiceService.invoiceLink(inviteCode,telegramUserId)){
            case INVOICE_NOT_FOUND -> {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Счёт не найден")
                        .build();
            }case SELF_LINK -> {
                return SendMessage.builder()
                        .chatId(chatId)
                        .text("Перешлите ссылку клиенту!")
                        .build();
            }case CLIENT_ATTACHED -> {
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
        Invoice invoice = new Invoice();
        UUID randomUUID = UUID.randomUUID();
        String inviteCode = randomUUID.toString();
        invoice.setInviteCode(inviteCode);
        Optional<User> userOptional = userRepository.findByTelegramId(telegramUserId);
        if (userOptional.isEmpty()) {
            return SendMessage.builder()
                    .chatId(chatId)
                    .text(" Не удалось определить ваш профиль. Создание счёта сейчас недоступно")
                    .build();
        } else {
            User user = userOptional.get();
            invoice.setFreelancer(user);
            invoice.setPaidSum(BigDecimal.ZERO);
            invoice.setDateOfCreation(LocalDate.now());
            invoice.setStatus(InvoiceStatus.CREATED);
            dataMemory.put(chatId, invoice);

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
                    String normalizedText = userText.replace(',', '.');
                    try {
                        BigDecimal amount = new BigDecimal(normalizedText.trim());
                        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                            return SendMessage.builder()
                                    .chatId(chatId)
                                    .text("Введите положительную сумму")
                                    .build();
                        }
                        invoice.setTotalSum(amount);
                        chatState.put(chatId, UserStatus.CREATE_INVOICE);
                        text = " Сумма сохранена";
                    } catch (NumberFormatException e) {
                        return SendMessage.builder()
                                .chatId(chatId)
                                .text("Не удалось распознать сумму. Введите положительное число, например: 1500.50")
                                .build();
                    }
                }
                case WAITING_FOR_DEADLINE -> {
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");

                    try {
                        LocalDate deadline = LocalDate.parse(userText.trim(), formatter);
                        if (deadline.isBefore(LocalDate.now())) {
                            return SendMessage.builder()
                                    .chatId(chatId)
                                    .text("Эта дата уже прошла. Укажите сегодняшний или будущий срок оплаты")
                                    .build();
                        }
                        invoice.setDateExpiration(deadline);
                        chatState.put(chatId, UserStatus.CREATE_INVOICE);
                        text = "Срок оплаты сохранён";

                    } catch (DateTimeParseException e) {
                        return SendMessage.builder()
                                .chatId(chatId)
                                .text("Неверный формат даты. Используйте ДД.ММ.ГГГГ, например: 30.12.2026")
                                .build();
                    }
                    if (invoice.getClientName() != null && !invoice.getClientName().isBlank() && invoice.getFreelancer() != null
                            && invoice.getService() != null && !invoice.getService().isBlank()
                            && invoice.getDateOfCreation() != null && invoice.getDateExpiration() != null
                            && invoice.getPaidSum() != null && invoice.getTotalSum() != null) {
                        invoiceRepository.save(invoice);
                        chatState.put(chatId, UserStatus.MAIN_MENU);
                        dataMemory.remove(chatId);
                        return SendMessage.builder()
                                .chatId(chatId)
                                .text("Счёт успешно добавлен! Отправьте эту ссылку заказчику, что бы прекрепить счёт: " + BOT_LINK_PREFIX + BOT_NAME + INVOICE_START_PREFIX + invoice.getInviteCode())
                                .build();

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
    public SendMessage replyToMyInvoices(long chatId){
        return SendMessage.builder()
                .chatId(chatId)
                .text("Пока недоступно ")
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
        return SendMessage.builder()
                .chatId(chatId)
                .text("Неизвестная кнопка")
                .build();


    }

}

