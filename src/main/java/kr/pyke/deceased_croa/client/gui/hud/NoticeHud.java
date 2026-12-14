package kr.pyke.deceased_croa.client.gui.hud;

import kr.pyke.deceased_croa.type.NOTICE_TYPE;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

/**
 * 공지 배너. 화면 위쪽에 어두운 띠가 가운데에서 양옆으로 펼쳐지고, 제목과 내용을 보여준 뒤 흐려진다.
 * 여러 개가 연달아 오면 앞의 것이 끝난 뒤 차례로 보여준다.
 */
public class NoticeHud implements HudRenderCallback {
    private record Notice(NOTICE_TYPE type, String title, String message) { }

    private static final long OPEN_MS = 220;
    private static final long FADE_MS = 400;
    private static final long MIN_HOLD_MS = 4000;
    private static final long MAX_HOLD_MS = 12000;
    private static final long HOLD_MS_PER_CHAR = 100;

    private static final int MAX_WIDTH = 300;
    private static final int SCREEN_MARGIN = 10;
    private static final int TEXT_PADDING = 24;
    private static final int TITLE_HEIGHT = 28;
    private static final int LINE_HEIGHT = 11;
    private static final int BOTTOM_PADDING = 5;
    private static final int MAX_LINES = 10;
    private static final int MAX_QUEUE = 10;
    private static final float EDGE_FADE = 2.2f; // 클수록 양끝의 흐려지는 구간이 짧다
    private static final float Z_OFFSET = 200.f; // 채팅창보다 앞에 그린다
    private static final float TITLE_SCALE = 2.f;
    private static final float MIN_TEXT_ALPHA = 0.05f; // 이보다 낮으면 폰트가 불투명하게 그린다

    private static final Queue<Notice> QUEUE = new ArrayDeque<>();
    private static Notice current;
    private static long startTime;

    public static void show(NOTICE_TYPE type, String title, String message) {
        if (QUEUE.size() >= MAX_QUEUE) { return; }

        QUEUE.add(new Notice(type, title, message));
    }

    public static void clear() {
        QUEUE.clear();
        current = null;
    }

    @Override
    public void onHudRender(GuiGraphics guiGraphics, float tickDelta) {
        long now = System.currentTimeMillis();
        if (current != null && now - startTime > OPEN_MS + holdTime(current) + FADE_MS) { current = null; }
        if (current == null) {
            current = QUEUE.poll();
            startTime = now;
        }
        if (current == null) { return; }

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0.f, 0.f, Z_OFFSET);
        draw(guiGraphics, Minecraft.getInstance().font, current, now - startTime);
        guiGraphics.pose().popPose();
    }

    private static long holdTime(Notice notice) {
        return Math.min(MAX_HOLD_MS, Math.max(MIN_HOLD_MS, notice.message().length() * HOLD_MS_PER_CHAR));
    }

    private static void draw(GuiGraphics guiGraphics, Font font, Notice notice, long elapsed) {
        float open = Mth.clamp(elapsed / (float) OPEN_MS, 0.f, 1.f);
        open = 1.f - (1.f - open) * (1.f - open);
        long fadeStart = OPEN_MS + holdTime(notice);
        float fade = elapsed < fadeStart ? 1.f : Mth.clamp(1.f - (elapsed - fadeStart) / (float) FADE_MS, 0.f, 1.f);

        int bandWidth = Math.min(MAX_WIDTH, guiGraphics.guiWidth() - SCREEN_MARGIN * 2);
        List<FormattedCharSequence> lines = font.split(Component.literal(notice.message()), bandWidth - TEXT_PADDING * 2);
        int lineCount = Math.min(lines.size(), MAX_LINES);
        int bandHeight = TITLE_HEIGHT + lineCount * LINE_HEIGHT + BOTTOM_PADDING;

        int centerX = guiGraphics.guiWidth() / 2;
        int top = Math.max(SCREEN_MARGIN, guiGraphics.guiHeight() / 3 - bandHeight / 2);

        drawBand(guiGraphics, notice.type(), centerX, top, bandWidth, bandHeight, open, fade);

        // 글자는 띠가 반쯤 펼쳐진 뒤에 나타난다
        float textAlpha = Mth.clamp((open - 0.4f) / 0.6f, 0.f, 1.f) * fade;
        if (textAlpha <= MIN_TEXT_ALPHA) { return; }

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(centerX - font.width(notice.title()) * TITLE_SCALE / 2.f, top + 7.f, 0.f);
        guiGraphics.pose().scale(TITLE_SCALE, TITLE_SCALE, 1.f);
        guiGraphics.drawString(font, notice.title(), 0, 0, withAlpha(notice.type().titleColor, textAlpha), false);
        guiGraphics.pose().popPose();

        for (int i = 0; i < lineCount; ++i) {
            FormattedCharSequence line = i == MAX_LINES - 1 && lines.size() > MAX_LINES ? Component.literal("…").getVisualOrderText() : lines.get(i);
            guiGraphics.drawString(font, line, centerX - font.width(line) / 2, top + TITLE_HEIGHT + i * LINE_HEIGHT, withAlpha(0xFFFFFFFF, textAlpha), false);
        }
    }

    /** 가운데가 진하고 양끝으로 흐려지는 띠와 위아래 색 선. */
    private static void drawBand(GuiGraphics guiGraphics, NOTICE_TYPE type, int centerX, int top, int width, int height, float open, float fade) {
        int half = Math.round(width / 2.f * open);
        int solidHalf = Math.min(half, (int) (width / 2.f * (1.f - 1.f / EDGE_FADE)));

        drawSlice(guiGraphics, type, centerX - solidHalf, centerX + solidHalf, top, height, fade);
        for (int x = solidHalf; x < half; ++x) {
            float alpha = (1.f - (x + 0.5f) / (width / 2.f)) * EDGE_FADE * fade;
            drawSlice(guiGraphics, type, centerX + x, centerX + x + 1, top, height, alpha);
            drawSlice(guiGraphics, type, centerX - x - 1, centerX - x, top, height, alpha);
        }
    }

    private static void drawSlice(GuiGraphics guiGraphics, NOTICE_TYPE type, int left, int right, int top, int height, float alpha) {
        guiGraphics.fill(left, top, right, top + height, withAlpha(0xC0101010, alpha));
        guiGraphics.fill(left, top, right, top + 1, withAlpha(type.lineColor, alpha));
        guiGraphics.fill(left, top + height - 1, right, top + height, withAlpha(type.lineColor, alpha));
    }

    private static int withAlpha(int color, float alpha) {
        return (Mth.clamp((int) ((color >>> 24) * alpha), 0, 255) << 24) | (color & 0xFFFFFF);
    }
}
