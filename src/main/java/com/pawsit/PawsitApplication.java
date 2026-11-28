package com.pawsit;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.pawsit.mapper")
@ConfigurationPropertiesScan
@EnableScheduling
public class PawsitApplication {

    public static void main(String[] args) {
        SpringApplication.run(PawsitApplication.class, args);
    }
}
