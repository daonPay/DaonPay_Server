package com.daon.daonpay.domain.areagrant.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AreaGrantReviewRequest(@NotNull Boolean approved, @Size(max = 500) String comment) { }
