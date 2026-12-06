package com.daon.daonpay.domain.supportfund.repository;

import com.daon.daonpay.domain.supportfund.entity.SupportFund;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SupportFundRepository extends JpaRepository<SupportFund, Long> {

    Optional<SupportFund> findByUserId(Long userId);

    /** 사용 기한이 특정 날짜이고 잔액이 남아 있는 지갑만 만료 안내 대상으로 조회한다. */
    List<SupportFund> findByExpiresAtAndBalanceGreaterThan(LocalDate expiresAt, long balance);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select fund from SupportFund fund where fund.userId = :userId")
    Optional<SupportFund> findByUserIdForUpdate(@Param("userId") Long userId);
}
