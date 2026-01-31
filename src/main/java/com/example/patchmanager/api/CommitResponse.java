package com.example.patchmanager.api;

import java.time.Instant;

public record CommitResponse(
    Long id,
    String commitNumber,
    String author,
    String description,
    Long patchId,
    Instant createdAt
) {}
