package com.hireflow.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;

public final class CommonDtos {

    private CommonDtos() { }

    public record UserRef(Long id, String fullName) { }

    public record StageRef(String code, String name, String color) { }

    public record PersonRef(Long id, String fullName, String email) { }

    public record JobRef(Long id, String title, String department) { }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <T> PageResponse<T> of(Page<T> p) {
            return new PageResponse<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
        }
    }

    public record ErrorResponse(Instant timestamp, int status, String error, String message, String path,
                                Map<String, String> fieldErrors) { }
}
