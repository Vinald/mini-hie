package ug.minihie;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Entry point for the whole app. One Spring Boot application, split into
// clean packages (clinic, patient, encounter, fhir, config) rather than
// separate microservices - see docs/PLAN.md for why.
@SpringBootApplication
public class MiniHieApplication {

    public static void main(String[] args) {
        SpringApplication.run(MiniHieApplication.class, args);
    }
}
