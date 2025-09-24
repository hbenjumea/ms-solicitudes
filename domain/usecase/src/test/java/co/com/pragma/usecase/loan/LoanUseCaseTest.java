package co.com.pragma.usecase.loan;

import co.com.pragma.model.loan.Loan;
import co.com.pragma.model.loan.gateways.LoanRepository;
import co.com.pragma.model.loantype.LoanType;
import co.com.pragma.usecase.loantype.LoanTypeUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

public class LoanUseCaseTest {

    private LoanRepository loanRepository; // not needed for validation tests
    private LoanTypeUseCase loanTypeUseCase;
    private LoanUseCase loanUseCase;

    @BeforeEach
    void setup() {
        loanRepository = Mockito.mock(LoanRepository.class);
        loanTypeUseCase = Mockito.mock(LoanTypeUseCase.class);
        loanUseCase = new LoanUseCase(loanRepository, loanTypeUseCase);
    }

    @Test
    void validateReactiveShouldPassValidationWhenLoanIsValid() {
        Loan loan = new Loan(1L, BigDecimal.valueOf(500), 12, "test@example.com", 0, 1);
        LoanType loanType = new LoanType(1, "VIP", BigDecimal.valueOf(100), BigDecimal.valueOf(1000), 10D, 0);

        when(loanTypeUseCase.findById(anyInt())).thenReturn(Mono.just(loanType));

        StepVerifier.create(loanUseCase.validateReactive(loan))
                .expectNext(loan) // passes through
                .verifyComplete();
    }

    @Test
    void validateReactiveShouldFailWhenEmailIsInvalid() {
        Loan loan = new Loan(1L, BigDecimal.valueOf(500), 12, "invalid-email", 0, 1);
        LoanType loanType = new LoanType(1, "VIP", BigDecimal.valueOf(100), BigDecimal.valueOf(1000), 10D, 0);

        when(loanTypeUseCase.findById(anyInt())).thenReturn(Mono.just(loanType));

        StepVerifier.create(loanUseCase.validateReactive(loan))
                .expectErrorSatisfies(error -> {
                    assert error instanceof ValidationException;
                    List<String> messages = ((ValidationException) error).getErrors();
                    assert messages.contains("The email format is invalid");
                })
                .verify();
    }

    @Test
    void validateReactiveShouldFailWhenAmountOutOfRange() {
        Loan loan = new Loan(1L, BigDecimal.valueOf(5000), 12, "test@example.com", 0, 1);
        LoanType loanType = new LoanType(1, "VIP", BigDecimal.valueOf(100), BigDecimal.valueOf(1000), 10D, 0);

        when(loanTypeUseCase.findById(anyInt())).thenReturn(Mono.just(loanType));

        StepVerifier.create(loanUseCase.validateReactive(loan))
                .expectErrorSatisfies(error -> {
                    assert error instanceof ValidationException;
                    List<String> messages = ((ValidationException) error).getErrors();
                    assert messages.stream().anyMatch(m -> m.contains("Amount must be between"));
                })
                .verify();
    }

    @Test
    void validateReactiveShouldFailWhenLoanTypeDoesNotExist() {
        Loan loan = new Loan(1L, BigDecimal.valueOf(500), 12, "test@example.com", 0, 1);

        when(loanTypeUseCase.findById(anyInt())).thenReturn(Mono.empty());

        StepVerifier.create(loanUseCase.validateReactive(loan))
                .expectErrorSatisfies(error -> {
                    assert error instanceof ValidationException;
                    List<String> messages = ((ValidationException) error).getErrors();
                    assert messages.contains("Loan type doesn't exist");
                })
                .verify();
    }

    @Test
    void saveLoanShouldSaveLoanWhenValid() {
        Loan loan = new Loan(1L, BigDecimal.valueOf(500), 12, "valid@email.com", 0, 1);
        LoanType loanType = new LoanType(1, "VIP", BigDecimal.valueOf(100), BigDecimal.valueOf(1000), 10D, 0);

        // Mock loanType lookup
        when(loanTypeUseCase.findById(anyInt())).thenReturn(Mono.just(loanType));
        // Mock repository save
        when(loanRepository.saveLoan(any(Loan.class))).thenReturn(Mono.just(loan));

        StepVerifier.create(loanUseCase.saveLoan(loan))
                .expectNext(loan)
                .verifyComplete();
    }

    @Test
    void saveLoanShouldNotSaveLoanWhenValidationFails() {
        Loan loan = new Loan(1L, BigDecimal.valueOf(500), 12, "invalid-email", 0, 1);
        LoanType loanType = new LoanType(1, "VIP", BigDecimal.valueOf(100), BigDecimal.valueOf(1000), 10D, 0);

        when(loanTypeUseCase.findById(anyInt())).thenReturn(Mono.just(loanType));

        StepVerifier.create(loanUseCase.saveLoan(loan))
                .expectErrorSatisfies(error -> {
                    assert error instanceof ValidationException;
                    List<String> errors = ((ValidationException) error).getErrors();
                    assert errors.contains("The email format is invalid");
                })
                .verify();

        // Verify repository was never called (important!)
        Mockito.verify(loanRepository, Mockito.never()).saveLoan(any(Loan.class));
    }

    @Test
    void saveLoanShouldFailWhenLoanTypeDoesNotExist() {
        Loan loan = new Loan(1L, BigDecimal.valueOf(500), 12, "test@email.com", 0, 1);

        when(loanTypeUseCase.findById(anyInt())).thenReturn(Mono.empty());

        StepVerifier.create(loanUseCase.saveLoan(loan))
                .expectErrorSatisfies(error -> {
                    assert error instanceof ValidationException;
                    List<String> errors = ((ValidationException) error).getErrors();
                    assert errors.contains("Loan type doesn't exist");
                })
                .verify();

        Mockito.verify(loanRepository, Mockito.never()).saveLoan(any(Loan.class));
    }
}
