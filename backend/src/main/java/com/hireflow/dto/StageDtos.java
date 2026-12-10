package com.hireflow.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class StageDtos {

    private StageDtos() { }

    public record StageResponse(Integer id, String code, String name, int displayOrder, String color, boolean active) { }

    public record StageUpdateRequest(
            @NotBlank @Size(max = 60) String name,
            @NotBlank @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "must be a #RRGGBB colour") String color,
            @NotNull @Min(1) Integer displayOrder,
            @NotNull Boolean active) { }
}
