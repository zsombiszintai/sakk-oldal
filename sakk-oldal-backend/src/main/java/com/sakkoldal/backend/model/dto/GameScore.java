package com.sakkoldal.backend.model.dto;

public record GameScore(boolean white, String outcome, String category, Integer ratingBefore, Integer ratingAfter) {}
