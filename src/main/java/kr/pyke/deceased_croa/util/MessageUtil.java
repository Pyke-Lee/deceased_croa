package kr.pyke.deceased_croa.util;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public class MessageUtil {
    private static final String SYSTEM_PREFIX = "§6[SYSTEM]§r ";

    private MessageUtil() { }

    public static void sendSystemMessage(ServerPlayer player, String message) {
        player.sendSystemMessage(createComponent(message), false);
    }

    public static void sendSystemMessage(List<ServerPlayer> players, String message) {
        for (ServerPlayer player : players) {
            sendSystemMessage(player, message);
        }
    }

    public static void sendBroadcastMessage(List<ServerPlayer> players, String message) {
        for (ServerPlayer player : players) {
            player.sendSystemMessage(Component.empty(), false);
            sendSystemMessage(player, message);
            player.sendSystemMessage(Component.empty(), false);
        }
    }

    private static String colorize(String message) { return message.replace("&", "§"); }

    private static Component createComponent(String message) {
        return Component.literal(SYSTEM_PREFIX + colorize(message));
    }
}
