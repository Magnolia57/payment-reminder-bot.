package org.example;

import org.example.entities.Invoice;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;

import java.util.ArrayList;
import java.util.List;

@Component
public class Keyboard {
    private final static String CREATE_BUTTON = "Создать счёт";
    private final static String MY_INVOICES_BUTTON = "Мои счета";
    public final static String VIEW_INVOICE_PREFIX = "view_invoice_";
    public final static String PAID_INVOICE_PREFIX = "paid_invoice_";
    public final static String PAYMENT_CONFIRMATION = "payment_confirmation_";
    public final static String PAYMENT_FAILED = "payment_failed_";

    public ReplyKeyboardMarkup createInvoiceKeyboard() {
        KeyboardRow row = new KeyboardRow();
        row.add(CREATE_BUTTON);
        row.add(MY_INVOICES_BUTTON);
        List<KeyboardRow> list = new ArrayList<>();
        list.add(row);
        return ReplyKeyboardMarkup.builder()
                .keyboard(list)
                .resizeKeyboard(true)
                .build();

    }

    public InlineKeyboardMarkup createInvoiceFieldsKeyboard() {
        List<InlineKeyboardRow> list = new ArrayList<>();
        InlineKeyboardRow row = new InlineKeyboardRow();
        InlineKeyboardRow row1 = new InlineKeyboardRow();
        InlineKeyboardRow row2 = new InlineKeyboardRow();
        InlineKeyboardRow row3 = new InlineKeyboardRow();
        InlineKeyboardRow row4 = new InlineKeyboardRow();
        InlineKeyboardButton addClientButton = InlineKeyboardButton.builder()
                .callbackData("invoice_client")
                .text("ФИО клиента")
                .build();

        InlineKeyboardButton addServiceButton = InlineKeyboardButton.builder()
                .callbackData("invoice_service")
                .text("Вид услуги")
                .build();

        InlineKeyboardButton addAmountButton = InlineKeyboardButton.builder()
                .callbackData("invoice_amount")
                .text("Сумма")
                .build();

        InlineKeyboardButton addDeadlineButton = InlineKeyboardButton.builder()
                .callbackData("invoice_deadline")
                .text("Срок оплаты")
                .build();

        InlineKeyboardButton invoiceIsReadyButton = InlineKeyboardButton.builder()
                .callbackData("invoice_ready")
                .text("Готово")
                .build();

        row.add(addClientButton);
        row1.add(addServiceButton);
        row2.add(addAmountButton);
        row3.add(addDeadlineButton);
        row4.add(invoiceIsReadyButton);
        list.add(row);
        list.add(row1);
        list.add(row2);
        list.add(row3);
        list.add(row4);

        return InlineKeyboardMarkup.builder()
                .keyboard(list)
                .build();
    }
    public InlineKeyboardMarkup  myInvoicesKeyboard(){
        List<InlineKeyboardRow> list = new ArrayList<>();
        InlineKeyboardRow row = new InlineKeyboardRow();

        InlineKeyboardButton issuedInvoicesButton = InlineKeyboardButton.builder()
                .callbackData("issued_invoices")
                .text("Выставленные")
                .build();
        InlineKeyboardButton invoicesToPayButton = InlineKeyboardButton.builder()
                .callbackData("invoice_to_pay")
                .text("К оплате")
                .build();
        row.add(issuedInvoicesButton);
        row.add(invoicesToPayButton);
        list.add(row);

        return InlineKeyboardMarkup.builder()
                .keyboard(list)
                .build();

    }
    public InlineKeyboardMarkup  invoicesToPayKeyboard(List<Invoice> invoices){
        List<InlineKeyboardRow> list = new ArrayList<>();
        for (Invoice invoice:invoices){
            InlineKeyboardRow row = new InlineKeyboardRow();
            InlineKeyboardButton button = InlineKeyboardButton.builder()
                    .callbackData(VIEW_INVOICE_PREFIX+invoice.getId())
                    .text(invoice.getService() + " - " + invoice.getTotalSum())
                    .build();
            row.add(button);
            list.add(row);
        }
        return InlineKeyboardMarkup.builder()
                .keyboard(list)
                .build();
    }
    public  InlineKeyboardMarkup paidInvoiceKeyboard (long invoiceId){
        List<InlineKeyboardRow> list = new ArrayList<>();
        InlineKeyboardRow row = new InlineKeyboardRow();
        InlineKeyboardButton paidButton = InlineKeyboardButton.builder()
                .callbackData(PAID_INVOICE_PREFIX + invoiceId)
                .text("Оплатил")
                .build();
        row.add(paidButton);
        list.add(row);
        return InlineKeyboardMarkup.builder()
                .keyboard(list)
                .build();
    }
    public InlineKeyboardMarkup paymentConfirmationRequestKeyboard (long invoiceId){
        List<InlineKeyboardRow> list = new ArrayList<>();
        InlineKeyboardRow row = new InlineKeyboardRow();
        InlineKeyboardButton confirmationButton = InlineKeyboardButton.builder()
                .callbackData(PAYMENT_CONFIRMATION+ invoiceId)
                .text("Подтвердить оплату")
                .build();
        InlineKeyboardButton paymentFailedButton = InlineKeyboardButton.builder()
                .callbackData(PAYMENT_FAILED + invoiceId)
                .text("Оплата не пришла")
                .build();
        row.add(confirmationButton);
        row.add(paymentFailedButton);
        list.add(row);
        return InlineKeyboardMarkup.builder()
                .keyboard(list)
                .build();
    }
}
