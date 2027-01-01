package com.sakkoldal.backend.repository;

import com.sakkoldal.backend.model.dto.GameScore;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class StatisticsRepository {
    private final JdbcClient db;

    private static final String RESULT = """
        case when g.result = 'DRAW' then 'draw'
             when (g.result = 'WHITE_WIN') = (me.id = g.white_user_id) then 'win'
             else 'loss' end
        """;

    public List<GameScore> scores(String subject) {
        return db.sql("select me.id = g.white_user_id as white, " + RESULT + """
            as outcome, g.rating_category as category, r.rating_before, r.rating_after
            from games g join users me on me.keycloak_sub = :subject
            left join game_rating_changes r on r.game_id = g.id and r.user_id = me.id
            where g.status = 'FINISHED' and me.id in (g.white_user_id, g.black_user_id)
            order by g.finished_at, g.id
            """).param("subject", subject).query(GameScore.class).list();
    }
}
