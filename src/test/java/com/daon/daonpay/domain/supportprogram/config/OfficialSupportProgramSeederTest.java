package com.daon.daonpay.domain.supportprogram.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.daon.daonpay.domain.supportprogram.entity.SupportProgram;
import com.daon.daonpay.domain.supportprogram.repository.SupportProgramRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.boot.DefaultApplicationArguments;

class OfficialSupportProgramSeederTest {

    private final SupportProgramRepository programs = Mockito.mock(SupportProgramRepository.class);
    private final OfficialSupportProgramSeeder seeder = new OfficialSupportProgramSeeder(programs);

    @Test
    void seedsOnlyTheFourReviewedOfficialPrograms() {
        seeder.run(new DefaultApplicationArguments(new String[0]));

        ArgumentCaptor<SupportProgram> captor = ArgumentCaptor.forClass(SupportProgram.class);
        verify(programs, times(4)).save(captor.capture());

        assertThat(captor.getAllValues())
                .extracting(SupportProgram::getName)
                .containsExactly(
                        "긴급복지지원",
                        "긴급돌봄 지원사업",
                        "풍수해·지진재해보험",
                        "재난적의료비 지원");
        assertThat(captor.getAllValues())
                .allSatisfy(program -> assertThat(program.getRegion()).isEqualTo("ALL"));
    }

    @Test
    void doesNotDuplicateProgramsThatAreAlreadyPresent() {
        when(programs.existsByName(anyString())).thenReturn(true);

        seeder.run(new DefaultApplicationArguments(new String[0]));

        verify(programs, never()).save(any());
    }
}
