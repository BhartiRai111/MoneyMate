package com.moneymate;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class MoneyMateApplication {

    public static void main(String[] args) {
        // Windows reports the old name "Asia/Calcutta", which newer PostgreSQL servers refuse. The app also runs its
        // due dates in IST, so the JVM uses the current name.
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
        SpringApplication.run(MoneyMateApplication.class, args);
    }
}
