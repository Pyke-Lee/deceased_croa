package kr.pyke.deceased_croa.util;

import kr.pyke.deceased_croa.client.gui.screen.TeleportScreen;
import kr.pyke.deceased_croa.client.sound.NotificationSoundInstance;
import kr.pyke.deceased_croa.network.pakcet.s2c.S2C_PlaySoundPacket;
import kr.pyke.deceased_croa.registry.tab.ModCreativeTabs;
import kr.pyke.deceased_croa.type.CREATIVE_MODE_TABS;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.CreativeModeTab;

public class ClientHelper {
    public static void registerSoundPacket() {
        ClientPlayNetworking.registerGlobalReceiver(S2C_PlaySoundPacket.ID, (client, handler, buf, responseSender) -> {
            ResourceLocation soundID = buf.readResourceLocation();
            float volume = buf.readFloat();
            float pitch = buf.readFloat();

            client.execute(() -> {
                SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(soundID);
                if (sound == null) { return; }

                client.getSoundManager().play(new NotificationSoundInstance(sound.getLocation(), volume, pitch));
            });
        });
    }

    public static void rebuildCreativeModeTab(Minecraft client, CREATIVE_MODE_TABS tabs) {
        if (client.player == null || client.level == null) { return; }

        CreativeModeTab.ItemDisplayParameters parameters = new CreativeModeTab.ItemDisplayParameters(
            client.player.connection.enabledFeatures(),
            client.player.canUseGameMasterBlocks(),
            client.level.registryAccess()
        );

        switch(tabs) {
            case GENERAL:
                ModCreativeTabs.GENERAL.buildContents(parameters);
                break;

            case TELEPORT_RUNE:
                ModCreativeTabs.TELEPORT_RUNE.buildContents(parameters);
                break;
        }
    }

    public static void openTeleportScreen() {
        Minecraft.getInstance().setScreen(new TeleportScreen());
    }
}