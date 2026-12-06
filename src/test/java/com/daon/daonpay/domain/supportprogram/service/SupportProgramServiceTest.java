package com.daon.daonpay.domain.supportprogram.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.domain.supportprogram.dto.request.SupportProgramCreateRequest;
import com.daon.daonpay.domain.supportprogram.dto.request.SupportProgramSearchCondition;
import com.daon.daonpay.domain.supportprogram.entity.GenderRequirement;
import com.daon.daonpay.domain.supportprogram.entity.SupportProgram;
import com.daon.daonpay.domain.supportprogram.repository.SupportProgramRepository;
import com.daon.daonpay.domain.user.entity.Gender;
import com.daon.daonpay.domain.user.entity.IncomeBracket;
import com.daon.daonpay.domain.user.entity.Role;
import com.daon.daonpay.domain.user.entity.User;
import com.daon.daonpay.domain.user.repository.UserRepository;
import com.daon.daonpay.global.exception.CustomException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SupportProgramServiceTest {

    private final SupportProgramRepository programs = mock(SupportProgramRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final DisasterNotificationService notifications = mock(DisasterNotificationService.class);
    private final SupportProgramService service = new SupportProgramService(programs, users, notifications);

    @Test
    void searchAppliesAllProvidedEligibilityFilters() {
        SupportProgram eligible = program("한부모 가정 생활 지원", GenderRequirement.FEMALE, true, 1);
        SupportProgram maleOnly = program("남성 전용", GenderRequirement.MALE, false, 0);
        SupportProgram requiresMoreChildren = program("다자녀 지원", GenderRequirement.ANY, false, 3);
        when(programs.findByActiveTrue()).thenReturn(List.of(eligible, maleOnly, requiresMoreChildren));

        var result = service.search(new SupportProgramSearchCondition(
                "Seoul", "생활", 65, Gender.FEMALE, true, 1, IncomeBracket.LOW));

        assertThat(result).extracting(response -> response.name())
                .containsExactly("한부모 가정 생활 지원");
        assertThat(result.getFirst().eligibleTarget()).isEqualTo("침수 피해를 입은 저소득 가구");
        assertThat(result.getFirst().contact()).isEqualTo("120");
    }

    @Test
    void recommendationExcludesProgramWhenRequiredProfileValueIsMissingOrDoesNotMatch() {
        User user = mock(User.class);
        when(user.getAge()).thenReturn(65);
        when(user.getRegion()).thenReturn("Seoul");
        when(user.getIncomeBracket()).thenReturn(IncomeBracket.LOW);
        when(user.getGender()).thenReturn(Gender.FEMALE);
        when(user.getHouseholdHead()).thenReturn(false);
        when(user.getChildrenCount()).thenReturn(1);
        when(users.findById(1L)).thenReturn(Optional.of(user));

        SupportProgram openToAll = program("기본 지원", GenderRequirement.ANY, false, 0);
        SupportProgram requiresHead = program("세대주 지원", GenderRequirement.FEMALE, true, 1);
        when(programs.findByActiveTrue()).thenReturn(List.of(openToAll, requiresHead));

        var result = service.recommend(1L);

        assertThat(result).extracting(response -> response.name()).containsExactly("기본 지원");
    }

    @Test
    void createStoresDetailedInformationForListAndDetailResponses() {
        when(programs.save(any(SupportProgram.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var request = new SupportProgramCreateRequest(
                " 어르신 재난 생활 지원 ", " Seoul ", 60, 130, IncomeBracket.LOWER_MIDDLE,
                "침수 피해를 본 고령층의 생활 안정을 지원합니다.",
                "침수 피해를 입은 저소득 고령 가구", "신분증과 피해 사실 확인서를 제출", "120",
                GenderRequirement.ANY, false, 0);

        var result = service.create(request);

        assertThat(result.name()).isEqualTo("어르신 재난 생활 지원");
        assertThat(result.region()).isEqualTo("Seoul");
        assertThat(result.applicationConditions()).contains("피해 사실");
    }

    @Test
    void createNotifiesOnlyEligibleNonAdminUsers() {
        when(programs.save(any(SupportProgram.class))).thenAnswer(invocation -> invocation.getArgument(0));
        User eligible = user(10L, Role.GENERAL, "Seoul", 65);
        User wrongRegion = user(11L, Role.VULNERABLE, "Busan", 65);
        User admin = user(12L, Role.ADMIN, "Seoul", 65);
        when(users.findAll()).thenReturn(List.of(eligible, wrongRegion, admin));

        service.create(new SupportProgramCreateRequest(
                "새 어르신 재난 지원", "Seoul", 60, 130, IncomeBracket.LOWER_MIDDLE,
                "설명", "대상", "조건", "문의처", GenderRequirement.ANY, false, 0));

        verify(notifications).createNewBenefit(10L, "새 어르신 재난 지원");
    }

    @Test
    void createRejectsAnAlreadyRegisteredProgramName() {
        when(programs.existsByName("재난 복구 지원")).thenReturn(true);
        var request = new SupportProgramCreateRequest(
                "재난 복구 지원", "ALL", 0, 130, IncomeBracket.HIGH,
                "설명", "대상", "조건", "문의처", GenderRequirement.ANY, false, 0);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(CustomException.class);
        verifyNoInteractions(notifications);
    }

    private User user(Long id, Role role, String region, int age) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getRole()).thenReturn(role);
        when(user.getAge()).thenReturn(age);
        when(user.getRegion()).thenReturn(region);
        when(user.getIncomeBracket()).thenReturn(IncomeBracket.LOWER_MIDDLE);
        when(user.getGender()).thenReturn(Gender.FEMALE);
        when(user.getHouseholdHead()).thenReturn(false);
        when(user.getChildrenCount()).thenReturn(0);
        return user;
    }

    private SupportProgram program(
            String name,
            GenderRequirement genderRequirement,
            boolean householdHeadRequired,
            int minChildren) {
        return SupportProgram.builder()
                .name(name)
                .region("Seoul")
                .minAge(60)
                .maxAge(130)
                .maxIncomeBracket(IncomeBracket.LOWER_MIDDLE)
                .description("지원사업 설명")
                .eligibleTarget("침수 피해를 입은 저소득 가구")
                .applicationConditions("피해 사실 확인서 제출")
                .contact("120")
                .genderRequirement(genderRequirement)
                .householdHeadRequired(householdHeadRequired)
                .minChildren(minChildren)
                .build();
    }
}
