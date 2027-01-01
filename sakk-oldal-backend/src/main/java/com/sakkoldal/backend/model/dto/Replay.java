package com.sakkoldal.backend.model.dto;

import com.sakkoldal.backend.model.enums.GameResult;
import com.sakkoldal.backend.model.enums.TerminationReason;
import java.util.List;

public record Replay(long id, String white, String black, String initialFen,
        GameResult result, TerminationReason reason, List<ReplayMove> moves) {}
