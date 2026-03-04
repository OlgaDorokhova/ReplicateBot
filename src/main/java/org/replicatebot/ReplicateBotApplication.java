package org.replicatebot;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@SpringBootApplication
public class ReplicateBotApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReplicateBotApplication.class, args);
        log.info("\n" +
                        "╔══════════════════════════════════════════════════════╗\n" +
                        "║          🤖 SPRING BOOT 4 BOT STARTED               ║\n" +
                        "╠══════════════════════════════════════════════════════╣\n" +
                        "║  Spring Boot: 4.0.0                                 ║\n" +
                        "║  Java Version: {}                        ║\n" +
                        "║  Port: 8080                                          ║\n" +
                        "║  Time: {}                       ║\n" +
                        "║                                                    ║\n" +
                        "║  ✅ .env file support: Built-in                    ║\n" +
                        "║  ✅ Jakarta EE 10: Active                         ║\n" +
                        "║  ✅ Telegram Bot: Ready                           ║\n" +
                        "║                                                    ║\n" +
                        "║  📋 Check: http://localhost:8080/actuator/health   ║\n" +
                        "╚══════════════════════════════════════════════════════╝\n",
                System.getProperty("java.version"),
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"))
        );
    }

}
