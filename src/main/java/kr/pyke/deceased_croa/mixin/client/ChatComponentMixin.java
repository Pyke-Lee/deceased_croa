package kr.pyke.deceased_croa.mixin.client;

import kr.pyke.deceased_croa.client.gui.chat.NoticeChatRenderer;
import kr.pyke.deceased_croa.client.gui.chat.NoticeContents;
import kr.pyke.deceased_croa.client.gui.chat.NoticeLine;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** 공지를 채팅창에 상자 모양으로 보여준다. 다른 모드와 겹치지 않도록 바닐라 그리기는 그대로 두고 그 위에 덧그린다. */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private List<GuiMessage.Line> trimmedMessages;
    @Shadow private int chatScrollbarPos;

    @Shadow public abstract int getLinesPerPage();
    @Shadow public abstract int getWidth();
    @Shadow public abstract double getScale();
    @Shadow protected abstract boolean isChatFocused();
    @Shadow protected abstract int getLineHeight();
    @Shadow private static double getTimeFactor(int counter) { throw new AssertionError(); }

    @ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;ILnet/minecraft/client/GuiMessageTag;Z)V", at = @At("STORE"), ordinal = 0)
    private List<FormattedCharSequence> deceased_croa$layoutNotice(List<FormattedCharSequence> lines, Component content) {
        if (!(content.getContents() instanceof NoticeContents notice)) { return lines; }

        return NoticeLine.layout(notice, minecraft.font, Mth.floor(getWidth() / getScale()));
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void deceased_croa$drawNotices(GuiGraphics guiGraphics, int tickCount, int mouseX, int mouseY, CallbackInfo ci) {
        boolean focused = isChatFocused();
        float scale = (float) getScale();
        int chatWidth = Mth.ceil(getWidth() / scale);
        int chatBottom = Mth.floor((guiGraphics.guiHeight() - 40) / scale);
        int lineHeight = getLineHeight();
        double lineSpacing = minecraft.options.chatLineSpacing().get();
        int textOffset = (int) Math.round(-8.0 * (lineSpacing + 1.0) + 4.0 * lineSpacing);
        double chatOpacity = minecraft.options.chatOpacity().get() * 0.9 + 0.1;
        int lineCount = Math.min(getLinesPerPage(), trimmedMessages.size() - chatScrollbarPos);

        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scale, scale, 1.f);
        guiGraphics.pose().translate(4.f, 0.f, 0.f);
        for (int i = 0; i < lineCount; ++i) {
            GuiMessage.Line line = trimmedMessages.get(i + chatScrollbarPos);
            if (line == null || !(line.content() instanceof NoticeLine noticeLine)) { continue; }

            int age = tickCount - line.addedTime();
            if (age >= 200 && !focused) { continue; }

            float opacity = (float) ((focused ? 1.0 : getTimeFactor(age)) * chatOpacity);
            if (opacity * 255.f <= 4.f) { continue; } // 글자는 이보다 낮으면 불투명하게 그려진다

            NoticeChatRenderer.drawLine(guiGraphics, minecraft.font, noticeLine, chatWidth, chatBottom - i * lineHeight, lineHeight, textOffset, opacity);
        }
        guiGraphics.pose().popPose();
    }
}
