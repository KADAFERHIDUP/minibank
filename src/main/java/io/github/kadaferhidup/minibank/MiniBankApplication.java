package io.github.kadaferhidup.minibank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class MiniBankApplication {
    public static void main(String[] args) {
        SpringApplication.run(MiniBankApplication.class, args);
    }
}
