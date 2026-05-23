package com.microloan.application.service;

import com.microloan.domain.enums.TransactionCategory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

@DisplayName("BankStatementService — Transaction Classifier Tests")
class BankStatementParserTest {

    private BankStatementService service;

    @BeforeEach
    void setUp() {
        // Instantiate directly — classifier has no dependencies
        service = new BankStatementService(null, null, null);
    }

    @ParameterizedTest(name = "[{index}] ''{0}'' → {2}")
    @CsvSource({
        "NETT SALARY PAYMENT ACME LTD,5000,SALARY,CREDIT",
        "PAYROLL DEPOSIT JAN 2026,30000,SALARY,CREDIT",
        "MONTHLY WAGES,15000,SALARY,CREDIT",
        "CHECKERS WITHDRAWAL,450,GROCERIES,DEBIT",
        "PICK N PAY #103,1200,GROCERIES,DEBIT",
        "NETFLIX SUBSCRIPTION,199,SUBSCRIPTION,DEBIT",
        "DSTV MONTHLY DEBIT,1000,SUBSCRIPTION,DEBIT",
        "SPOTIFY PREMIUM,100,SUBSCRIPTION,DEBIT",
        "RESIDENTIAL RENT PAYMENT,7500,RENT,DEBIT",
        "LANDLORD TRANSFER,8000,RENT,DEBIT",
        "BP FUEL SERVICE,650,TRANSPORT,DEBIT",
        "UBER TECHNOLOGIES,250,TRANSPORT,DEBIT",
        "DISCOVERY MEDICAL AID,2500,INSURANCE,DEBIT",
        "OLD MUTUAL LIFE,500,INSURANCE,DEBIT",
        "HOME LOAN REPAYMENT,3000,LOAN_REPAYMENT,DEBIT",
        "UNKNOWN MERCHANT XYZ,100,OTHER,DEBIT"
    })
    @DisplayName("Should classify transaction descriptions correctly")
    void shouldClassifyCorrectly(String description, String amount, String expectedCategory, String direction) {
        TransactionCategory result = service.classify(description, new BigDecimal(amount), direction);
        assertThat(result.name()).isEqualTo(expectedCategory);
    }

    @Test
    @DisplayName("Salary credit should not classify DEBIT as SALARY")
    void salaryKeywordInDebitShouldNotClassifyAsSalary() {
        // A DEBIT with "SALARY" in description (edge case) should not be SALARY
        TransactionCategory result = service.classify("SALARY REVERSAL", new BigDecimal("5000"), "DEBIT");
        assertThat(result).isNotEqualTo(TransactionCategory.SALARY);
    }

    @Test
    @DisplayName("Case-insensitive matching should work")
    void caseInsensitiveClassification() {
        TransactionCategory lower = service.classify("salary payment", new BigDecimal("20000"), "CREDIT");
        TransactionCategory upper = service.classify("SALARY PAYMENT", new BigDecimal("20000"), "CREDIT");
        assertThat(lower).isEqualTo(upper).isEqualTo(TransactionCategory.SALARY);
    }
}
