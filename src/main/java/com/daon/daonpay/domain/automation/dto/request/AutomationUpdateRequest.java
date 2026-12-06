package com.daon.daonpay.domain.automation.dto.request;
import jakarta.validation.constraints.*; import java.util.List;
public record AutomationUpdateRequest(Boolean enabled, List<@NotBlank @Size(max=50) String> regions,
                                     Boolean autoApply, @Positive Long amountPerPerson,
                                     @Pattern(regexp="MEDIUM|HIGH") String minRiskLevel) { }
