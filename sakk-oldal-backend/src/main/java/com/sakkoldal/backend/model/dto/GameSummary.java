package com.sakkoldal.backend.model.dto;

import java.time.OffsetDateTime;

public record GameSummary(long id, OffsetDateTime finishedAt, String opponent, boolean white,
        long initialTimeMs, long incrementMs, String outcome, boolean favorite) {}
