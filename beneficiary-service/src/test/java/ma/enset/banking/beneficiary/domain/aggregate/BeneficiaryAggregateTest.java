package ma.enset.banking.beneficiary.domain.aggregate;

import ma.enset.banking.beneficiary.domain.command.CreateBeneficiaryCommand;
import ma.enset.banking.beneficiary.domain.command.DeleteBeneficiaryCommand;
import ma.enset.banking.beneficiary.domain.command.UpdateBeneficiaryCommand;
import ma.enset.banking.beneficiary.domain.event.BeneficiaryCreatedEvent;
import ma.enset.banking.beneficiary.domain.event.BeneficiaryDeletedEvent;
import ma.enset.banking.beneficiary.domain.event.BeneficiaryUpdatedEvent;
import ma.enset.banking.common.enums.PersonType;
import ma.enset.banking.common.exception.BusinessException;
import ma.enset.banking.common.exception.InvalidRibException;
import ma.enset.banking.common.rib.MoroccanRibValidator;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BeneficiaryAggregateTest {

    private static final String RIB = MoroccanRibValidator.withKey("0117800000123456789012");
    private static final String RIB_2 = MoroccanRibValidator.withKey("0227800000987654321012");

    private AggregateTestFixture<BeneficiaryAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(BeneficiaryAggregate.class);
    }

    @Test
    void should_create_beneficiary() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("b1", "NACHIT", "Taha", RIB, PersonType.PHYSIQUE))
                .expectEvents(new BeneficiaryCreatedEvent("b1", "NACHIT", "Taha", RIB, PersonType.PHYSIQUE));
    }

    @Test
    void should_reject_creation_with_invalid_rib_key() {
        String badRib = RIB.substring(0, 22) + "00";

        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("b1", "NACHIT", "Taha", badRib, PersonType.PHYSIQUE))
                .expectException(InvalidRibException.class);
    }

    @Test
    void should_reject_creation_with_blank_name() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("b1", " ", "Taha", RIB, PersonType.PHYSIQUE))
                .expectException(BusinessException.class);
    }

    @Test
    void should_update_beneficiary() {
        fixture.given(new BeneficiaryCreatedEvent("b1", "NACHIT", "Taha", RIB, PersonType.PHYSIQUE))
                .when(new UpdateBeneficiaryCommand("b1", "NACHIT", "Taha", RIB_2, PersonType.MORALE))
                .expectEvents(new BeneficiaryUpdatedEvent("b1", "NACHIT", "Taha", RIB_2, PersonType.MORALE));
    }

    @Test
    void should_delete_beneficiary() {
        fixture.given(new BeneficiaryCreatedEvent("b1", "NACHIT", "Taha", RIB, PersonType.PHYSIQUE))
                .when(new DeleteBeneficiaryCommand("b1"))
                .expectEvents(new BeneficiaryDeletedEvent("b1"));
    }

    @Test
    void should_reject_update_after_deletion() {
        fixture.given(
                        new BeneficiaryCreatedEvent("b1", "NACHIT", "Taha", RIB, PersonType.PHYSIQUE),
                        new BeneficiaryDeletedEvent("b1"))
                .when(new UpdateBeneficiaryCommand("b1", "NACHIT", "Taha", RIB_2, PersonType.PHYSIQUE))
                .expectException(BusinessException.class);
    }
}
