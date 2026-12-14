package kr.pyke.deceased_croa.util;

import kr.pyke.deceased_croa.network.pakcet.s2c.S2C_NoticePacket;
import kr.pyke.deceased_croa.type.NOTICE_TYPE;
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

    /** 모든 대상에게 공지 배너를 띄우고, 채팅창에도 같은 내용을 상자 모양으로 남긴다. */
    public static void sendNotice(List<ServerPlayer> players, NOTICE_TYPE type, String title, String message) {
        for (ServerPlayer player : players) { S2C_NoticePacket.send(player, type, title, whiteReset(message)); }
    }

    /** 줄이 나뉘면 §r 은 앞줄의 색으로 돌아가므로, 기본색인 흰색을 직접 지정한다. */
    private static String whiteReset(String message) { return colorize(message).replace("§r", "§f"); }

    private static String colorize(String message) { return message.replace("&", "§"); }

    private static Component createComponent(String message) {
        return Component.literal(SYSTEM_PREFIX + colorize(message));
    }
}
