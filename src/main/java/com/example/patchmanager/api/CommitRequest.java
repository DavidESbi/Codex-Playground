package com.example.patchmanager.api;

public record CommitRequest(
    String commitNumber,
    String author,
    String description,
    Long patchId,
    String patchName
) {}
