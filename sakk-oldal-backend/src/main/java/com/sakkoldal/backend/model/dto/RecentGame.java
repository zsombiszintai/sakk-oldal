package com.sakkoldal.backend.model.dto;

public record RecentGame(Long id, String date, String opponent, boolean white, String control,
        String outcome, Integer delta, Integer opponentRating) {}
