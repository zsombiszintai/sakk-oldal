package com.sakkoldal.backend.client;

import com.sakkoldal.backend.model.enums.TerminationReason;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import java.util.Map;

@Component
public class ChessRules {
    public record Move(boolean legal, String fen, String san, String uci, TerminationReason reason) {}
    private final RestClient client;

    ChessRules(@Value("${RULES_URL:http://localhost:5173/api/rules}") String url) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1000);
        factory.setReadTimeout(2000);
        client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    public Move evaluate(String fen, String from, String to, String promotion) {
        return client.post().uri("").body(Map.of("fen",fen,"from",from,"to",to,"promotion",promotion))
                .retrieve().body(Move.class);
    }
}
