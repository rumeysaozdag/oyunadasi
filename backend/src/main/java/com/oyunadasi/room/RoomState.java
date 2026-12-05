package com.oyunadasi.room;

import java.util.ArrayList;
import java.util.List;

public class RoomState {

    private String roomCode;
    private String gameCode;
    private String gameName;
    private String category;
    private int minPlayers;
    private int maxPlayers;
    private Long hostUserId;
    private String status;
    private Long matchId;
    private long createdAtEpochMs;
    private List<RoomPlayerState> players = new ArrayList<>();

    public RoomState() {}

    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }
    public String getGameCode() { return gameCode; }
    public void setGameCode(String gameCode) { this.gameCode = gameCode; }
    public String getGameName() { return gameName; }
    public void setGameName(String gameName) { this.gameName = gameName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public int getMinPlayers() { return minPlayers; }
    public void setMinPlayers(int minPlayers) { this.minPlayers = minPlayers; }
    public int getMaxPlayers() { return maxPlayers; }
    public void setMaxPlayers(int maxPlayers) { this.maxPlayers = maxPlayers; }
    public Long getHostUserId() { return hostUserId; }
    public void setHostUserId(Long hostUserId) { this.hostUserId = hostUserId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getMatchId() { return matchId; }
    public void setMatchId(Long matchId) { this.matchId = matchId; }
    public long getCreatedAtEpochMs() { return createdAtEpochMs; }
    public void setCreatedAtEpochMs(long createdAtEpochMs) { this.createdAtEpochMs = createdAtEpochMs; }
    public List<RoomPlayerState> getPlayers() { return players; }
    public void setPlayers(List<RoomPlayerState> players) { this.players = players; }
}
