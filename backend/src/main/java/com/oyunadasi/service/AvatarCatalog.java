package com.oyunadasi.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class AvatarCatalog {

    public record AvatarOption(String id, String label, String emoji, String bgColor) {}

    public static final String DEFAULT_AVATAR_ID = "palm-turtle";

    public static final List<AvatarOption> OPTIONS = List.of(
            new AvatarOption("palm-turtle", "Palmiye Kaplumbağası", "🐢", "#A7F3D0"),
            new AvatarOption("coral-fox", "Mercan Tilki", "🦊", "#FFB8C8"),
            new AvatarOption("sunny-duck", "Güneş Ördeği", "🐤", "#FFD97A"),
            new AvatarOption("lilac-cat", "Lila Kedi", "🐱", "#E2D6FF"),
            new AvatarOption("mango-crab", "Mango Yengeci", "🦀", "#FFC9B9"),
            new AvatarOption("star-whale", "Yıldız Balinası", "🐳", "#BAE6FD")
    );

    private static final Set<String> VALID_IDS = OPTIONS.stream()
            .map(AvatarOption::id)
            .collect(Collectors.toSet());

    private AvatarCatalog() {}

    public static String normalizeOrDefault(String avatarId) {
        if (avatarId == null || avatarId.isBlank()) {
            return DEFAULT_AVATAR_ID;
        }
        String trimmed = avatarId.trim();
        return VALID_IDS.contains(trimmed) ? trimmed : DEFAULT_AVATAR_ID;
    }

    public static boolean isValid(String avatarId) {
        return avatarId != null && VALID_IDS.contains(avatarId.trim());
    }
}
