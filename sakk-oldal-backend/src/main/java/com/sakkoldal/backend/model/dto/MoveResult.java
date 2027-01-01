package com.sakkoldal.backend.model.dto;

import com.sakkoldal.backend.model.enums.TerminationReason;

public record MoveResult(boolean legal, String fen, String san, String uci, TerminationReason reason) {}
