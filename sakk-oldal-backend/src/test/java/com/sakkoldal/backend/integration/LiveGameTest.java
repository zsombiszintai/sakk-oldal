package com.sakkoldal.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.ActiveProfiles;

import java.net.*;
import java.net.http.*;
import java.io.File;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "RULES_URL=http://127.0.0.1:39122/api/rules")
@ActiveProfiles("test")
@EnabledIfSystemProperty(named="liveGame", matches="true")
class LiveGameTest {
    @LocalServerPort int port;
    @MockBean JwtDecoder decoder;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate db;
    final HttpClient client = HttpClient.newHttpClient();
    final URI endpoint = URI.create("http://127.0.0.1:39122/game");

    JsonNode social(String user, String method, String path, int status, String... body) throws Exception {
        var request = HttpRequest.newBuilder(endpoint.resolve("/" + path))
                .header("Authorization", "Bearer " + user)
                .header("Content-Type", "application/json")
                .method(method, body.length == 0 ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body[0])).build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), response.body());
        return status == 200 ? mapper.readTree(response.body()) : null;
    }

    JsonNode profile(String user) throws Exception {
        var request = HttpRequest.newBuilder(endpoint.resolve("/profile"))
                .header("Authorization", "Bearer " + user).GET().build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), response.body());
        return mapper.readTree(response.body());
    }

    JsonNode send(String user, String action, String fields) throws Exception {
        String body = "{\"control\":\"1+2\",\"action\":\"" + action + "\"" + fields + "}";
        var request = HttpRequest.newBuilder(endpoint).header("Authorization","Bearer " + user)
                .header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
        var response = client.send(request,HttpResponse.BodyHandlers.ofString());
        assertEquals(200,response.statusCode(),response.body());
        return mapper.readTree(response.body());
    }

    @Test
    void twoPlayersThroughNodeAndSpring() throws Exception {
        when(decoder.decode(anyString())).thenAnswer(call -> {
            String name = call.getArgument(0);
            return Jwt.withTokenValue(name).header("alg","RS256").subject(name)
                    .claim("azp","sakk-frontend").claim("typ","Bearer").claim("preferred_username",name).build();
        });
        var builder = new ProcessBuilder("node","build").directory(new File("../sakk-oldal-frontend")).inheritIO();
        builder.environment().put("PORT","39122");
        builder.environment().put("HOST","127.0.0.1");
        builder.environment().put("BACKEND_URL","http://127.0.0.1:"+port);
        Process node = builder.start();
        try {
            for (int i=0; i<100 && node.isAlive(); i++) {
                try (var socket = new Socket("127.0.0.1",39122)) { break; }
                catch (java.io.IOException e) { Thread.sleep(100); }
            }
            assertTrue(node.isAlive());
            for (String page : java.util.List.of("/profile", "/game", "/friends")) {
                var navigation = HttpRequest.newBuilder(endpoint.resolve(page)).header("Accept", "text/html").GET().build();
                var html = client.send(navigation, HttpResponse.BodyHandlers.discarding());
                assertEquals(200, html.statusCode(), page);
                assertTrue(html.headers().firstValue("content-type").orElseThrow().startsWith("text/html"));
            }
            assertEquals(1200,profile("alice").at("/ratings/BLITZ").asInt());
            profile("bob");
            assertEquals(1200, social("alice","GET","profile/player/bob",200).at("/ratings/BLITZ").asInt());
            social("alice","GET","profile/player/unknown",404);
            social("alice","POST","friends/requests/alice",400);
            social("alice","POST","friends/requests/bob",204);
            social("alice","POST","friends/requests/bob",409);
            social("bob","POST","friends/requests/alice",409);
            assertTrue(social("alice","GET","friends",200).isEmpty());
            var incoming = social("bob","GET","friends/requests",200).get(0);
            assertEquals("alice",incoming.get("sender").asText());
            String request = "friends/requests/" + incoming.get("id").asLong();
            social("alice","PUT",request,404,"true");
            social("bob","PUT",request,204,"true");
            social("bob","PUT",request,404,"false");
            assertEquals("bob", social("alice","GET","friends",200).get(0).asText());
            assertEquals("alice", social("bob","GET","friends",200).get(0).asText());
            social("alice","DELETE","friends/remove/bob",204);
            assertTrue(social("alice","GET","friends",200).isEmpty());
            String code = send("alice","host","").get("code").asText();
            assertTrue(send("bob","find","").get("waiting").asBoolean());
            send("bob","cancel","");
            var game = send("bob","join",",\"code\":\""+code+"\"").get("game");
            assertEquals("alice",game.get("opponent").asText());
            String w = game.get("color").asText().equals("w") ? "bob" : "alice";
            String b = w.equals("bob") ? "alice" : "bob";
            String id = ",\"id\":\"" + game.get("id").asText() + "\"";
            String move = id + ",\"promotion\":\"q\",\"ply\":%d,\"from\":\"%s\",\"to\":\"%s\"";
            assertFalse(send(b,"move",move.formatted(0,"e7","e5")).get("error").asText().isEmpty());
            assertFalse(send(w,"move",move.formatted(0,"e2","e5")).get("error").asText().isEmpty());
            var pool = Executors.newFixedThreadPool(2);
            try {
                Callable<JsonNode> first = () -> send(w,"move",move.formatted(0,"f2","f3"));
                var results = pool.invokeAll(java.util.List.of(first,first));
                assertNotEquals(results.get(0).get().get("error"),results.get(1).get().get("error"));
            } finally { pool.shutdownNow(); }
            send(b,"move",move.formatted(1,"e7","e5"));
            send(w,"move",move.formatted(2,"g2","g4"));
            send(b,"move",move.formatted(3,"d8","h4"));
            var end = send(w,"state","").get("game");
            assertTrue(end.get("result").asText().contains("matt"),end.toString());
            assertEquals(4,end.get("moves").size());
            var gameId = end.get("id").asLong();
            var list = social(b,"GET","profile/games?result=win&control=1%2B2&page=0&size=1",200);
            assertEquals(gameId,list.at("/content/0/id").asLong());
            assertEquals(4,social(b,"GET","profile/games/"+gameId,200).get("moves").size());
            social(b,"POST","profile/favourites/"+gameId,204);
            assertEquals(1,social(b,"GET","profile/favourites",200).get("totalElements").asInt());
            social(b,"DELETE","profile/favourites/"+gameId,204);
            String notes = "profile/notes?gameId="+gameId;
            social(b,"POST",notes,204,"{\"body\":\"matt\",\"ply\":4}");
            var note = "profile/notes/"+social(b,"GET",notes,200).at("/0/id").asLong();
            social(w,"DELETE",note,404);
            social(b,"PUT",note,204,"{\"body\":\"vezérmatt\"}");
            social(b,"DELETE",note,204);
            assertEquals(1,social(b,"GET","profile/statistics",200).get("longestWinStreak").asInt());
            assertEquals("d8h4",end.get("lastMove").asText());
            assertEquals(1200,profile(w).at("/ratings/BULLET").asInt());
            send(w,"leave",id);
            assertEquals(end.get("result"),send(b,"state","").at("/game/result"));
            send(b,"leave",id);
            assertTrue(send(w,"find","").get("waiting").asBoolean());
            var next = send(b,"find","").get("game");
            db.update("update games set turn_started_at = ? where id = ?",
                    java.time.Instant.now().minusSeconds(65),next.get("id").asLong());
            assertTrue(send(w,"state","").at("/game/result").asText().contains("idővel"));
            send(b,"state","");
            var profile = profile(w);
            int delta = next.get("color").asText().equals("w") ? 16 : -16;
            assertEquals(1200+delta,profile.at("/ratings/BULLET").asInt());
            assertEquals(1200-delta,profile(b).at("/ratings/BULLET").asInt());
            assertEquals(delta,profile.at("/recent/0/delta").asInt());
            assertEquals(1200,profile.at("/recent/0/opponentRating").asInt());
            assertEquals(2,profile.get("recent").size());
            assertEquals(delta > 0 ? 1 : 2,profile.at("/totals/loss").asInt());
        } finally {
            node.destroyForcibly().waitFor();
        }
    }
}
