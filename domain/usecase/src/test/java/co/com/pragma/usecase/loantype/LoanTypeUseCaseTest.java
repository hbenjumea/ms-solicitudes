package co.com.pragma.usecase.loantype;

import co.com.pragma.model.loantype.LoanType;
import co.com.pragma.model.loantype.gateways.LoanTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

public class LoanTypeUseCaseTest {

    private LoanTypeRepository loanTypeRepository;
    private LoanTypeUseCase loanTypeUseCase;

    @BeforeEach
    void setup(){
        loanTypeRepository = Mockito.mock(LoanTypeRepository.class);
        loanTypeUseCase = new LoanTypeUseCase(loanTypeRepository);
    }

    @Test
    void findByIdShouldGetLoanTypeValid(){

        LoanType loanType = new LoanType(1, "VIP", BigDecimal.valueOf(100), BigDecimal.valueOf(1000), 10D, 0);

        when(loanTypeRepository.findById(anyInt())).thenReturn(Mono.just(loanType));

        StepVerifier.create(loanTypeUseCase.findById(1))
                .expectNext(loanType) // passes through
                .verifyComplete();
    }

}
