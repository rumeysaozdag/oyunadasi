package com.oyunadasi.game;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GameSessionState {

    private String roomCode;
    private String gameCode;
    private Long matchId;
    private String phase; // ACTIVE, ROUND_END, FINISHED
    private int round;
    private int maxRounds;
    private Long turnUserId;
    private Long winnerUserId;
    private boolean draw;
    private long roundStartedAtEpochMs;
    private int roundDurationSeconds;
    private boolean statsPersisted;
    private List<Long> playerOrder = new ArrayList<>();
    private Map<Long, Integer> scores = new LinkedHashMap<>();
    private Map<String, Object> stateData = new LinkedHashMap<>();

    public GameSessionState() {}

    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }
    public String getGameCode() { return gameCode; }
    public void setGameCode(String gameCode) { this.gameCode = gameCode; }
    public Long getMatchId() { return matchId; }
    public void setMatchId(Long matchId) { this.matchId = matchId; }
    public String getPhase() { return phase; }
    public void setPhase(String phase) { this.phase = phase; }
    public int getRound() { return round; }
    public void setRound(int round) { this.round = round; }
    public int getMaxRounds() { return maxRounds; }
    public void setMaxRounds(int maxRounds) { this.maxRounds = maxRounds; }
    public Long getTurnUserId() { return turnUserId; }
    public void setTurnUserId(Long turnUserId) { this.turnUserId = turnUserId; }
    public Long getWinnerUserId() { return winnerUserId; }
    public void setWinnerUserId(Long winnerUserId) { this.winnerUserId = winnerUserId; }
    public boolean isDraw() { return draw; }
    public void setDraw(boolean draw) { this.draw = draw; }
    public long getRoundStartedAtEpochMs() { return roundStartedAtEpochMs; }
    public void setRoundStartedAtEpochMs(long roundStartedAtEpochMs) { this.roundStartedAtEpochMs = roundStartedAtEpochMs; }
    public int getRoundDurationSeconds() { return roundDurationSeconds; }
    public void setRoundDurationSeconds(int roundDurationSeconds) { this.roundDurationSeconds = roundDurationSeconds; }
    public boolean isStatsPersisted() { return statsPersisted; }
    public void setStatsPersisted(boolean statsPersisted) { this.statsPersisted = statsPersisted; }
    public List<Long> getPlayerOrder() { return playerOrder; }
    public void setPlayerOrder(List<Long> playerOrder) { this.playerOrder = playerOrder; }
    public Map<Long, Integer> getScores() { return scores; }
    public void setScores(Map<Long, Integer> scores) { this.scores = scores; }
    public Map<String, Object> getStateData() { return stateData; }
    public void setStateData(Map<String, Object> stateData) { this.stateData = stateData; }
}
