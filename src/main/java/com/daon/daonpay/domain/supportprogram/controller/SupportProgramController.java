package com.daon.daonpay.domain.supportprogram.controller;
import com.daon.daonpay.domain.supportprogram.dto.response.*; import com.daon.daonpay.domain.supportprogram.service.*; import com.daon.daonpay.global.jwt.AuthUser; import jakarta.validation.constraints.*; import java.util.*; import lombok.*; import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/support-programs") @RequiredArgsConstructor public class SupportProgramController{private final SupportProgramService service;
 @GetMapping public List<SupportProgramResponse> search(@RequestParam(required=false) String region,@RequestParam(required=false) String keyword){return service.search(region,keyword);}
 @GetMapping("/recommendations/me") public List<SupportProgramResponse> recommend(@AuthenticationPrincipal AuthUser user){return service.recommend(user.userId());}
 @GetMapping("/{id}") public SupportProgramResponse get(@PathVariable @Positive Long id){return service.get(id);}}
