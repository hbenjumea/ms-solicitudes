package co.com.pragma.model.loan;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@ToString
public class Loan {

    private Long id;
    private BigDecimal amount;
    private Integer terms;
    private String email;
    private Integer idStatus;
    private Integer idLoanType;

}
