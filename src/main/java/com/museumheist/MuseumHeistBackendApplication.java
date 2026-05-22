package com.museumheist;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class MuseumHeistBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(MuseumHeistBackendApplication.class, args);
    }

}
