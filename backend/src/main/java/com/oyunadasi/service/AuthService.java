package com.oyunadasi.service;

import com.oyunadasi.dto.AuthDtos.*;
import com.oyunadasi.entity.User;
import com.oyunadasi.exception.ApiException;
import com.oyunadasi.repository.UserRepository;
import com.oyunadasi.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Locale;

@Service
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        String cleanUsername = request.username().trim();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu e-posta adresi zaten kayıtlı.");
        }
        if (userRepository.existsByUsername(cleanUsername)) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu kullanıcı adı zaten kullanılıyor.");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setUsername(cleanUsername);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setAvatarId(AvatarCatalog.normalizeOrDefault(request.avatarId()));
        user.setGuest(false);

        User saved = userRepository.save(user);
        return new AuthResponse(jwtService.generateToken(saved), UserProfileDto.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "E-posta veya şifre hatalı."));

        if (user.isGuest() || user.getPasswordHash() == null ||
                !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "E-posta veya şifre hatalı.");
        }

        return new AuthResponse(jwtService.generateToken(user), UserProfileDto.from(user));
    }

    @Transactional
    public AuthResponse guestLogin(GuestAuthRequest request) {
        String baseName = (request != null && request.username() != null && !request.username().isBlank())
                ? request.username().trim()
                : "AdaGezgini";
        if (baseName.length() < 3) {
            baseName = "Ada_" + baseName;
        }
        String uniqueUsername = generateUniqueGuestUsername(baseName);

        User guest = new User();
        guest.setUsername(uniqueUsername);
        guest.setAvatarId(AvatarCatalog.normalizeOrDefault(request != null ? request.avatarId() : null));
        guest.setGuest(true);

        User saved = userRepository.save(guest);
        return new AuthResponse(jwtService.generateToken(saved), UserProfileDto.from(saved));
    }

    @Transactional(readOnly = true)
    public UserProfileDto getProfile(Long userId) {
        User user = findUserOrThrow(userId);
        return UserProfileDto.from(user);
    }

    @Transactional
    public UserProfileDto updateProfile(Long userId, UpdateProfileRequest request) {
        User user = findUserOrThrow(userId);
        String newUsername = request.username().trim();

        if (!user.getUsername().equals(newUsername) && userRepository.existsByUsername(newUsername)) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu kullanıcı adı zaten alınmış.");
        }
        if (!AvatarCatalog.isValid(request.avatarId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz avatar seçimi.");
        }

        user.setUsername(newUsername);
        user.setAvatarId(request.avatarId().trim());
        User saved = userRepository.save(user);
        return UserProfileDto.from(saved);
    }

    public User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kullanıcı bulunamadı."));
    }

    private String generateUniqueGuestUsername(String baseName) {
        String trimmedBase = baseName.length() > 24 ? baseName.substring(0, 24) : baseName;
        for (int attempt = 0; attempt < 10; attempt++) {
            int suffix = 1000 + RANDOM.nextInt(9000);
            String candidate = trimmedBase + "#" + suffix;
            if (!userRepository.existsByUsername(candidate)) {
                return candidate;
            }
        }
        return "Misafir_" + System.currentTimeMillis() % 100000;
    }
}
