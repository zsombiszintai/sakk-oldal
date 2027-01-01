package com.sakkoldal.backend.client;

import com.sakkoldal.backend.model.dto.MoveResult;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ChessRules {
    private final RestClient client;

    ChessRules(@Value("${RULES_URL}") String url) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1000);
        factory.setReadTimeout(2000);
        client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    public MoveResult evaluate(String fen, String from, String to, String promotion) {
        return client.post().uri("").body(Map.of("fen",fen,"from",from,"to",to,"promotion",promotion))
                .retrieve().body(MoveResult.class);
    }
}
