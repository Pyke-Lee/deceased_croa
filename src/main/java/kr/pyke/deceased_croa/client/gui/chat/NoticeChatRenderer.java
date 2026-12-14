package kr.pyke.deceased_croa.client.gui.chat;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** 채팅창의 공지 줄에 배경, 테두리, 제목, 내용을 그린다. 좌표는 채팅창 기준이다. */
public class NoticeChatRenderer {
    private static final int BACKGROUND_COLOR = 0x101010;
    private static final float BACKGROUND_ALPHA = 0.75f;
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final float TITLE_SCALE = 1.5f;
    private static final int SIDE_MARGIN = 2;
    private static final float LAYER_Z = 50.f; // 바닐라 채팅의 배경과 글자 높이에 맞춘다

    private NoticeChatRenderer() { }

    /**
     * @param chatWidth  채팅창 너비 (바닐라 배경은 -4 부터 chatWidth + 8 까지)
     * @param bottom     이 줄의 아래쪽 y
     * @param lineHeight 줄 높이
     * @param textOffset 줄 아래쪽에서 글자 위쪽까지의 거리
     * @param opacity    채팅 글자의 투명도 (0~1)
     */
    public static void drawLine(GuiGraphics guiGraphics, Font font, NoticeLine line, int chatWidth, int bottom, int lineHeight, int textOffset, float opacity) {
        int left = -4 + SIDE_MARGIN;
        int right = chatWidth + 8 - SIDE_MARGIN;
        int top = bottom - lineHeight;
        int boxTop = line.isFirst() ? top + 1 : top;
        int boxBottom = line.isLast() ? bottom - lineHeight / 2 : bottom;
        int border = withAlpha(line.notice().type().lineColor, opacity);

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0.f, 0.f, LAYER_Z);
        guiGraphics.fill(left, boxTop, right, boxBottom, withAlpha(BACKGROUND_COLOR, BACKGROUND_ALPHA * opacity));

        // 모서리가 겹쳐서 진해지지 않도록 세로선은 가로선을 뺀 부분만 그린다
        int sideTop = line.isFirst() ? boxTop + 1 : boxTop;
        int sideBottom = line.isLast() ? boxBottom - 1 : boxBottom;
        if (line.isFirst()) { guiGraphics.fill(left, boxTop, right, boxTop + 1, border); }
        if (line.isLast()) { guiGraphics.fill(left, boxBottom - 1, right, boxBottom, border); }
        guiGraphics.fill(left, sideTop, left + 1, sideBottom, border);
        guiGraphics.fill(right - 1, sideTop, right, sideBottom, border);

        guiGraphics.pose().translate(0.f, 0.f, LAYER_Z);
        float centerX = (left + right) / 2.f;
        if (line.isFirst()) {
            drawTitle(guiGraphics, font, line.notice(), centerX, top, lineHeight, opacity);
        }
        else {
            int x = Math.round(centerX - font.width(line.text()) / 2.f);
            guiGraphics.drawString(font, line.text(), x, bottom + textOffset, withAlpha(TEXT_COLOR, opacity));
        }
        guiGraphics.pose().popPose();
    }

    private static void drawTitle(GuiGraphics guiGraphics, Font font, NoticeContents notice, float centerX, int top, int lineHeight, float opacity) {
        float titleHeight = (font.lineHeight - 1) * TITLE_SCALE;
        float y = top + 1 + (lineHeight * NoticeLine.TITLE_ROWS - titleHeight) / 2.f;

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(centerX - font.width(notice.title()) * TITLE_SCALE / 2.f, y, 0.f);
        guiGraphics.pose().scale(TITLE_SCALE, TITLE_SCALE, 1.f);
        guiGraphics.drawString(font, notice.title(), 0, 0, withAlpha(notice.type().titleColor, opacity));
        guiGraphics.pose().popPose();
    }

    private static int withAlpha(int color, float alpha) { return ((int) (alpha * 255.f) << 24) | (color & 0xFFFFFF); }
}
