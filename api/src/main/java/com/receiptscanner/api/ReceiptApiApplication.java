package com.receiptscanner.api;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Receipt API: a Spring Boot server that stores the
 * scanned receipts and caches the exchange rates in MongoDB, and exposes
 * them through a RESTful API (/receipts and /rates) used by the console
 * application.
 */
@SpringBootApplication
public class ReceiptApiApplication {

    /**
     * Starts the server on http://localhost:8080.
     *
     * @param args command-line arguments, passed to Spring Boot
     */
    public static void main(String[] args) {
        // MongoDB stores dates in UTC. Running the server in UTC too means a
        // receipt of 8 November is stored as 2026-11-08T00:00Z, not as
        // 2026-11-07T22:00Z (midnight in Beirut, UTC+2).
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(ReceiptApiApplication.class, args);
    }
}
