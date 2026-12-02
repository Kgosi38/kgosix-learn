package za.co.kgosix.learn.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class BrevoEmailServiceTest {

    private static final String API_URL =
            "https://api.brevo.com/v3/smtp/email";

    private static final String API_KEY =
            "fake-test-api-key";

    private static final String SENDER_EMAIL =
            "support@example.test";

    private static final String SENDER_NAME =
            "WorkTrail";

    private static final String RECIPIENT =
            "intern@example.test";

    private static final String SUBJECT =
            "WorkTrail | Test email";

    private static final String MESSAGE =
            "This is an automated test email.";

    private MockRestServiceServer mockServer;

    private RestClient restClient;

    private BrevoEmailService emailService;

    @BeforeEach
    void setUp() {

        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://api.brevo.com/v3");

        mockServer = MockRestServiceServer
                .bindTo(builder)
                .build();

        restClient = builder.build();

        emailService = new BrevoEmailService(
                API_KEY,
                SENDER_EMAIL,
                SENDER_NAME,
                restClient
        );
    }

    // =========================================================
    // TEST 1: SUCCESSFUL EMAIL DELIVERY REQUEST
    // =========================================================

    @Test
    void sendsEmailSuccessfully() {

        mockServer.expect(requestTo(API_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", API_KEY))
                .andExpect(content().contentType(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.sender.name")
                        .value(SENDER_NAME))
                .andExpect(jsonPath("$.sender.email")
                        .value(SENDER_EMAIL))
                .andExpect(jsonPath("$.to[0].email")
                        .value(RECIPIENT))
                .andExpect(jsonPath("$.subject")
                        .value(SUBJECT))
                .andExpect(jsonPath("$.textContent")
                        .value(MESSAGE))
                .andRespond(
                        withStatus(HttpStatus.CREATED)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .body("""
                                        {
                                          "messageId": "test-message-id"
                                        }
                                        """)
                );

        assertTrue(
                emailService.sendEmail(
                        RECIPIENT,
                        SUBJECT,
                        MESSAGE
                )
        );

        mockServer.verify();
    }

    // =========================================================
    // TEST 2: MISSING API KEY
    // =========================================================

    @Test
    void rejectsMissingApiKey() {

        BrevoEmailService service = new BrevoEmailService(
                "",
                SENDER_EMAIL,
                SENDER_NAME,
                restClient
        );

        assertFalse(
                service.sendEmail(
                        RECIPIENT,
                        SUBJECT,
                        MESSAGE
                )
        );

        mockServer.verify();
    }

    // =========================================================
    // TEST 3: MISSING SENDER EMAIL
    // =========================================================

    @Test
    void rejectsMissingSenderEmail() {

        BrevoEmailService service = new BrevoEmailService(
                API_KEY,
                "",
                SENDER_NAME,
                restClient
        );

        assertFalse(
                service.sendEmail(
                        RECIPIENT,
                        SUBJECT,
                        MESSAGE
                )
        );

        mockServer.verify();
    }

    // =========================================================
    // TEST 4: NULL RECIPIENT
    // =========================================================

    @Test
    void rejectsNullRecipient() {

        assertFalse(
                emailService.sendEmail(
                        null,
                        SUBJECT,
                        MESSAGE
                )
        );

        mockServer.verify();
    }

    // =========================================================
    // TEST 5: BLANK RECIPIENT
    // =========================================================

    @Test
    void rejectsBlankRecipient() {

        assertFalse(
                emailService.sendEmail(
                        " ",
                        SUBJECT,
                        MESSAGE
                )
        );

        mockServer.verify();
    }

    // =========================================================
    // TEST 6: NULL SUBJECT
    // =========================================================

    @Test
    void rejectsNullSubject() {

        assertFalse(
                emailService.sendEmail(
                        RECIPIENT,
                        null,
                        MESSAGE
                )
        );

        mockServer.verify();
    }

    // =========================================================
    // TEST 7: BLANK SUBJECT
    // =========================================================

    @Test
    void rejectsBlankSubject() {

        assertFalse(
                emailService.sendEmail(
                        RECIPIENT,
                        "",
                        MESSAGE
                )
        );

        mockServer.verify();
    }

    // =========================================================
    // TEST 8: NULL MESSAGE
    // =========================================================

    @Test
    void rejectsNullMessage() {

        assertFalse(
                emailService.sendEmail(
                        RECIPIENT,
                        SUBJECT,
                        null
                )
        );

        mockServer.verify();
    }

    // =========================================================
    // TEST 9: BLANK MESSAGE
    // =========================================================

    @Test
    void rejectsBlankMessage() {

        assertFalse(
                emailService.sendEmail(
                        RECIPIENT,
                        SUBJECT,
                        " "
                )
        );

        mockServer.verify();
    }

    // =========================================================
    // TEST 10: INVALID API CREDENTIALS
    // =========================================================

    @Test
    void handlesUnauthorizedApiResponse() {

        mockServer.expect(requestTo(API_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(
                        withStatus(HttpStatus.UNAUTHORIZED)
                );

        assertFalse(
                emailService.sendEmail(
                        RECIPIENT,
                        SUBJECT,
                        MESSAGE
                )
        );

        mockServer.verify();
    }

    // =========================================================
    // TEST 11: INSUFFICIENT API PERMISSIONS
    // =========================================================

    @Test
    void handlesForbiddenApiResponse() {

        mockServer.expect(requestTo(API_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(
                        withStatus(HttpStatus.FORBIDDEN)
                );

        assertFalse(
                emailService.sendEmail(
                        RECIPIENT,
                        SUBJECT,
                        MESSAGE
                )
        );

        mockServer.verify();
    }

    // =========================================================
    // TEST 12: BREVO RATE LIMIT
    // =========================================================

    @Test
    void handlesRateLimitResponse() {

        mockServer.expect(requestTo(API_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(
                        withStatus(HttpStatus.TOO_MANY_REQUESTS)
                );

        assertFalse(
                emailService.sendEmail(
                        RECIPIENT,
                        SUBJECT,
                        MESSAGE
                )
        );

        mockServer.verify();
    }

    // =========================================================
    // TEST 13: BREVO SERVER ERROR
    // =========================================================

    @Test
    void handlesServerError() {

        mockServer.expect(requestTo(API_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(
                        withStatus(
                                HttpStatus.INTERNAL_SERVER_ERROR
                        )
                );

        assertFalse(
                emailService.sendEmail(
                        RECIPIENT,
                        SUBJECT,
                        MESSAGE
                )
        );

        mockServer.verify();
    }

    // =========================================================
    // TEST 14: NETWORK FAILURE
    // =========================================================

    @Test
    void handlesNetworkFailure() {

        mockServer.expect(requestTo(API_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(
                        withException(
                                new IOException(
                                        "Simulated network failure"
                                )
                        )
                );

        assertFalse(
                emailService.sendEmail(
                        RECIPIENT,
                        SUBJECT,
                        MESSAGE
                )
        );

        mockServer.verify();
    }
}