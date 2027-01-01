package com.sakkoldal.backend.service;

import com.sakkoldal.backend.model.dto.PlayerStatistics;
import com.sakkoldal.backend.repository.StatisticsRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StatisticsService {
    private final StatisticsRepository repository;

    private Double percent(int wins, int games) {
        return games == 0 ? null : Math.round(1000.0*wins/games)/10.0;
    }

    public PlayerStatistics stats(String subject) {
        int white = 0, black = 0, whiteWins = 0, blackWins = 0, streak = 0, longest = 0;
        var history = new HashMap<String,List<Integer>>();
        for (var score : repository.scores(subject)) {
            boolean won = "win".equals(score.outcome());
            if (score.white()) {
                white++;
                if (won) whiteWins++;
            } else {
                black++;
                if (won) blackWins++;
            }
            streak = won ? streak+1 : 0;
            longest = Math.max(longest,streak);
            if (score.ratingAfter() != null && score.category() != null) {
                var points = history.computeIfAbsent(score.category(), key -> new ArrayList<>());
                if (points.isEmpty()) points.add(score.ratingBefore());
                points.add(score.ratingAfter());
            }
        }
        var peak = history.values().stream().flatMap(List::stream).max(Integer::compare).orElse(null);
        return new PlayerStatistics(percent(whiteWins,white),percent(blackWins,black),longest,peak,history);
    }
}
