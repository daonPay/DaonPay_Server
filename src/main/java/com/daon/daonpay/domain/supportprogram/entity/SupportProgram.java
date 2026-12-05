package com.daon.daonpay.domain.supportprogram.entity;

import com.daon.daonpay.domain.supportprogram.dto.request.SupportProgramCreateRequest;
import com.daon.daonpay.domain.supportprogram.dto.request.SupportProgramSearchCondition;
import com.daon.daonpay.domain.user.entity.Gender;
import com.daon.daonpay.domain.user.entity.IncomeBracket;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SupportProgram {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 50)
    private String region;

    private int minAge;
    private int maxAge;

    @Enumerated(EnumType.STRING)
    private IncomeBracket maxIncomeBracket;

    @Column(length = 2_000)
    private String description;

    /** 사람이 읽는 지원 대상 설명. 예: "침수 피해를 입은 저소득 가구" */
    @Column(length = 500)
    private String eligibleTarget;

    /** 신청 서류·기간 등 사람이 읽는 조건 설명. */
    @Column(length = 2_000)
    private String applicationConditions;

    @Column(length = 200)
    private String contact;

    @Enumerated(EnumType.STRING)
    private GenderRequirement genderRequirement;

    private Boolean householdHeadRequired;
    private Integer minChildren;
    private boolean active = true;

    @Builder
    private SupportProgram(
            String name,
            String region,
            Integer minAge,
            Integer maxAge,
            IncomeBracket maxIncomeBracket,
            String description,
            String eligibleTarget,
            String applicationConditions,
            String contact,
            GenderRequirement genderRequirement,
            Boolean householdHeadRequired,
            Integer minChildren,
            Boolean active) {
        this.name = name;
        this.region = region;
        this.minAge = minAge == null ? 0 : minAge;
        this.maxAge = maxAge == null ? 130 : maxAge;
        this.maxIncomeBracket = maxIncomeBracket;
        this.description = description;
        this.eligibleTarget = eligibleTarget;
        this.applicationConditions = applicationConditions;
        this.contact = contact;
        this.genderRequirement = genderRequirement == null ? GenderRequirement.ANY : genderRequirement;
        this.householdHeadRequired = Boolean.TRUE.equals(householdHeadRequired);
        this.minChildren = minChildren == null ? 0 : minChildren;
        this.active = active == null || active;
    }

    public static SupportProgram create(SupportProgramCreateRequest request) {
        return SupportProgram.builder()
                .name(request.name().trim())
                .region(request.region().trim())
                .minAge(request.minAge())
                .maxAge(request.maxAge())
                .maxIncomeBracket(request.maxIncomeBracket())
                .description(request.description().trim())
                .eligibleTarget(request.eligibleTarget().trim())
                .applicationConditions(request.applicationConditions().trim())
                .contact(request.contact().trim())
                .genderRequirement(request.genderRequirement())
                .householdHeadRequired(request.householdHeadRequired())
                .minChildren(request.minChildren())
                .build();
    }

    public boolean matches(SupportProgramSearchCondition condition) {
        return active
                && matchesRegion(condition.region())
                && matchesKeyword(condition.keyword())
                && matchesAge(condition.age())
                && matchesIncome(condition.incomeBracket())
                && matchesGender(condition.gender())
                && matchesHouseholdHead(condition.householdHead())
                && matchesChildrenCount(condition.childrenCount());
    }

    public boolean isEligible(
            Integer age,
            String userRegion,
            IncomeBracket incomeBracket,
            Gender gender,
            Boolean householdHead,
            Integer childrenCount) {
        return active
                && age != null
                && userRegion != null
                && incomeBracket != null
                && matchesAge(age)
                && matchesRegion(userRegion)
                && matchesIncome(incomeBracket)
                && matchesGender(gender)
                && matchesHouseholdHead(householdHead)
                && matchesChildrenCount(childrenCount);
    }

    private boolean matchesRegion(String userRegion) {
        return userRegion == null || userRegion.isBlank()
                || "ALL".equals(region) || region.equals(userRegion);
    }

    private boolean matchesKeyword(String keyword) {
        return keyword == null || keyword.isBlank()
                || (name != null && name.toLowerCase(Locale.ROOT)
                .contains(keyword.trim().toLowerCase(Locale.ROOT)));
    }

    private boolean matchesAge(Integer age) {
        return age == null || (age >= minAge && age <= maxAge);
    }

    private boolean matchesIncome(IncomeBracket incomeBracket) {
        return incomeBracket == null || maxIncomeBracket == null || incomeBracket.isAtMost(maxIncomeBracket);
    }

    private boolean matchesGender(Gender gender) {
        GenderRequirement requirement = genderRequirement == null ? GenderRequirement.ANY : genderRequirement;
        return requirement == GenderRequirement.ANY || (gender != null && requirement.matches(gender));
    }

    private boolean matchesHouseholdHead(Boolean householdHead) {
        return !Boolean.TRUE.equals(householdHeadRequired) || Boolean.TRUE.equals(householdHead);
    }

    private boolean matchesChildrenCount(Integer childrenCount) {
        int requiredChildren = minChildren == null ? 0 : minChildren;
        return requiredChildren == 0 || (childrenCount != null && childrenCount >= requiredChildren);
    }
}
