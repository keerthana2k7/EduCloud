package com.educloud.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GradeCalculationServiceTest {

    private final GradeCalculationService service = new GradeCalculationService();

    @Test
    @DisplayName("Maps percentage bands accurately onto the 10-point CBCS grading scale")
    void shouldComputeLetterGradesAndPoints() {
        assertThat(service.computeGrade(bd("95"), bd("100"), bd("40")))
                .satisfies(r -> {
                    assertThat(r.gradeLetter()).isEqualTo("O");
                    assertThat(r.gradePoint()).isEqualByComparingTo("10.00");
                    assertThat(r.passed()).isTrue();
                });

        assertThat(service.computeGrade(bd("82"), bd("100"), bd("40")).gradeLetter()).isEqualTo("A+");
        assertThat(service.computeGrade(bd("72"), bd("100"), bd("40")).gradeLetter()).isEqualTo("A");
        assertThat(service.computeGrade(bd("61"), bd("100"), bd("40")).gradeLetter()).isEqualTo("B+");
        assertThat(service.computeGrade(bd("50"), bd("100"), bd("40")).gradeLetter()).isEqualTo("B");
        assertThat(service.computeGrade(bd("42"), bd("100"), bd("40")).gradeLetter()).isEqualTo("C");
        assertThat(service.computeGrade(bd("39.5"), bd("100"), bd("40")))
                .satisfies(r -> {
                    assertThat(r.gradeLetter()).isEqualTo("F");
                    assertThat(r.gradePoint()).isEqualByComparingTo("0.00");
                    assertThat(r.passed()).isFalse();
                });
    }

    @Test
    @DisplayName("Fails student if below exam passingMarks even when percentage >= 40%")
    void shouldRespectExamPassingMarks() {
        var result = service.computeGrade(bd("22"), bd("50"), bd("25"));
        assertThat(result.percentage()).isEqualByComparingTo("44.00");
        assertThat(result.passed()).isFalse();
        assertThat(result.gradeLetter()).isEqualTo("F");
    }

    @Test
    @DisplayName("Computes credit-weighted GPA using BigDecimal HALF_UP rounding")
    void shouldComputeCreditWeightedGpa() {
        BigDecimal gpa = service.computeWeightedGpa(List.of(
                new GradeCalculationService.CreditGradePair(bd("4.0"), bd("10.00")),
                new GradeCalculationService.CreditGradePair(bd("3.0"), bd("8.00"))
        ));
        // (40 + 24) / 7 = 9.1428... -> 9.14
        assertThat(gpa).isEqualByComparingTo("9.14");
        assertThat(service.computeWeightedGpa(List.of())).isEqualByComparingTo("0.00");
    }

    private BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
