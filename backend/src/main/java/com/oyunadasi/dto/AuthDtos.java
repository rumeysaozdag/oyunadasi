package com.oyunadasi.dto;

import com.oyunadasi.entity.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "E-posta adresi zorunludur.")
            @Email(message = "Geçerli bir e-posta adresi giriniz.")
            String email,

            @NotBlank(message = "Kullanıcı adı zorunludur.")
            @Size(min = 3, max = 30, message = "Kullanıcı adı 3 ile 30 karakter arasında olmalıdır.")
            String username,

            @NotBlank(message = "Şifre zorunludur.")
            @Size(min = 6, max = 72, message = "Şifre en az 6 karakter olmalıdır.")
            String password,

            String avatarId
    ) {}

    public record LoginRequest(
            @NotBlank(message = "E-posta adresi zorunludur.")
            @Email(message = "Geçerli bir e-posta adresi giriniz.")
            String email,

            @NotBlank(message = "Şifre zorunludur.")
            String password
    ) {}

    public record GuestAuthRequest(
            @Size(max = 24, message = "Misafir adı en fazla 24 karakter olabilir.")
            String username,

            String avatarId
    ) {}

    public record UpdateProfileRequest(
            @NotBlank(message = "Kullanıcı adı boş olamaz.")
            @Size(min = 3, max = 30, message = "Kullanıcı adı 3 ile 30 karakter arasında olmalıdır.")
            String username,

            @NotBlank(message = "Avatar seçimi zorunludur.")
            String avatarId
    ) {}

    public record UserProfileDto(
            Long id,
            String email,
            String username,
            String avatarId,
            boolean guest,
            int totalScore,
            int gamesPlayed,
            int gamesWon
    ) {
        public static UserProfileDto from(User user) {
            return new UserProfileDto(
                    user.getId(),
                    user.getEmail(),
                    user.getUsername(),
                    user.getAvatarId(),
                    user.isGuest(),
                    user.getTotalScore(),
                    user.getGamesPlayed(),
                    user.getGamesWon()
            );
        }
    }

    public record AuthResponse(
            String token,
            UserProfileDto user
    ) {}
}
