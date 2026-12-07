package ma.enset.banking.transfer;

import ma.enset.banking.common.dto.CommandResult;
import ma.enset.banking.common.dto.CreateTransferRequest;
import ma.enset.banking.common.dto.TransferDto;
import ma.enset.banking.common.enums.TransferStatus;
import ma.enset.banking.common.enums.TransferType;
import ma.enset.banking.common.rib.MoroccanRibValidator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test d'integration du service virements : creation, verification du solde simule,
 * transitions d'etat et projection CQRS.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class TransferIntegrationTest {

    private static final String RIB = MoroccanRibValidator.withKey("0117800000123456789012");
    private static final String LOW_BALANCE_RIB = MoroccanRibValidator.withKey("7777800000123456789012");
    private static final String UNKNOWN_ACCOUNT_RIB = MoroccanRibValidator.withKey("9997800000123456789012");

    @Autowired
    private TestRestTemplate rest;

    private CreateTransferRequest request(String rib, String amount) {
        return new CreateTransferRequest("beneficiary-1", rib, new BigDecimal(amount),
                "Test virement", LocalDate.of(2026, 12, 7), TransferType.NORMAL);
    }

    @Test
    void should_create_execute_and_reject_invalid_transitions() {
        ResponseEntity<CommandResult> created = rest.postForEntity(
                "/api/transfers", request(RIB, "250.00"), CommandResult.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String id = created.getBody().id();

        TransferDto pending = rest.getForObject("/api/transfers/" + id, TransferDto.class);
        assertThat(pending.status()).isEqualTo(TransferStatus.PENDING);

        ResponseEntity<CommandResult> executed = rest.postForEntity(
                "/api/transfers/" + id + "/execute", null, CommandResult.class);
        assertThat(executed.getStatusCode()).isEqualTo(HttpStatus.OK);

        TransferDto afterExecution = rest.getForObject("/api/transfers/" + id, TransferDto.class);
        assertThat(afterExecution.status()).isEqualTo(TransferStatus.EXECUTED);

        ResponseEntity<String> secondExecution = rest.postForEntity(
                "/api/transfers/" + id + "/execute", null, String.class);
        assertThat(secondExecution.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);

        ResponseEntity<String> cancellation = rest.postForEntity(
                "/api/transfers/" + id + "/cancel", null, String.class);
        assertThat(cancellation.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);

        ResponseEntity<String> history = rest.getForEntity(
                "/api/transfers/" + id + "/history", String.class);
        assertThat(history.getBody()).contains("TransferCreatedEvent", "TransferExecutedEvent");
    }

    @Test
    void should_reject_transfer_below_or_equal_to_100_dh() {
        ResponseEntity<String> at100 = rest.postForEntity(
                "/api/transfers", request(RIB, "100.00"), String.class);
        assertThat(at100.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);

        ResponseEntity<String> below100 = rest.postForEntity(
                "/api/transfers", request(RIB, "99.99"), String.class);
        assertThat(below100.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test
    void should_reject_when_balance_is_insufficient() {
        ResponseEntity<String> response = rest.postForEntity(
                "/api/transfers", request(LOW_BALANCE_RIB, "500.00"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody()).contains("Solde insuffisant");
    }

    @Test
    void should_reject_when_source_account_is_unknown() {
        ResponseEntity<String> response = rest.postForEntity(
                "/api/transfers", request(UNKNOWN_ACCOUNT_RIB, "500.00"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody()).contains("introuvable");
    }

    @Test
    void should_cancel_a_pending_transfer() {
        ResponseEntity<CommandResult> created = rest.postForEntity(
                "/api/transfers", request(RIB, "300.00"), CommandResult.class);
        String id = created.getBody().id();

        ResponseEntity<CommandResult> canceled = rest.postForEntity(
                "/api/transfers/" + id + "/cancel", null, CommandResult.class);
        assertThat(canceled.getStatusCode()).isEqualTo(HttpStatus.OK);

        TransferDto dto = rest.getForObject("/api/transfers/" + id, TransferDto.class);
        assertThat(dto.status()).isEqualTo(TransferStatus.CANCELED);
    }
}
