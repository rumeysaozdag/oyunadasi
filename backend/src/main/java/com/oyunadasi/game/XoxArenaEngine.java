package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class XoxArenaEngine implements GameEngine {

    private static final int[][] WIN_LINES = {
            {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
            {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
            {0, 4, 8}, {2, 4, 6}
    };

    @Override
    public String gameCode() {
        return "XOX_ARENA";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        if (room.getPlayers().size() != 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "XOX Arena tam olarak 2 oyuncu gerektirir.");
        }
        GameSessionState session = GameEngineSupport.baseSession(room, matchId, 1, 0);

        List<String> board = new ArrayList<>(Collections.nCopies(9, ""));
        Map<String, String> symbols = new LinkedHashMap<>();
        symbols.put(String.valueOf(session.getPlayerOrder().get(0)), "X");
        symbols.put(String.valueOf(session.getPlayerOrder().get(1)), "O");

        session.getStateData().put("board", board);
        session.getStateData().put("symbols", symbols);
        session.getStateData().put("winningLine", List.of());
        return session;
    }

    @Override
    public GameSessionState handleAction(
            GameSessionState session,
            Long userId,
            String actionType,
            Map<String, Object> payload
    ) {
        if (!"ACTIVE".equals(session.getPhase())) {
            throw new ApiException(HttpStatus.CONFLICT, "Oyun zaten sona erdi.");
        }
        if (!"PLACE_MARK".equalsIgnoreCase(actionType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz XOX hamlesi.");
        }
        if (!userId.equals(session.getTurnUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Hamle sırası sizde değil.");
        }

        int index = GameEngineSupport.asInt(payload != null ? payload.get("index") : null, -1);
        if (index < 0 || index > 8) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz hücre konumu.");
        }

        List<String> board = GameEngineSupport.asStringList(session.getStateData().get("board"));
        if (!board.get(index).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu hücre zaten dolu.");
        }

        @SuppressWarnings("unchecked")
        Map<String, String> symbols = (Map<String, String>) session.getStateData().get("symbols");
        String symbol = symbols.get(String.valueOf(userId));
        board.set(index, symbol);
        session.getStateData().put("board", board);

        int[] winningLine = findWinningLine(board, symbol);
        if (winningLine != null) {
            session.setPhase("FINISHED");
            session.setWinnerUserId(userId);
            session.setDraw(false);
            session.setTurnUserId(null);
            GameEngineSupport.addScore(session, userId, 100);
            session.getStateData().put("winningLine", Arrays.stream(winningLine).boxed().toList());
            return session;
        }

        boolean boardFull = board.stream().noneMatch(String::isEmpty);
        if (boardFull) {
            session.setPhase("FINISHED");
            session.setWinnerUserId(null);
            session.setDraw(true);
            session.setTurnUserId(null);
            for (Long playerId : session.getPlayerOrder()) {
                GameEngineSupport.addScore(session, playerId, 40);
            }
            return session;
        }

        Long nextTurn = session.getPlayerOrder().stream()
                .filter(id -> !id.equals(userId))
                .findFirst()
                .orElse(userId);
        session.setTurnUserId(nextTurn);
        return session;
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("board", session.getStateData().get("board"));
        view.put("symbols", session.getStateData().get("symbols"));
        view.put("winningLine", session.getStateData().get("winningLine"));
        return view;
    }

    private int[] findWinningLine(List<String> board, String symbol) {
        for (int[] line : WIN_LINES) {
            if (symbol.equals(board.get(line[0]))
                    && symbol.equals(board.get(line[1]))
                    && symbol.equals(board.get(line[2]))) {
                return line;
            }
        }
        return null;
    }
}
