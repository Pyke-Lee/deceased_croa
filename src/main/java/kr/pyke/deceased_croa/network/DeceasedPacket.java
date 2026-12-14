package kr.pyke.deceased_croa.network;

import kr.pyke.deceased_croa.network.pakcet.c2s.*;
import kr.pyke.deceased_croa.network.pakcet.s2c.*;

public class DeceasedPacket {
    private DeceasedPacket() { }

    public static void registerServer() {
        C2S_ResponseAggroMobListPacket.register();
        C2S_TeleportToPlayerPacket.register();
    }

    public static void registerClient() {
        S2C_RequestAggroMobListPacket.register();
        S2C_SyncRankingPacket.register();
        S2C_PlaySoundPacket.register();
        S2C_SyncSingleTeleportEntriesPacket.register();
        S2C_SyncBulkTeleportEntriesPacket.register();
        S2C_RemoveTeleportEntryPacket.register();
        S2C_NoticePacket.register();
    }
}
