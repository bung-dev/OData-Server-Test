package com.example.odata;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class ODataApplication {

    public static void main(String[] args) {
        SpringApplication.run(ODataApplication.class, args);
    }
}
