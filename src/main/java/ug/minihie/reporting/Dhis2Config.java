package ug.minihie.reporting;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
@EnableConfigurationProperties(Dhis2Properties.class)
public class Dhis2Config {

    // Built even when dhis2.* is unconfigured (blank username/password) -
    // harmless, since Dhis2Client checks Dhis2Properties.isConfigured()
    // and refuses to call out before this bean would ever be used.
    @Bean
    public RestTemplate dhis2RestTemplate(RestTemplateBuilder builder, Dhis2Properties properties) {
        return builder.basicAuthentication(properties.username(), properties.password()).build();
    }
}
