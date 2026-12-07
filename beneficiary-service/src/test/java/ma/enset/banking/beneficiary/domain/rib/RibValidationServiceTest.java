package ma.enset.banking.beneficiary.domain.rib;

import ma.enset.banking.common.exception.InvalidRibException;
import ma.enset.banking.common.rib.MoroccanRibValidator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RibValidationServiceTest {

    private final RibValidationService service = new RibValidationService();

    @Test
    void should_accept_a_valid_rib() {
        String rib = MoroccanRibValidator.withKey("0117800000123456789012");

        assertThatCode(() -> service.validate(rib)).doesNotThrowAnyException();
    }

    @Test
    void should_reject_a_malformed_rib() {
        assertThatThrownBy(() -> service.validate("1234"))
                .isInstanceOf(InvalidRibException.class)
                .hasMessageContaining("24 chiffres");
    }

    @Test
    void should_reject_a_rib_with_bad_key() {
        String valid = MoroccanRibValidator.withKey("0117800000123456789012");
        String badKey = valid.substring(0, 22) + "00";

        assertThatThrownBy(() -> service.validate(badKey))
                .isInstanceOf(InvalidRibException.class)
                .hasMessageContaining("Cle RIB invalide");
    }

    @Test
    void should_reject_a_rib_refused_by_the_simulated_bank_api() {
        String blacklisted = MoroccanRibValidator.withKey("9997800000123456789012");

        assertThatThrownBy(() -> service.validate(blacklisted))
                .isInstanceOf(InvalidRibException.class)
                .hasMessageContaining("service bancaire");
    }
}
