package com.fashionshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.modulith.Modulithic;

@Modulithic(systemName = "Fashion-shop", sharedModules = "shared")
@SpringBootApplication
@ConfigurationPropertiesScan
public class FashionShopApplication {

    public static void main(String[] args) {
        SpringApplication.run(FashionShopApplication.class, args);
    }
}
