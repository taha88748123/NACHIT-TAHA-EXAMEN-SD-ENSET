package ma.enset.banking.transfer.domain.aggregate;

import ma.enset.banking.common.enums.TransferType;
import ma.enset.banking.common.exception.BusinessException;
import ma.enset.banking.common.exception.InvalidStateTransitionException;
import ma.enset.banking.common.rib.MoroccanRibValidator;
import ma.enset.banking.transfer.domain.command.CancelTransferCommand;
import ma.enset.banking.transfer.domain.command.CreateTransferCommand;
import ma.enset.banking.transfer.domain.command.ExecuteTransferCommand;
import ma.enset.banking.transfer.domain.command.RejectTransferCommand;
import ma.enset.banking.transfer.domain.event.TransferCanceledEvent;
import ma.enset.banking.transfer.domain.event.TransferCreatedEvent;
import ma.enset.banking.transfer.domain.event.TransferExecutedEvent;
import ma.enset.banking.transfer.domain.event.TransferRejectedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

class TransferAggregateTest {

    private static final String RIB = MoroccanRibValidator.withKey("0117800000123456789012");
    private static final LocalDate DATE = LocalDate.of(2026, 12, 7);

    private AggregateTestFixture<TransferAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(TransferAggregate.class);
    }

    private CreateTransferCommand createCommand(String id, String amount) {
        return new CreateTransferCommand(id, "beneficiary-1", RIB, new BigDecimal(amount),
                "Virement de test", DATE, TransferType.NORMAL);
    }

    private TransferCreatedEvent createdEvent(String id, String amount) {
        return new TransferCreatedEvent(id, "beneficiary-1", RIB, new BigDecimal(amount),
                "Virement de test", DATE, TransferType.NORMAL);
    }

    @Test
    void should_create_transfer_in_pending_state() {
        fixture.givenNoPriorActivity()
                .when(createCommand("t1", "150.00"))
                .expectEvents(createdEvent("t1", "150.00"));
    }

    @Test
    void should_reject_amount_equal_to_100() {
        fixture.givenNoPriorActivity()
                .when(createCommand("t1", "100.00"))
                .expectException(BusinessException.class);
    }

    @Test
    void should_reject_amount_below_100() {
        fixture.givenNoPriorActivity()
                .when(createCommand("t1", "99.99"))
                .expectException(BusinessException.class);
    }

    @Test
    void should_execute_pending_transfer() {
        fixture.given(createdEvent("t1", "150.00"))
                .when(new ExecuteTransferCommand("t1"))
                .expectEvents(new TransferExecutedEvent("t1"));
    }

    @Test
    void should_reject_pending_transfer_with_reason() {
        fixture.given(createdEvent("t1", "150.00"))
                .when(new RejectTransferCommand("t1", "Compte beneficiaire bloque"))
                .expectEvents(new TransferRejectedEvent("t1", "Compte beneficiaire bloque"));
    }

    @Test
    void should_require_reject_reason() {
        fixture.given(createdEvent("t1", "150.00"))
                .when(new RejectTransferCommand("t1", "  "))
                .expectException(BusinessException.class);
    }

    @Test
    void should_cancel_pending_transfer() {
        fixture.given(createdEvent("t1", "150.00"))
                .when(new CancelTransferCommand("t1"))
                .expectEvents(new TransferCanceledEvent("t1"));
    }

    @Test
    void should_reject_execution_of_an_already_executed_transfer() {
        fixture.given(
                        createdEvent("t1", "150.00"),
                        new TransferExecutedEvent("t1"))
                .when(new ExecuteTransferCommand("t1"))
                .expectException(InvalidStateTransitionException.class);
    }

    @Test
    void should_reject_cancellation_after_execution() {
        fixture.given(
                        createdEvent("t1", "150.00"),
                        new TransferExecutedEvent("t1"))
                .when(new CancelTransferCommand("t1"))
                .expectException(InvalidStateTransitionException.class);
    }

    @Test
    void should_reject_execution_after_rejection() {
        fixture.given(
                        createdEvent("t1", "150.00"),
                        new TransferRejectedEvent("t1", "RIB beneficiaire invalide"))
                .when(new ExecuteTransferCommand("t1"))
                .expectException(InvalidStateTransitionException.class);
    }

    @Test
    void should_reject_cancellation_after_cancellation() {
        fixture.given(
                        createdEvent("t1", "150.00"),
                        new TransferCanceledEvent("t1"))
                .when(new CancelTransferCommand("t1"))
                .expectException(InvalidStateTransitionException.class);
    }
}
