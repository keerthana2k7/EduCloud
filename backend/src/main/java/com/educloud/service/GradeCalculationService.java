package com.educloud.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Implements EduCloud's 10-point CBCS grading scale and credit-weighted GPA/CGPA
 * calculations using {@link BigDecimal} (never binary floating-point {@code double}).
 */
@Service
public class GradeCalculationService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal P90 = new BigDecimal("90.00");
    private static final BigDecimal P80 = new BigDecimal("80.00");
    private static final BigDecimal P70 = new BigDecimal("70.00");
    private static final BigDecimal P60 = new BigDecimal("60.00");
    private static final BigDecimal P50 = new BigDecimal("50.00");
    private static final BigDecimal P40 = new BigDecimal("40.00");

    public GradeResult computeGrade(BigDecimal marksObtained, BigDecimal maxMarks, BigDecimal passingMarks) {
        if (maxMarks == null || maxMarks.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("maxMarks must be positive.");
        }
        BigDecimal percentage = marksObtained
                .multiply(HUNDRED)
                .divide(maxMarks, 2, RoundingMode.HALF_UP);

        boolean passed = marksObtained.compareTo(passingMarks) >= 0 && percentage.compareTo(P40) >= 0;
        return fromPercentage(percentage, passed);
    }

    public GradeResult fromPercentage(BigDecimal percentage, boolean passed) {
        if (!passed || percentage.compareTo(P40) < 0) {
            return new GradeResult(percentage, "F", new BigDecimal("0.00"), false);
        }
        if (percentage.compareTo(P90) >= 0) {
            return new GradeResult(percentage, "O", new BigDecimal("10.00"), true);
        }
        if (percentage.compareTo(P80) >= 0) {
            return new GradeResult(percentage, "A+", new BigDecimal("9.00"), true);
        }
        if (percentage.compareTo(P70) >= 0) {
            return new GradeResult(percentage, "A", new BigDecimal("8.00"), true);
        }
        if (percentage.compareTo(P60) >= 0) {
            return new GradeResult(percentage, "B+", new BigDecimal("7.00"), true);
        }
        if (percentage.compareTo(P50) >= 0) {
            return new GradeResult(percentage, "B", new BigDecimal("6.00"), true);
        }
        return new GradeResult(percentage, "C", new BigDecimal("5.00"), true);
    }

    public BigDecimal computeWeightedGpa(List<CreditGradePair> items) {
        BigDecimal totalWeighted = BigDecimal.ZERO;
        BigDecimal totalCredits = BigDecimal.ZERO;

        for (CreditGradePair item : items) {
            if (item.credits() != null && item.gradePoint() != null
                    && item.credits().compareTo(BigDecimal.ZERO) > 0) {
                totalWeighted = totalWeighted.add(item.credits().multiply(item.gradePoint()));
                totalCredits = totalCredits.add(item.credits());
            }
        }

        if (totalCredits.compareTo(BigDecimal.ZERO) == 0) {
            return new BigDecimal("0.00");
        }
        return totalWeighted.divide(totalCredits, 2, RoundingMode.HALF_UP);
    }

    public record GradeResult(
            BigDecimal percentage,
            String gradeLetter,
            BigDecimal gradePoint,
            boolean passed
    ) {
    }

    public record CreditGradePair(BigDecimal credits, BigDecimal gradePoint) {
    }
}
