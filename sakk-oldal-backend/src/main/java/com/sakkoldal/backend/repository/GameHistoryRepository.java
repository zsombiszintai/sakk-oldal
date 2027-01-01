package com.sakkoldal.backend.repository;

import com.sakkoldal.backend.model.dto.GameFilter;
import com.sakkoldal.backend.model.dto.GamePage;
import com.sakkoldal.backend.model.dto.GameSummary;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class GameHistoryRepository {
    private final JdbcClient db;

    private static final String SOURCE = """
        from games g
        join users me on me.keycloak_sub = :subject
        join users rival on rival.id = case when g.white_user_id = me.id
            then g.black_user_id else g.white_user_id end
        left join favorites f on f.user_id = me.id and f.game_id = g.id
        where g.status = 'FINISHED' and me.id in (g.white_user_id, g.black_user_id)
        """;
    private static final String RESULT = """
        case when g.result = 'DRAW' then 'draw'
             when (g.result = 'WHITE_WIN') = (me.id = g.white_user_id) then 'win'
             else 'loss' end
        """;

    public GamePage list(String subject, GameFilter filter, boolean favorites, int page, int size) {
        var params = new HashMap<String,Object>();
        params.put("subject", subject);
        String sql = SOURCE;
        if (favorites) sql += " and f.game_id is not null";
        if (filter.opponent() != null) {
            sql += " and lower(rival.username) like lower(:name) escape '!'";
            String name = filter.opponent().strip().replace("!", "!!").replace("%", "!%").replace("_", "!_");
            params.put("name", "%" + name + "%");
        }
        if (filter.result() != null) {
            sql += " and " + RESULT + " = :result";
            params.put("result", filter.result());
        }
        if (filter.control() != null) {
            var parts = filter.control().split("[+]");
            sql += " and g.initial_time_ms = :base and g.increment_ms = :bonus";
            params.put("base", Long.parseLong(parts[0])*60000);
            params.put("bonus", Long.parseLong(parts[1])*1000);
        }
        var zone = ZoneId.of("Europe/Budapest");
        if (filter.from() != null) {
            sql += " and g.finished_at >= :start";
            params.put("start", filter.from().atStartOfDay(zone).toOffsetDateTime());
        }
        if (filter.to() != null) {
            sql += " and g.finished_at < :stop";
            params.put("stop", filter.to().plusDays(1).atStartOfDay(zone).toOffsetDateTime());
        }
        long count = db.sql("select count(*) " + sql).params(params).query(Long.class).single();
        var rows = db.sql("""
            select g.id, g.finished_at, rival.username as opponent, me.id = g.white_user_id as white,
                   g.initial_time_ms, g.increment_ms, f.game_id is not null as favorite,
            """ + RESULT + " as outcome " + sql + " order by g.finished_at desc, g.id desc limit :size offset :offset")
            .params(params).param("size",size).param("offset",(long)page*size).query(GameSummary.class).list();
        return new GamePage(rows,count,page,size);
    }

    public Optional<Long> owner(String subject, long game) {
        return db.sql("select me.id " + SOURCE + " and g.id = :game")
                .param("subject",subject).param("game",game).query(Long.class).optional();
    }
}
