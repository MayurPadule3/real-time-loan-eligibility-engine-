
package com.loanengine.application.entity;

import com.loanengine.application.eligibility.model.EligibilityDecision;
import com.loanengine.application.eligibility.model.EligibilityReason;
import com.loanengine.application.scoring.CreditRiskCategory;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "eligibility_decisions")
public class EligibilityDecisionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_application_id", nullable = false)
    private LoanApplication loanApplication;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "credit_profile_id", nullable = false)
    private CreditProfile creditProfile;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EligibilityDecision decision;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "eligibility_decision_reasons",
            joinColumns = @JoinColumn(name = "eligibility_decision_id")
    )
    @OrderColumn(name = "reason_order")
    @Enumerated(EnumType.STRING)
    @Column(name = "reason", nullable = false, length = 50)
    private List<EligibilityReason> reasons = new ArrayList<>();

    @Column(name = "debt_to_income_ratio", precision = 7, scale = 2)
    private BigDecimal debtToIncomeRatio;

    @Column(name = "credit_score")
    private Integer creditScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "credit_risk_category", length = 20)
    private CreditRiskCategory creditRiskCategory;

    @Column(name = "rule_version", nullable = false, length = 20)
    private String ruleVersion;

    @Column(name = "evaluated_at", nullable = false, updatable = false)
    private LocalDateTime evaluatedAt;

    protected EligibilityDecisionEntity() {
        // Required by JPA
    }

    public EligibilityDecisionEntity(
            LoanApplication loanApplication,
            CreditProfile creditProfile,
            EligibilityDecision decision,
            List<EligibilityReason> reasons,
            BigDecimal debtToIncomeRatio,
            Integer creditScore,
            CreditRiskCategory creditRiskCategory,
            String ruleVersion) {

        this.loanApplication = Objects.requireNonNull(
                loanApplication, "Loan application must not be null");

        this.creditProfile = Objects.requireNonNull(
                creditProfile, "Credit profile must not be null");

        this.decision = Objects.requireNonNull(
                decision, "Decision must not be null");

        this.reasons = new ArrayList<>(
                Objects.requireNonNull(reasons, "Reasons must not be null"));

        if (this.reasons.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one eligibility reason is required");
        }

        this.debtToIncomeRatio = debtToIncomeRatio;
        this.creditScore = creditScore;
        this.creditRiskCategory = creditRiskCategory;

        if (ruleVersion == null || ruleVersion.isBlank()) {
            throw new IllegalArgumentException(
                    "Rule version must not be blank");
        }

        this.ruleVersion = ruleVersion;
    }

    @PrePersist
    protected void onCreate() {
        this.evaluatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public LoanApplication getLoanApplication() {
        return loanApplication;
    }

    public CreditProfile getCreditProfile() {
        return creditProfile;
    }

    public EligibilityDecision getDecision() {
        return decision;
    }

    public List<EligibilityReason> getReasons() {
        return List.copyOf(reasons);
    }

    public BigDecimal getDebtToIncomeRatio() {
        return debtToIncomeRatio;
    }

    public Integer getCreditScore() {
        return creditScore;
    }

    public CreditRiskCategory getCreditRiskCategory() {
        return creditRiskCategory;
    }

    public String getRuleVersion() {
        return ruleVersion;
    }

    public LocalDateTime getEvaluatedAt() {
        return evaluatedAt;
    }
}
