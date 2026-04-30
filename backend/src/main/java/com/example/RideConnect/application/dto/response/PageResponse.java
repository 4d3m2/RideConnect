package com.example.RideConnect.application.dto.response;

import java.util.List;

public record PageResponse<T>(
    List<T> content, // The actual data
    int page, // Current page (0-indexed)
    int size, // Page size requested
    long totalElements, // Total records in DB
    int totalPages, // Total pages available
    boolean last // Is this the last page?
    ) {}
