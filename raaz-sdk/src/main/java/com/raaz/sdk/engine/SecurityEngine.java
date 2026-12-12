package com.raaz.sdk.engine;

import com.raaz.sdk.RaazConfig;

public class SecurityEngine {
    public static boolean isAuthorizedTelegramUser(RaazConfig config, String chatId) {
        if (chatId == null || chatId.trim().isEmpty()) return false;
        if (config == null || config.authorizedChatIds == null || config.authorizedChatIds.trim().isEmpty()) {
            return true;
        }
        String[] allowed = config.authorizedChatIds.split(",");
        for (String id : allowed) {
            if (id.trim().equals(chatId.trim())) {
                return true;
            }
        }
        LogManager.log("SECURITY", "Blocked unauthorized Telegram chatId: " + chatId);
        return false;
    }
}
