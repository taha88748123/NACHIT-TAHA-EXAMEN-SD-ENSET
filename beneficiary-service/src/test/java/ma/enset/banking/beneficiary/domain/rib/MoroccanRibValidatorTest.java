package ma.enset.banking.beneficiary.domain.rib;

import ma.enset.banking.common.rib.MoroccanRibValidator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoroccanRibValidatorTest {

    private static final String BASE_22 = "0117800000123456789012";

    @Test
    void should_generate_a_valid_rib_with_its_key() {
        String rib = MoroccanRibValidator.withKey(BASE_22);

        assertThat(rib).hasSize(24).matches("\\d{24}");
        assertThat(MoroccanRibValidator.isValidFormat(rib)).isTrue();
        assertThat(MoroccanRibValidator.hasValidKey(rib)).isTrue();
    }

    @Test
    void should_reject_a_rib_with_an_invalid_key() {
        String rib = MoroccanRibValidator.withKey(BASE_22);
        String wrongKey = rib.substring(0, 22) + (rib.endsWith("00") ? "01" : "00");

        assertThat(MoroccanRibValidator.hasValidKey(wrongKey)).isFalse();
    }

    @Test
    void should_reject_bad_format() {
        assertThat(MoroccanRibValidator.isValidFormat("12345")).isFalse();
        assertThat(MoroccanRibValidator.isValidFormat("011780000012345678901A")).isFalse();
        assertThat(MoroccanRibValidator.isValidFormat(null)).isFalse();
    }

    @Test
    void should_reject_invalid_base_for_key_computation() {
        assertThatThrownBy(() -> MoroccanRibValidator.computeKey("123"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
