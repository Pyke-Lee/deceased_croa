package kr.pyke.deceased_croa.client;

import kr.pyke.deceased_croa.client.gui.hud.ChargeGaugeHud;
import kr.pyke.deceased_croa.client.gui.hud.DeceasedHud;
import kr.pyke.deceased_croa.client.gui.hud.NoticeHud;
import kr.pyke.deceased_croa.client.gui.hud.RankingOverlay;
import kr.pyke.deceased_croa.client.gui.hud.RankingSidebarOverlay;
import kr.pyke.deceased_croa.client.key.ModKeyBinding;
import kr.pyke.deceased_croa.network.DeceasedPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class DeceasedCroaClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        DeceasedPacket.registerClient();

        ModKeyBinding.register();

        HudRenderCallback.EVENT.register(new DeceasedHud());
        HudRenderCallback.EVENT.register(new RankingSidebarOverlay());
        HudRenderCallback.EVENT.register(new RankingOverlay());
        HudRenderCallback.EVENT.register(new ChargeGaugeHud());
        HudRenderCallback.EVENT.register(new NoticeHud());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(NoticeHud::clear));
    }
}
