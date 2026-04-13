package com.escheatment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EscheatmentApplication {

    public static void main(String[] args) {
        SpringApplication.run(EscheatmentApplication.class, args);
    }
}
