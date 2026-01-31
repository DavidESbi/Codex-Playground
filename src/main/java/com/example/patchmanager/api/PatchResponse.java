package com.example.patchmanager.api;

import java.time.Instant;

public record PatchResponse(Long id, String name, String description, Instant createdAt) {}
