package org.example;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Configuration
public class BotConfig {
    @Bean
    public  TelegramClient telegramClient (@Value("${telegram.bot.token}") String botToken){
       return new  OkHttpTelegramClient(botToken);
    }
    @Bean
    public Map<Long,UserStatus> chatState(){
        return new ConcurrentHashMap<>();
    }
}
