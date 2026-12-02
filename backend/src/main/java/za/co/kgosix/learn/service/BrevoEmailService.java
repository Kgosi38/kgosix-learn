package za.co.kgosix.learn.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;

@Service
public class BrevoEmailService {

    private static final Logger logger =
            LoggerFactory.getLogger(BrevoEmailService.class);

    private final RestClient restClient;
    private final String apiKey;
    private final String senderEmail;
    private final String senderName;

    @Autowired
    public BrevoEmailService(
            @Value("${worktrail.brevo.api-key:}")
            String apiKey,

            @Value("${worktrail.brevo.sender-email:}")
            String senderEmail,

            @Value("${worktrail.brevo.sender-name:WorkTrail}")
            String senderName
    ) {
        this(
                apiKey,
                senderEmail,
                senderName,
                createRestClient()
        );
    }

    // Constructor for automated testing.
    BrevoEmailService(
            String apiKey,
            String senderEmail,
            String senderName,
            RestClient restClient
    ) {
        this.apiKey = apiKey;
        this.senderEmail = senderEmail;
        this.senderName = senderName;
        this.restClient = restClient;
    }

    private static RestClient createRestClient() {

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(10000);
        requestFactory.setReadTimeout(15000);

        return RestClient.builder()
                .baseUrl("https://api.brevo.com/v3")
                .requestFactory(requestFactory)
                .build();
    }

    public boolean sendEmail(
            String recipient,
            String subject,
            String message
    ) {

        if (apiKey.isBlank() || senderEmail.isBlank()) {

            logger.error(
                    "Brevo email delivery unavailable: missing configuration"
            );

            return false;
        }

        if (recipient == null || recipient.isBlank()
                || subject == null || subject.isBlank()
                || message == null || message.isBlank()) {

            logger.warn(
                    "Brevo email skipped: missing required content"
            );

            return false;
        }

        Map<String, Object> requestBody = Map.of(
                "sender", Map.of(
                        "name", senderName,
                        "email", senderEmail
                ),
                "to", List.of(
                        Map.of("email", recipient)
                ),
                "subject", subject,
                "textContent", message
        );

        try {

            restClient.post()
                    .uri("/smtp/email")
                    .header("api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .toBodilessEntity();

            logger.info(
                    "WorkTrail email accepted by Brevo"
            );

            return true;

        } catch (RestClientResponseException exception) {

            logger.error(
                    "Brevo email request failed. HTTP status: {}",
                    exception.getStatusCode().value()
            );

            return false;

        } catch (Exception exception) {

            logger.error(
                    "Brevo email delivery failed. Type: {}",
                    exception.getClass().getSimpleName()
            );

            return false;
        }
    }
}