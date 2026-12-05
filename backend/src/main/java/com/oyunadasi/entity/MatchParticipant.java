package com.oyunadasi.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "match_participants", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"match_id", "user_id"})
})
public class MatchParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private GameMatch match;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private int score = 0;

    private Integer placement;

    @Column(name = "is_winner", nullable = false)
    private boolean winner = false;

    @Column(name = "joined_at", nullable = false, updatable = false)
    private OffsetDateTime joinedAt = OffsetDateTime.now();

    public Long getId() { return id; }
    public GameMatch getMatch() { return match; }
    public void setMatch(GameMatch match) { this.match = match; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public Integer getPlacement() { return placement; }
    public void setPlacement(Integer placement) { this.placement = placement; }
    public boolean isWinner() { return winner; }
    public void setWinner(boolean winner) { this.winner = winner; }
    public OffsetDateTime getJoinedAt() { return joinedAt; }
}
