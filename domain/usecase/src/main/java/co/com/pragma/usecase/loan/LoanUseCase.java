package co.com.pragma.usecase.loan;

import co.com.pragma.model.loan.Loan;
import co.com.pragma.model.loan.gateways.LoanRepository;
import co.com.pragma.usecase.loantype.LoanTypeUseCase;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@RequiredArgsConstructor
public class LoanUseCase {

    private final LoanRepository loanRepository;
    private final LoanTypeUseCase loanTypeUseCase;

    public Mono<Loan> saveLoan(Loan loan){
        return validateReactive(loan)
                .flatMap(loanRepository::saveLoan);
    }

    protected Mono<Loan> validateReactive(Loan loan) {

        List<String> syncErrors = Stream.of(
                validate(isNotBlank(loan.getEmail()), "Email cannot be null or blank"),
                validate(isEmailValid(loan.getEmail()), "The email format is invalid"),
                validate(isPositive(loan.getAmount()), "Amount must be positive")
        ).flatMap(Optional::stream).toList();

        return loanTypeUseCase.findById(loan.getIdLoanType())
                .switchIfEmpty(Mono.defer(() -> {
                    List<String> allErrors = Stream.concat(
                            syncErrors.stream(),
                            Stream.of("Loan type doesn't exist")
                    ).toList();
                    return Mono.error(new ValidationException(allErrors));
                }))
                .flatMap(loanType -> {
                    List<String> asyncErrors = new ArrayList<>();
                    if (loan.getAmount().compareTo(loanType.getMinimumAmount()) < 0
                            || loan.getAmount().compareTo(loanType.getMaximumAmount()) > 0) {
                        asyncErrors.add("Amount must be between " +
                                loanType.getMinimumAmount() + " and " +
                                loanType.getMaximumAmount());
                    }
                    List<String> allErrors = Stream.concat(syncErrors.stream(), asyncErrors.stream()).toList();
                    return allErrors.isEmpty()
                            ? Mono.just(loan)
                            : Mono.error(new ValidationException(allErrors));
                });

    }

    private Optional<String> validate(boolean condition, String message) {
        return condition ? Optional.empty() : Optional.of(message);
    }

    private boolean isNotBlank(String value) {
        return value != null && !value.isBlank();
    }

    private boolean isPositive(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }

    private boolean isEmailValid(String email) {
        if (email == null) return false;
        String emailRegex = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$";
        return email.matches(emailRegex);
    }
}
