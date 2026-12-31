package ug.minihie.reporting;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Builds and sends a DHIS2 dataValueSet payload - see
// https://docs.dhis2.org for the shape this mirrors:
// {"dataValues": [{"dataElement": "...", "period": "...", "orgUnit": "...", "value": "..."}]}
@Component
public class Dhis2Client {

    private final RestTemplate restTemplate;
    private final Dhis2Properties properties;

    public Dhis2Client(RestTemplate dhis2RestTemplate, Dhis2Properties properties) {
        this.restTemplate = dhis2RestTemplate;
        this.properties = properties;
    }

    public void submitDataValueSet(String orgUnitId, String period, Map<ReportIndicator, Long> values) {
        if (!properties.isConfigured()) {
            throw new IllegalStateException(
                    "dhis2.base-url is not configured - see docs/DESIGN.md Stage 5's \"bring your own DHIS2 instance\" decision");
        }

        // DHIS2 monthly periods are "yyyyMM", not "yyyy-MM" - the only
        // place that distinction matters, since everywhere else in this
        // project uses the hyphenated form.
        String dhis2Period = period.replace("-", "");

        List<Map<String, String>> dataValues = new ArrayList<>();
        for (Map.Entry<ReportIndicator, Long> entry : values.entrySet()) {
            String dataElementId = properties.dataElementIdFor(entry.getKey());
            if (dataElementId == null || dataElementId.isBlank()) {
                throw new IllegalStateException("no dhis2 data element id configured for indicator " + entry.getKey());
            }
            dataValues.add(Map.of(
                    "dataElement", dataElementId,
                    "period", dhis2Period,
                    "orgUnit", orgUnitId,
                    "value", String.valueOf(entry.getValue())));
        }

        restTemplate.postForEntity(properties.baseUrl() + "/api/dataValueSets", Map.of("dataValues", dataValues), String.class);
    }
}
