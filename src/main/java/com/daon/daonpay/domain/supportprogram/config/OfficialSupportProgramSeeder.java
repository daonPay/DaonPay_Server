package com.daon.daonpay.domain.supportprogram.config;

import com.daon.daonpay.domain.supportprogram.dto.request.SupportProgramCreateRequest;
import com.daon.daonpay.domain.supportprogram.entity.GenderRequirement;
import com.daon.daonpay.domain.supportprogram.entity.SupportProgram;
import com.daon.daonpay.domain.supportprogram.repository.SupportProgramRepository;
import com.daon.daonpay.domain.user.entity.IncomeBracket;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 시연에 필요한 전국 단위 공식 지원제도를 초기 등록한다.
 *
 * <p>2026-12-06에 각 주관기관 공식 안내 페이지를 기준으로 검토했다. 환경 변수로 명시적으로
 * 활성화할 때만 동작하고, 이름이 같은 항목이 이미 있으면 건너뛰므로 재시작해도 중복 생성하지 않는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "daonpay.support-programs",
        name = "seed-official",
        havingValue = "true")
public class OfficialSupportProgramSeeder implements ApplicationRunner {

    private static final String ALL_REGIONS = "ALL";

    private final SupportProgramRepository programs;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        officialPrograms().forEach(this::createIfAbsent);
    }

    private void createIfAbsent(SupportProgramCreateRequest request) {
        if (programs.existsByName(request.name())) {
            log.info("공식 지원사업이 이미 등록되어 있어 건너뜁니다: {}", request.name());
            return;
        }

        programs.save(SupportProgram.create(request));
        log.info("공식 지원사업을 등록했습니다: {}", request.name());
    }

    private static List<SupportProgramCreateRequest> officialPrograms() {
        return List.of(
                emergencyWelfare(),
                emergencyCare(),
                disasterInsurance(),
                catastrophicMedicalExpense());
    }

    private static SupportProgramCreateRequest emergencyWelfare() {
        return program(
                "긴급복지지원",
                IncomeBracket.LOWER_MIDDLE,
                "위기상황으로 생계유지가 어려운 저소득 가구에 생계·의료·주거 등을 일시적으로 신속 지원하는 제도입니다.",
                "주소득자 사망·실직·휴·폐업, 중한 질병·부상, 화재 또는 자연재해 등으로 생계유지가 곤란한 저소득 가구",
                "긴급복지지원법상 위기상황과 소득·재산 기준을 충족해야 합니다. 거주지 시·군·구청 또는 읍·면·동 행정복지센터에 상담·신청하세요. "
                        + "공식 안내: https://www.mohw.go.kr/menu.es?mid=a10708010100",
                "보건복지상담센터 129 / 거주지 시·군·구청");
    }

    private static SupportProgramCreateRequest emergencyCare() {
        return program(
                "긴급돌봄 지원사업",
                IncomeBracket.HIGH,
                "재난피해 등으로 발생한 갑작스러운 돌봄 공백을 한시적으로 지원하는 사업입니다.",
                "질병·부상·주 돌봄자 부재 또는 재난피해로 긴급하고 일시적인 돌봄이 필요하나 기존 서비스로 해결하기 어려운 국민",
                "긴급성·돌봄 필요성·보충성 세 요건을 모두 충족해야 합니다. 지자체·수행기관 상담을 통해 신청 가능 여부를 확인하세요. "
                        + "공식 안내: https://www.bokjiro.go.kr/ssis-tbu/twataa/wlfareInfo/moveTWAT52011M.do?wlfareInfoId=WLF00005442&wlfareInfoReldBztpCd=01",
                "긴급돌봄 대표번호 1522-0365");
    }

    private static SupportProgramCreateRequest disasterInsurance() {
        return program(
                "풍수해·지진재해보험",
                IncomeBracket.HIGH,
                "풍수해·지진에 대비하도록 주택·온실·소상공인 상가·공장 보험료를 지원하는 정책보험입니다. 현금성 지원금이 아닌 보험료 지원 제도입니다.",
                "직접 주거용 단독·공동주택 및 세입자 동산, 농·임업용 온실, 소상공인 상가·공장 대상",
                "대상 시설물별 보험 상품에 가입합니다. 주택 보험료는 일반 55% 이상, 한부모·차상위 77.5% 이상, 기초생활수급자 86.5% 이상, "
                        + "재해취약지역 저소득층은 최대 100% 지원됩니다. 시·군·구 재난관리부서·행정복지센터의 단체가입도 가능합니다. "
                        + "공식 안내: https://www.mois.go.kr/frt/sub/a06/b11/insuranceProducts/screen.do",
                "풍수해·지진재해보험 참여 보험사 / 거주지 시·군·구 재난관리부서");
    }

    private static SupportProgramCreateRequest catastrophicMedicalExpense() {
        return program(
                "재난적의료비 지원",
                IncomeBracket.MIDDLE,
                "질병·부상 등으로 부담 능력을 넘는 의료비가 발생한 가구에 의료비 일부를 지원하는 제도입니다.",
                "국내 거주 국민 중 질환·소득·재산·의료비 부담 기준을 모두 충족한 사람",
                "기초생활수급자·차상위 또는 기준중위소득 100% 이하가 기본 대상이며, 100~200%는 개별심사 대상입니다. "
                        + "재산과표와 의료비 부담 기준을 충족해야 하며 국민건강보험공단 지사에 신청합니다. "
                        + "공식 안내: https://www.nhis.or.kr/static/html/wbda/h/wbdah0101.html",
                "국민건강보험공단 1577-1000 / 가까운 공단 지사");
    }

    private static SupportProgramCreateRequest program(
            String name,
            IncomeBracket maxIncomeBracket,
            String description,
            String eligibleTarget,
            String applicationConditions,
            String contact) {
        return new SupportProgramCreateRequest(
                name,
                ALL_REGIONS,
                0,
                130,
                maxIncomeBracket,
                description,
                eligibleTarget,
                applicationConditions,
                contact,
                GenderRequirement.ANY,
                false,
                0);
    }
}
