package com.project.base_v1.dto.response.operation;

import java.util.UUID;

public record RequestTypeResponse(UUID id, String code, String name, String description) {}
