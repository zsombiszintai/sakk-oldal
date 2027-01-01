package com.sakkoldal.backend.model.dto;

import com.sakkoldal.backend.model.enums.RatingCategory;

public record Ratings(int w, int b, RatingCategory category) {}
