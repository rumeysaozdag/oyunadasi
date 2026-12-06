package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class ConnectFourEngine implements GameEngine {

    public static final int ROWS = 6;
    public static final int COLS = 7;
    private static final int BOARD_SIZE = ROWS * COLS;
    private static final int WIN_SCORE = 120;
    private static final int DRAW_SCORE = 45;
    private static final int[][] DIRECTIONS = {
            {0, 1},   // yatay
            {1, 0},   // dikey
            {1, 1},   // çapraz (sağ-aşağı)
            {1, -1}   // çapraz (sol-aşağı)
    };

    @Override
    public String gameCode() {
        return "CONNECT_FOUR";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        if (room.getPlayers().size() != 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Dörtle Kazan tam olarak 2 oyuncu gerektirir.");
        }
        GameSessionState session = GameEngineSupport.baseSession(room, matchId, 1, 0);

        List<Integer> board = new ArrayList<>(Collections.nCopies(BOARD_SIZE, 0));
        Map<String, Integer> playerNumbers = new LinkedHashMap<>();
        playerNumbers.put(String.valueOf(session.getPlayerOrder().get(0)), 1);
        playerNumbers.put(String.valueOf(session.getPlayerOrder().get(1)), 2);

        session.getStateData().put("board", board);
        session.getStateData().put("rows", ROWS);
        session.getStateData().put("cols", COLS);
        session.getStateData().put("playerNumbers", playerNumbers);
        session.getStateData().put("winningCells", List.of());
        session.getStateData().put("lastMove", null);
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
        if (!"DROP_DISC".equalsIgnoreCase(actionType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz Dörtle Kazan hamlesi.");
        }
        if (!userId.equals(session.getTurnUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Hamle sırası sizde değil.");
        }

        int col = GameEngineSupport.asInt(payload != null ? payload.get("column") : null, -1);
        if (col < 0 || col >= COLS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz sütun konumu.");
        }

        List<Integer> board = GameEngineSupport.asIntList(session.getStateData().get("board"));
        if (board.size() != BOARD_SIZE) {
            board = new ArrayList<>(Collections.nCopies(BOARD_SIZE, 0));
        }

        int targetRow = -1;
        for (int row = ROWS - 1; row >= 0; row--) {
            if (board.get(row * COLS + col) == 0) {
                targetRow = row;
                break;
            }
        }
        if (targetRow == -1) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu sütun tamamen dolu.");
        }

        int disc = resolvePlayerNumber(session, userId);
        int index = targetRow * COLS + col;
        board.set(index, disc);
        session.getStateData().put("board", board);

        Map<String, Object> lastMove = new LinkedHashMap<>();
        lastMove.put("row", targetRow);
        lastMove.put("col", col);
        lastMove.put("index", index);
        session.getStateData().put("lastMove", lastMove);

        List<Integer> winningCells = findWinningCells(board, targetRow, col, disc);
        if (winningCells != null) {
            session.setPhase("FINISHED");
            session.setWinnerUserId(userId);
            session.setDraw(false);
            session.setTurnUserId(null);
            GameEngineSupport.addScore(session, userId, WIN_SCORE);
            session.getStateData().put("winningCells", winningCells);
            return session;
        }

        boolean boardFull = board.stream().noneMatch(cell -> cell == 0);
        if (boardFull) {
            session.setPhase("FINISHED");
            session.setWinnerUserId(null);
            session.setDraw(true);
            session.setTurnUserId(null);
            for (Long playerId : session.getPlayerOrder()) {
                GameEngineSupport.addScore(session, playerId, DRAW_SCORE);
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
        view.put("rows", session.getStateData().getOrDefault("rows", ROWS));
        view.put("cols", session.getStateData().getOrDefault("cols", COLS));
        view.put("playerNumbers", session.getStateData().get("playerNumbers"));
        view.put("winningCells", session.getStateData().getOrDefault("winningCells", List.of()));
        view.put("lastMove", session.getStateData().get("lastMove"));
        return view;
    }

    private int resolvePlayerNumber(GameSessionState session, Long userId) {
        Object raw = session.getStateData().get("playerNumbers");
        if (raw instanceof Map<?, ?> map) {
            int num = GameEngineSupport.asInt(map.get(String.valueOf(userId)), 0);
            if (num == 1 || num == 2) {
                return num;
            }
        }
        return session.getPlayerOrder().indexOf(userId) == 0 ? 1 : 2;
    }

    private List<Integer> findWinningCells(List<Integer> board, int row, int col, int disc) {
        for (int[] dir : DIRECTIONS) {
            int dr = dir[0];
            int dc = dir[1];

            List<Integer> backward = new ArrayList<>();
            int r = row - dr;
            int c = col - dc;
            while (inBounds(r, c) && board.get(r * COLS + c) == disc) {
                backward.add(r * COLS + c);
                r -= dr;
                c -= dc;
            }
            Collections.reverse(backward);

            List<Integer> line = new ArrayList<>(backward);
            int placedPos = line.size();
            line.add(row * COLS + col);

            r = row + dr;
            c = col + dc;
            while (inBounds(r, c) && board.get(r * COLS + c) == disc) {
                line.add(r * COLS + c);
                r += dr;
                c += dc;
            }

            if (line.size() >= 4) {
                int start = Math.max(0, Math.min(placedPos, line.size() - 4));
                return new ArrayList<>(line.subList(start, start + 4));
            }
        }
        return null;
    }

    private boolean inBounds(int row, int col) {
        return row >= 0 && row < ROWS && col >= 0 && col < COLS;
    }
}
