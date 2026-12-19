package com.travel.invoicing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TravelInvoicingApplication {

    public static void main(String[] args) {
        SpringApplication.run(TravelInvoicingApplication.class, args);
    }
}
