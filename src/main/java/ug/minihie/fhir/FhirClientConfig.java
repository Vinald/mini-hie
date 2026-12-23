package ug.minihie.fhir;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Wires up the HAPI FHIR client used to mirror our own Patient/Encounter
// records onto the HAPI FHIR server running in docker-compose.yml.
@Configuration
public class FhirClientConfig {

    // One FhirContext per JVM, reused everywhere - HAPI's own docs warn
    // that creating it repeatedly is expensive (it parses FHIR's model
    // definitions at construction time).
    @Bean
    public FhirContext fhirContext() {
        return FhirContext.forR4();
    }

    @Bean
    public IGenericClient fhirClient(FhirContext fhirContext, @Value("${hapi.fhir.base-url}") String baseUrl) {
        return fhirContext.newRestfulGenericClient(baseUrl);
    }
}
