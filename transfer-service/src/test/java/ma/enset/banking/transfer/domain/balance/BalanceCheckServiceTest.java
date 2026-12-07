package ma.enset.banking.transfer.domain.balance;

import ma.enset.banking.common.exception.BusinessException;
import ma.enset.banking.common.exception.InvalidRibException;
import ma.enset.banking.common.rib.MoroccanRibValidator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BalanceCheckServiceTest {

    private final BalanceCheckService service = new BalanceCheckService();

    private static final String NORMAL_RIB = MoroccanRibValidator.withKey("0117800000123456789012");
    private static final String LOW_BALANCE_RIB = MoroccanRibValidator.withKey("7777800000123456789012");
    private static final String UNKNOWN_ACCOUNT_RIB = MoroccanRibValidator.withKey("9997800000123456789012");

    @Test
    void should_accept_when_balance_covers_amount() {
        assertThatCode(() -> service.checkSufficientBalance(NORMAL_RIB, new BigDecimal("150.00")))
                .doesNotThrowAnyException();
    }

    @Test
    void should_reject_insufficient_balance() {
        assertThatThrownBy(() -> service.checkSufficientBalance(LOW_BALANCE_RIB, new BigDecimal("150.00")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Solde insuffisant");
    }

    @Test
    void should_reject_unknown_account() {
        assertThatThrownBy(() -> service.checkSufficientBalance(UNKNOWN_ACCOUNT_RIB, new BigDecimal("150.00")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("introuvable");
    }

    @Test
    void should_reject_malformed_rib() {
        assertThatThrownBy(() -> service.checkSufficientBalance("ABC", new BigDecimal("150.00")))
                .isInstanceOf(InvalidRibException.class);
    }
}
