package com.oyunadasi.service;

import com.oyunadasi.dto.SocialDtos.*;
import com.oyunadasi.entity.Friendship;
import com.oyunadasi.entity.User;
import com.oyunadasi.exception.ApiException;
import com.oyunadasi.repository.FriendshipRepository;
import com.oyunadasi.repository.UserRepository;
import com.oyunadasi.room.RoomStore;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class FriendshipService {

    private final FriendshipRepository friendshipRepository;
    private final UserRepository userRepository;
    private final RoomStore roomStore;
    private final SimpMessagingTemplate messagingTemplate;

    public FriendshipService(
            FriendshipRepository friendshipRepository,
            UserRepository userRepository,
            RoomStore roomStore,
            SimpMessagingTemplate messagingTemplate
    ) {
        this.friendshipRepository = friendshipRepository;
        this.userRepository = userRepository;
        this.roomStore = roomStore;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional(readOnly = true)
    public SocialOverviewDto getSocialOverview(Long userId) {
        List<FriendItemDto> friends = friendshipRepository.findAcceptedForUser(userId).stream()
                .map(f -> {
                    User other = f.getRequester().getId().equals(userId) ? f.getAddressee() : f.getRequester();
                    return new FriendItemDto(
                            f.getId(),
                            other.getId(),
                            other.getUsername(),
                            other.getAvatarId(),
                            other.getTotalScore(),
                            other.getGamesWon()
                    );
                })
                .toList();

        List<FriendRequestItemDto> incoming = friendshipRepository
                .findByAddresseeIdAndStatusOrderByCreatedAtDesc(userId, "PENDING")
                .stream()
                .map(f -> new FriendRequestItemDto(
                        f.getId(),
                        f.getRequester().getId(),
                        f.getRequester().getUsername(),
                        f.getRequester().getAvatarId(),
                        f.getCreatedAt()
                ))
                .toList();

        List<FriendRequestItemDto> outgoing = friendshipRepository
                .findByRequesterIdAndStatusOrderByCreatedAtDesc(userId, "PENDING")
                .stream()
                .map(f -> new FriendRequestItemDto(
                        f.getId(),
                        f.getAddressee().getId(),
                        f.getAddressee().getUsername(),
                        f.getAddressee().getAvatarId(),
                        f.getCreatedAt()
                ))
                .toList();

        return new SocialOverviewDto(friends, incoming, outgoing);
    }

    @Transactional
    public FriendRequestItemDto sendRequest(Long requesterId, String rawUsername) {
        String targetUsername = rawUsername != null ? rawUsername.trim() : "";
        if (targetUsername.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Kullanıcı adı boş olamaz.");
        }

        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kullanıcı bulunamadı."));
        User addressee = userRepository.findByUsername(targetUsername)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Bu kullanıcı adına sahip oyuncu bulunamadı."));

        if (requester.getId().equals(addressee.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Kendinize arkadaşlık isteği gönderemezsiniz.");
        }

        var existing = friendshipRepository.findBetweenUsers(requester.getId(), addressee.getId());
        if (existing.isPresent()) {
            String status = existing.get().getStatus();
            if ("ACCEPTED".equals(status)) {
                throw new ApiException(HttpStatus.CONFLICT, "Bu oyuncu zaten arkadaş listenizde.");
            }
            throw new ApiException(HttpStatus.CONFLICT, "Bu oyuncu ile bekleyen bir arkadaşlık isteği zaten var.");
        }

        Friendship friendship = new Friendship();
        friendship.setRequester(requester);
        friendship.setAddressee(addressee);
        friendship.setStatus("PENDING");
        Friendship saved = friendshipRepository.save(friendship);

        return new FriendRequestItemDto(
                saved.getId(),
                addressee.getId(),
                addressee.getUsername(),
                addressee.getAvatarId(),
                saved.getCreatedAt()
        );
    }

    @Transactional
    public void respond(Long userId, Long friendshipId, boolean accept) {
        Friendship friendship = friendshipRepository.findById(friendshipId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Arkadaşlık isteği bulunamadı."));

        if (!friendship.getAddressee().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Bu isteği yalnızca alıcı yanıtlayabilir.");
        }
        if (!"PENDING".equals(friendship.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu istek zaten yanıtlanmış.");
        }

        if (accept) {
            friendship.setStatus("ACCEPTED");
            friendshipRepository.save(friendship);
        } else {
            friendshipRepository.delete(friendship);
        }
    }

    @Transactional
    public void removeFriendship(Long userId, Long friendshipId) {
        Friendship friendship = friendshipRepository.findById(friendshipId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Arkadaşlık kaydı bulunamadı."));

        boolean isParticipant = friendship.getRequester().getId().equals(userId)
                || friendship.getAddressee().getId().equals(userId);
        if (!isParticipant) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Bu arkadaşlık kaydını silme yetkiniz yok.");
        }
        friendshipRepository.delete(friendship);
    }

    @Transactional(readOnly = true)
    public RoomInviteResponseDto inviteToRoom(Long senderId, Long friendUserId, String rawRoomCode) {
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kullanıcı bulunamadı."));
        User friend = userRepository.findById(friendUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Davet edilecek arkadaş bulunamadı."));

        Friendship relation = friendshipRepository.findBetweenUsers(senderId, friendUserId)
                .filter(f -> "ACCEPTED".equals(f.getStatus()))
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Yalnızca arkadaşlarınıza oda daveti gönderebilirsiniz."));

        String roomCode = rawRoomCode != null ? rawRoomCode.trim().toUpperCase(Locale.ROOT) : "";
        var room = roomStore.findByCode(roomCode)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Oda bulunamadı: " + roomCode));

        String invitePath = "/oda?code=" + room.getRoomCode();
        Map<String, Object> notification = new LinkedHashMap<>();
        notification.put("type", "ROOM_INVITE");
        notification.put("roomCode", room.getRoomCode());
        notification.put("gameName", room.getGameName());
        notification.put("invitePath", invitePath);
        notification.put("fromUserId", sender.getId());
        notification.put("fromUsername", sender.getUsername());
        notification.put("friendshipId", relation.getId());
        notification.put("timestamp", Instant.now().toString());

        messagingTemplate.convertAndSendToUser(
                String.valueOf(friend.getId()),
                "/queue/notifications",
                notification
        );

        return new RoomInviteResponseDto(
                room.getRoomCode(),
                invitePath,
                friend.getId(),
                friend.getUsername()
        );
    }
}
