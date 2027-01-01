package com.sakkoldal.backend.model.dto;

import java.util.List;
import java.util.Map;

public record PlayerStatistics(Double whiteWinRate, Double blackWinRate, int longestWinStreak,
        Integer peakRating, Map<String,List<Integer>> history) {}
