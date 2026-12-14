package kr.pyke.deceased_croa.handler;

import kr.pyke.cuekit.api.Cue;
import kr.pyke.cuekit.api.CueTheme;
import kr.pyke.deceased_croa.DeceasedCroa;
import kr.pyke.mailbox.data.MailboxData;
import kr.pyke.mailbox.registry.component.MailBoxAPI;
import kr.pyke.randombox.data.OptionDefinition;
import kr.pyke.randombox.data.RandomBoxDefinition;
import kr.pyke.deceased_croa.manager.HordeManager;
import kr.pyke.randombox.manager.OptionManager;
import kr.pyke.randombox.manager.RandomBoxManager;
import kr.pyke.deceased_croa.network.pakcet.s2c.S2C_PlaySoundPacket;
import kr.pyke.deceased_croa.registry.item.ModItems;
import kr.pyke.randombox.registry.item.option.OptionItem;
import kr.pyke.randombox.registry.item.randombox.RandomBoxItem;
import kr.pyke.deceased_croa.registry.mob_effect.ModEffects;
import kr.pyke.deceased_croa.registry.sound.ModSounds;
import kr.pyke.deceased_croa.type.HORDE_TYPE;
import kr.pyke.deceased_croa.util.MessageUtil;
import kr.pyke.integration.event.DonationReceivedCallback;
import kr.pyke.type.PLATFORM;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class DonationEventHandler {
    private DonationEventHandler() { }

    public static void register() {
        DonationReceivedCallback.DONATION_RECEIVED.register((player, event) -> {
            String name = player.getDisplayName().getString();
            PLATFORM platform = event.platform();
            String sender = event.donor();
            String message = event.donationMessage();
            int amount = event.getAmount();
            int krwAmount = amount;
            String notification = "";

            if (platform == PLATFORM.SOOP) {
                krwAmount *= 100;
                notification = String.format("별풍선 %,d개", amount);
            }
            else if (platform == PLATFORM.CHZZK) {
                notification = String.format("%,d 치즈", amount);
            }

            // 5천원 (50개)
            if (5000 == krwAmount) {
                ItemStack itemStack = new ItemStack(ModItems.GALIC_BREAD);
                itemStack.setCount(3);

                MailboxData mailboxData = MailboxData.create(itemStack.copy());
                MailBoxAPI.addMail(player, mailboxData, false);
                sendPersonalMessage(player, String.format("§a%s§r님이 §b%s§r님에게 §e%s§r로 §6[ 마늘 빵 3개 ]§r를 후원합니다.", sender, name, notification));
                S2C_PlaySoundPacket.send(player, ModSounds.BOX_OPEN, 2.f, 1.f);
            }

            // 7천700원 (77개)
            if (7700 == krwAmount) {
                ItemStack itemStack = createOption("supply");

                MailboxData mailboxData = MailboxData.create(itemStack.copy());
                MailBoxAPI.addMail(player, mailboxData, false);
                sendPersonalMessage(player, String.format("§a%s§r님이 §b%s§r님에게 §e%s§r로 §6[ 보급 상자 ]§r를 후원합니다.", sender, name, notification));
                S2C_PlaySoundPacket.send(player, ModSounds.ANC_BROADCAST, 2.f, 1.f);
            }

            // 1만원 (100개)
            if (10000 == krwAmount) {
                ItemStack itemStack = createRandomBox("croa_box", 1);

                MailboxData mailboxData = MailboxData.create(itemStack.copy());
                MailBoxAPI.addMail(player, mailboxData, false);
                sendPersonalMessage(player, String.format("§a%s§r님이 §b%s§r님에게 §e%s§r로 §6[ 크로아 상자 ]§r를 후원합니다.", sender, name, notification));
                S2C_PlaySoundPacket.send(player, ModSounds.ANC_BROADCAST, 2.f, 1.f);
            }

            // 3만원 (300개)
            if (30000 == krwAmount) {
                player.addEffect(new MobEffectInstance(ModEffects.AGGRO, 20 * 60, 0, false, true, true));
                sendEventNotice(player, CueTheme.DISASTER, "인간 사이렌",
                    Cue.text("§a%s§r님이 §b%s§r님에게 §e%s§r로 발동", sender, player.getDisplayName(), notification));
                sendPersonalMessage(player, "지속적으로 소음이 발생하여 주변 몬스터들의 주의를 끕니다.");
            }

            // 4.4만원 (444개)
            if ((44400 == krwAmount && platform == PLATFORM.SOOP) || (44000 == krwAmount && platform == PLATFORM.CHZZK)) {
                HordeManager.startHorde(player, HORDE_TYPE.NORMAL, 1);
                sendEventNotice(player, CueTheme.DISASTER, "호드 나이트",
                    Cue.text("§a%s§r님이 §b%s§r님에게 §e%s§r로 발동", sender, player.getDisplayName(), notification));
                S2C_PlaySoundPacket.send(player, ModSounds.NORMAL_HORDES, 1.f, 1.f);
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20 * 5, 0, false, true, true));
            }

            // 10만원 (1000개)
            if (100000 == krwAmount) {
                ItemStack itemStack = createRandomBox("croa_box", 12);

                MailboxData mailboxData = MailboxData.create(itemStack.copy());
                MailBoxAPI.addMail(player, mailboxData, false);
                sendEventNotice(player, CueTheme.GIFT, "크로아 상자 12개",
                    Cue.text("§a%s§r님이 §b%s§r님에게 §e%s§r를 후원\n감사합니다!", sender, player.getDisplayName(), notification));
                S2C_PlaySoundPacket.send(player, ModSounds.COIN, 2.f, 1.f);
            }

            // 20만원 (2000개)
            if (200000 == krwAmount) {
                HordeManager.startHorde(player, HORDE_TYPE.SPECIAL, 1);
                sendEventNotice(player, CueTheme.DISASTER, "좀비 대재앙",
                    Cue.text("§a%s§r님이 §b%s§r님에게 §e%s§r로 발동", sender, player.getDisplayName(), notification));
                S2C_PlaySoundPacket.send(player, SoundEvents.WITHER_DEATH, 1.f, 1.f);
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20 * 5, 0, false, true, true));
            }

            // 44만원 (4444개)
            if ((444400 == krwAmount && platform == PLATFORM.SOOP) || (440000 == krwAmount && platform == PLATFORM.CHZZK)) {
                MinecraftServer server = player.getServer();
                if (server == null) { return; }

                List<ServerPlayer> targets = server.getPlayerList().getPlayers().stream().filter(target -> !target.isCreative() && !target.isSpectator()).toList();
                for (ServerPlayer target : targets) {
                    HordeManager.startHorde(target, HORDE_TYPE.SERVER, targets.size());
                    S2C_PlaySoundPacket.send(target, ModSounds.HORDE_SPAWN, 1.f, 1.f);
                    S2C_PlaySoundPacket.send(target, ModSounds.HORDE, 3.f, 1.f);
                    target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20 * 5, 0, false, true, true));
                }
                sendEventNotice(player, CueTheme.DISASTER, "전체 땅울림",
                    Cue.text("§a%s§r님이 §b%s§r님에게 §e%s§r로 발동", sender, player.getDisplayName(), notification));
            }
        });
    }

    private static void sendPersonalMessage(ServerPlayer player, String message) {
        MessageUtil.sendSystemMessage(player, message);
    }

    private static void sendEventNotice(ServerPlayer player, CueTheme theme, String title, Component message) {
        MinecraftServer server = player.level().getServer();
        if (server == null) { return; }

        // 나와 있던 공지를 멈추고 바로 띄운다. 후원끼리는 나중 것이 덮어쓴다
        Cue.notice(title, message).theme(theme).interrupt().send(server);
    }

    private static ItemStack createRandomBox(String boxID, int amount) {
        RandomBoxDefinition definition = RandomBoxManager.get(boxID);
        if (definition == null) {
            DeceasedCroa.LOGGER.error("랜덤 상자가 없어 후원 보상을 지급하지 못했습니다: {}", boxID);
            return ItemStack.EMPTY;
        }

        ItemStack itemStack = RandomBoxItem.createStack(definition);
        itemStack.setCount(amount);

        return itemStack;
    }

    private static ItemStack createOption(String optionID) {
        OptionDefinition definition = OptionManager.get(optionID);
        if (definition == null) {
            DeceasedCroa.LOGGER.error("선택 상자가 없어 후원 보상을 지급하지 못했습니다: config/randombox/option/{}.json", optionID);
            return ItemStack.EMPTY;
        }

        return OptionItem.createStack(definition);
    }

    public static void sendTitle(ServerPlayer player, String title, String sub, int fadeIn, int stay, int fadeOut) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.nullToEmpty(title)));
        if (sub != null) { player.connection.send(new ClientboundSetSubtitleTextPacket(Component.nullToEmpty(sub))); }
    }
}
