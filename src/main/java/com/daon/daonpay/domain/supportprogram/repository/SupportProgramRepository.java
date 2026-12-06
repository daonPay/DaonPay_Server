package com.daon.daonpay.domain.supportprogram.repository;

import com.daon.daonpay.domain.supportprogram.entity.SupportProgram;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupportProgramRepository extends JpaRepository<SupportProgram, Long> {

    List<SupportProgram> findByActiveTrue();

    boolean existsByName(String name);
}
