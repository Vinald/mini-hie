package ug.minihie;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// Entry point for the whole app. One Spring Boot application, split into
// clean packages (clinic, patient, encounter, fhir, config) rather than
// separate microservices - see docs/DESIGN.md for why.
//
// UserDetailsServiceAutoConfiguration is excluded because this app's auth
// never uses Spring Security's UserDetailsService/AuthenticationManager
// layer at all - AuthController checks credentials itself and issues a
// JWT directly, and JwtAuthenticationFilter decodes every later request
// straight from the token's claims (see SecurityConfig). Without this
// exclusion, Spring Boot still generates an unused in-memory default user
// and logs its password on every startup, which is just noise here.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class MiniHieApplication {

    public static void main(String[] args) {
        SpringApplication.run(MiniHieApplication.class, args);
    }
}
