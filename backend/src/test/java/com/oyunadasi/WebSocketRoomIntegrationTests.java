package com.oyunadasi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oyunadasi.dto.RoomEvent;
import com.oyunadasi.entity.GameType;
import com.oyunadasi.repository.GameTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WebSocketRoomIntegrationTests {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GameTypeRepository gameTypeRepository;

    @BeforeEach
    void setupGame() {
        if (gameTypeRepository.findByCode("XOX_ARENA").isEmpty()) {
            GameType xox = new GameType();
            xox.setCode("XOX_ARENA");
            xox.setName("XOX Arena");
            xox.setDescription("İki kişilik strateji oyunu.");
            xox.setCategory("Strateji");
            xox.setMinPlayers(2);
            xox.setMaxPlayers(2);
            xox.setThemeColor("#9B7BFF");
            xox.setActive(true);
            gameTypeRepository.save(xox);
        }
    }

    @Test
    void unauthenticatedStompConnectIsRejected() {
        WebSocketStompClient stompClient = createStompClient();
        String url = "ws://localhost:" + port + "/ws-native";

        assertThatThrownBy(() ->
                stompClient.connectAsync(url, new WebSocketHttpHeaders(), new StompHeaders(), new StompSessionHandlerAdapter() {})
                        .get(5, TimeUnit.SECONDS)
        ).isInstanceOf(Exception.class);
    }

    @Test
    void realTimeChatDisconnectAndReconnectEventsAreBroadcast() throws Exception {
        String hostToken = createGuestToken("WsHost", "palm-turtle");
        String guestToken = createGuestToken("WsGuest", "coral-fox");

        String roomCode = createRoom(hostToken);
        joinRoom(guestToken, roomCode);

        WebSocketStompClient hostClient = createStompClient();
        WebSocketStompClient guestClient = createStompClient();

        BlockingQueue<RoomEvent> hostEvents = new LinkedBlockingQueue<>();

        StompSession hostSession = connectWithToken(hostClient, hostToken);
        hostSession.subscribe("/topic/rooms/" + roomCode, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return RoomEvent.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                if (payload instanceof RoomEvent event) {
                    hostEvents.add(event);
                }
            }
        });

        StompSession guestSession = connectWithToken(guestClient, guestToken);
        guestSession.subscribe("/topic/rooms/" + roomCode, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return RoomEvent.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {}
        });

        // Misafir lobi mesajı gönderdiğinde host canlı olarak almalı
        guestSession.send("/app/rooms/" + roomCode + "/chat", Map.of("text", "Selam Ada!"));
        RoomEvent chatEvent = pollUntilType(hostEvents, "LOBBY_CHAT", 5);
        assertThat(chatEvent).isNotNull();
        assertThat(chatEvent.message()).isEqualTo("Selam Ada!");

        // Misafir bağlantısı koptuğunda PLAYER_DISCONNECTED yayını gelmeli
        guestSession.disconnect();
        RoomEvent disconnectEvent = pollUntilType(hostEvents, "PLAYER_DISCONNECTED", 5);
        assertThat(disconnectEvent).isNotNull();
        assertThat(disconnectEvent.room().players().get(1).connected()).isFalse();

        // Misafir tekrar bağlanıp odaya abone olduğunda PLAYER_RECONNECTED yayını gelmeli
        StompSession reconnectedSession = connectWithToken(guestClient, guestToken);
        reconnectedSession.subscribe("/topic/rooms/" + roomCode, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return RoomEvent.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {}
        });

        RoomEvent reconnectEvent = pollUntilType(hostEvents, "PLAYER_RECONNECTED", 5);
        assertThat(reconnectEvent).isNotNull();
        assertThat(reconnectEvent.room().players().get(1).connected()).isTrue();

        reconnectedSession.disconnect();
        hostSession.disconnect();
    }

    private RoomEvent pollUntilType(BlockingQueue<RoomEvent> queue, String expectedType, int timeoutSeconds)
            throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutSeconds * 1000L;
        while (System.currentTimeMillis() < deadline) {
            RoomEvent event = queue.poll(500, TimeUnit.MILLISECONDS);
            if (event != null && expectedType.equals(event.type())) {
                return event;
            }
        }
        return null;
    }

    private WebSocketStompClient createStompClient() {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper);
        client.setMessageConverter(converter);
        return client;
    }

    private StompSession connectWithToken(WebSocketStompClient client, String token) throws Exception {
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        String url = "ws://localhost:" + port + "/ws-native";
        return client.connectAsync(url, new WebSocketHttpHeaders(), connectHeaders, new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);
    }

    private String createGuestToken(String username, String avatarId) throws Exception {
        ResponseEntity<String> res = restTemplate.postForEntity(
                "/api/auth/guest",
                Map.of("username", username, "avatarId", avatarId),
                String.class
        );
        return objectMapper.readTree(res.getBody()).get("token").asText();
    }

    private String createRoom(String token) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/rooms",
                HttpMethod.POST,
                new HttpEntity<>(Map.of("gameCode", "XOX_ARENA"), headers),
                String.class
        );
        return objectMapper.readTree(res.getBody()).get("roomCode").asText();
    }

    private void joinRoom(String token, String roomCode) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        restTemplate.exchange(
                "/api/rooms/" + roomCode + "/join",
                HttpMethod.POST,
                new HttpEntity<>(headers),
                String.class
        );
    }
}
