package com.sakkoldal.backend.model.dto;

import java.util.List;

public record GamePage(List<GameSummary> content, long totalElements, int page, int size) {}
