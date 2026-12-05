package com.oyunadasi.room;

public class RoomPlayerState {

    private Long userId;
    private String username;
    private String avatarId;
    private boolean guest;
    private boolean ready;
    private boolean connected;
    private long joinedAtEpochMs;

    public RoomPlayerState() {}

    public RoomPlayerState(
            Long userId,
            String username,
            String avatarId,
            boolean guest,
            boolean ready,
            boolean connected,
            long joinedAtEpochMs
    ) {
        this.userId = userId;
        this.username = username;
        this.avatarId = avatarId;
        this.guest = guest;
        this.ready = ready;
        this.connected = connected;
        this.joinedAtEpochMs = joinedAtEpochMs;
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getAvatarId() { return avatarId; }
    public void setAvatarId(String avatarId) { this.avatarId = avatarId; }
    public boolean isGuest() { return guest; }
    public void setGuest(boolean guest) { this.guest = guest; }
    public boolean isReady() { return ready; }
    public void setReady(boolean ready) { this.ready = ready; }
    public boolean isConnected() { return connected; }
    public void setConnected(boolean connected) { this.connected = connected; }
    public long getJoinedAtEpochMs() { return joinedAtEpochMs; }
    public void setJoinedAtEpochMs(long joinedAtEpochMs) { this.joinedAtEpochMs = joinedAtEpochMs; }
}
