package com.sakkoldal.backend.model.dto;

public record ReplayMove(int ply, String san, String uci, String fenAfter,
        long whiteRemainingMs, long blackRemainingMs) {}
