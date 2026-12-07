package ma.enset.banking.beneficiary;

import ma.enset.banking.common.dto.BeneficiaryDto;
import ma.enset.banking.common.dto.CommandResult;
import ma.enset.banking.common.dto.CreateBeneficiaryRequest;
import ma.enset.banking.common.dto.UpdateBeneficiaryRequest;
import ma.enset.banking.common.enums.PersonType;
import ma.enset.banking.common.rib.MoroccanRibValidator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test d'integration du service beneficiaires : CQRS complet (commande REST -&gt; Axon
 * -&gt; Event Store JPA -&gt; projection H2) sans dependance a Axon Server ni a Eureka.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class BeneficiaryIntegrationTest {

    private static final String RIB = MoroccanRibValidator.withKey("0117800000123456789012");
    private static final String RIB_2 = MoroccanRibValidator.withKey("0227800000987654321012");

    @Autowired
    private TestRestTemplate rest;

    @Test
    void should_create_read_update_and_delete_beneficiary() {
        ResponseEntity<CommandResult> created = rest.postForEntity(
                "/api/beneficiaries",
                new CreateBeneficiaryRequest("NACHIT", "Taha", RIB, PersonType.PHYSIQUE),
                CommandResult.class);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody()).isNotNull();
        String id = created.getBody().id();

        ResponseEntity<BeneficiaryDto> read = rest.getForEntity("/api/beneficiaries/" + id, BeneficiaryDto.class);
        assertThat(read.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(read.getBody().nom()).isEqualTo("NACHIT");
        assertThat(read.getBody().rib()).isEqualTo(RIB);

        ResponseEntity<CommandResult> updated = rest.exchange(
                "/api/beneficiaries/" + id,
                org.springframework.http.HttpMethod.PUT,
                new org.springframework.http.HttpEntity<>(
                        new UpdateBeneficiaryRequest("NACHIT", "Taha", RIB_2, PersonType.MORALE),
                        null),
                CommandResult.class);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<BeneficiaryDto> afterUpdate = rest.getForEntity(
                "/api/beneficiaries/" + id, BeneficiaryDto.class);
        assertThat(afterUpdate.getBody().typePersonne()).isEqualTo(PersonType.MORALE);

        ResponseEntity<String> history = rest.getForEntity(
                "/api/beneficiaries/" + id + "/history", String.class);
        assertThat(history.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(history.getBody()).contains("BeneficiaryCreatedEvent", "BeneficiaryUpdatedEvent");

        rest.delete("/api/beneficiaries/" + id);
        ResponseEntity<String> afterDelete = rest.getForEntity(
                "/api/beneficiaries/" + id, String.class);
        assertThat(afterDelete.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_reject_invalid_rib_and_duplicate_rib() {
        String rib = MoroccanRibValidator.withKey("0337800000111111111112");
        ResponseEntity<String> invalid = rest.postForEntity(
                "/api/beneficiaries",
                new CreateBeneficiaryRequest("ALAMI", "Sara", "123456", PersonType.PHYSIQUE),
                String.class);
        assertThat(invalid.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        ResponseEntity<CommandResult> first = rest.postForEntity(
                "/api/beneficiaries",
                new CreateBeneficiaryRequest("ALAMI", "Sara", rib, PersonType.PHYSIQUE),
                CommandResult.class);
        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        ResponseEntity<String> duplicate = rest.postForEntity(
                "/api/beneficiaries",
                new CreateBeneficiaryRequest("BENNANI", "Amine", rib, PersonType.PHYSIQUE),
                String.class);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(duplicate.getBody()).contains("existe deja");
    }
}
