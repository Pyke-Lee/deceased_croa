package kr.pyke.deceased_croa.client.gui.chat;

import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;

import java.util.ArrayList;
import java.util.List;

/**
 * 공지 상자의 채팅 한 줄. 바닐라에게는 빈 줄로 보이고, 실제 모양은 {@link NoticeChatRenderer} 가 그린다.
 * 위의 {@value #TITLE_ROWS} 줄은 제목, 그다음은 내용, 마지막 한 줄은 아래 여백이다.
 */
public record NoticeLine(NoticeContents notice, FormattedCharSequence text, int row, int rowCount) implements FormattedCharSequence {
    public static final int TITLE_ROWS = 2;
    private static final int TEXT_PADDING = 8;

    public static List<FormattedCharSequence> layout(NoticeContents notice, Font font, int chatWidth) {
        List<FormattedCharSequence> texts = font.split(notice.messageComponent(), Math.max(1, chatWidth - TEXT_PADDING));
        int rowCount = TITLE_ROWS + texts.size() + 1;

        List<FormattedCharSequence> lines = new ArrayList<>(rowCount);
        for (int row = 0; row < rowCount; ++row) {
            int textIndex = row - TITLE_ROWS;
            boolean hasText = textIndex >= 0 && textIndex < texts.size();
            lines.add(new NoticeLine(notice, hasText ? texts.get(textIndex) : FormattedCharSequence.EMPTY, row, rowCount));
        }

        return lines;
    }

    public boolean isFirst() { return row == 0; }

    public boolean isLast() { return row == rowCount - 1; }

    @Override
    public boolean accept(FormattedCharSink sink) { return true; }
}
