package org.example;

import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;

import java.util.ArrayList;
import java.util.List;

@Component
public class Keyboard {
private final static String CREATE_BUTTON = "Создать счет";

    public ReplyKeyboardMarkup createInvoiceKeyboard(){
        KeyboardRow row = new KeyboardRow();
        row.add(CREATE_BUTTON);
        List <KeyboardRow> list = new ArrayList<>();
        list.add(row);
        return ReplyKeyboardMarkup.builder()
                .keyboard(list)
                .resizeKeyboard(true)
                .build();

    }
}
