package com.healthcare.cpx.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record VerifyRequest(@NotNull LocalDate dateOfBirth, @NotBlank String otp) {}