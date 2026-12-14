package kr.pyke.deceased_croa.network.pakcet.s2c;

import kr.pyke.deceased_croa.DeceasedCroa;
import kr.pyke.deceased_croa.client.gui.chat.NoticeContents;
import kr.pyke.deceased_croa.client.gui.hud.NoticeHud;
import kr.pyke.deceased_croa.type.NOTICE_TYPE;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class S2C_NoticePacket {
    public static final ResourceLocation ID = new ResourceLocation(DeceasedCroa.MOD_ID, "s2c_notice");

    public static void send(ServerPlayer player, NOTICE_TYPE type, String title, String message) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeEnum(type);
        buf.writeUtf(title);
        buf.writeUtf(message);
        ServerPlayNetworking.send(player, ID, buf);
    }

    @Environment(EnvType.CLIENT)
    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ID, (client, handler, buf, responseSender) -> {
            NOTICE_TYPE type = buf.readEnum(NOTICE_TYPE.class);
            String title = buf.readUtf();
            String message = buf.readUtf();
            client.execute(() -> {
                NoticeHud.show(type, title, message);
                client.gui.getChat().addMessage(NoticeContents.create(type, title, message), null, null);
            });
        });
    }
}
