package com.project.base_v1.dto.request.operation;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
public record CreateReturnRequest(@NotNull LocalDate requestedReturnDate, @Size(max=2000) String reason) {}
