package ru.ifmo.is.backend.websocket;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.servlet.http.HttpSession;
import jakarta.websocket.*;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpoint;
import jakarta.websocket.server.ServerEndpointConfig;
import ru.ifmo.is.backend.security.SessionAuthFilter;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

@ServerEndpoint(value = "/ws/movies", configurator = MovieWebSocketServer.HttpSessionConfigurator.class)
@ApplicationScoped
public class MovieWebSocketServer {
    private static final Logger log = Logger.getLogger(MovieWebSocketServer.class.getName());
    private static final Set<Session> sessions = ConcurrentHashMap.newKeySet();

    public static class HttpSessionConfigurator extends ServerEndpointConfig.Configurator {
        @Override
        public void modifyHandshake(ServerEndpointConfig config, HandshakeRequest request, HandshakeResponse response) {
            if (request.getHttpSession() instanceof HttpSession session) {
                config.getUserProperties().put(HttpSession.class.getName(), session);
            }
        }
    }

    @OnOpen
    public void onOpen(Session session, EndpointConfig config) {
        Object httpSession = config.getUserProperties().get(HttpSession.class.getName());
        if (httpSession != null) {
            session.getUserProperties().put(HttpSession.class.getName(), httpSession);
        }
        if (!authenticated(session)) {
            closeExpired(session);
            return;
        }
        sessions.add(session);
        log.info("WebSocket connection opened: " + session.getId());
    }

    @OnClose
    public void onClose(Session session) {
        sessions.remove(session);
        log.info("WebSocket connection closed: " + session.getId());
    }

    @OnError
    public void onError(Session session, Throwable throwable) {
        if (session != null) {
            sessions.remove(session);
        }
        log.info("WebSocket error: " + throwable.getMessage());
    }

    public static void broadcast(String message) {
        for (Session session : sessions) {
            if (!session.isOpen()) {
                sessions.remove(session);
                continue;
            }
            if (!authenticated(session)) {
                closeExpired(session);
                continue;
            }
            try {
                session.getAsyncRemote().sendText(message, result -> {
                    if (!result.isOK()) {
                        log.info("Failed to send WebSocket message to session " + session.getId());
                        sessions.remove(session);
                    }
                });
            } catch (IllegalStateException closed) {
                sessions.remove(session);
            }
        }
    }

    private static boolean authenticated(Session socket) {
        return socket.getUserProperties().get(HttpSession.class.getName()) instanceof HttpSession session
                && SessionAuthFilter.identity(session) != null;
    }

    private static void closeExpired(Session session) {
        sessions.remove(session);
        try {
            session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Session expired"));
        } catch (IOException | IllegalStateException e) {
            log.fine("Failed to close expired WebSocket " + session.getId());
        }
    }
}
