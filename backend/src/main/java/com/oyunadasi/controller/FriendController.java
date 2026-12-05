package com.oyunadasi.controller;

import com.oyunadasi.dto.SocialDtos.*;
import com.oyunadasi.security.AuthenticatedUser;
import com.oyunadasi.service.FriendshipService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/friends")
public class FriendController {

    private final FriendshipService friendshipService;

    public FriendController(FriendshipService friendshipService) {
        this.friendshipService = friendshipService;
    }

    @GetMapping
    public SocialOverviewDto getSocialOverview(@AuthenticationPrincipal AuthenticatedUser principal) {
        return friendshipService.getSocialOverview(principal.userId());
    }

    @PostMapping("/request")
    public ResponseEntity<FriendRequestItemDto> sendRequest(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody FriendRequestCreateDto request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(friendshipService.sendRequest(principal.userId(), request.username()));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<Void> acceptRequest(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id
    ) {
        friendshipService.respond(principal.userId(), id, true);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<Void> rejectRequest(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id
    ) {
        friendshipService.respond(principal.userId(), id, false);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeFriend(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id
    ) {
        friendshipService.removeFriendship(principal.userId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{friendUserId}/invite")
    public RoomInviteResponseDto inviteToRoom(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long friendUserId,
            @Valid @RequestBody RoomInviteRequestDto request
    ) {
        return friendshipService.inviteToRoom(principal.userId(), friendUserId, request.roomCode());
    }
}
