package kr.pyke.deceased_croa.client.gui.chat;

import kr.pyke.deceased_croa.type.NOTICE_TYPE;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.Optional;

/** 채팅창에서 상자 모양으로 그릴 공지. 채팅 기록에는 제목과 내용이 글자로 남는다. */
public record NoticeContents(NOTICE_TYPE type, String title, String message) implements ComponentContents {
    public static MutableComponent create(NOTICE_TYPE type, String title, String message) {
        return MutableComponent.create(new NoticeContents(type, title, message));
    }

    public Component messageComponent() { return Component.literal(message); }

    @Override
    public <T> Optional<T> visit(FormattedText.ContentConsumer<T> consumer) { return consumer.accept(plainText()); }

    @Override
    public <T> Optional<T> visit(FormattedText.StyledContentConsumer<T> consumer, Style style) { return consumer.accept(style, plainText()); }

    private String plainText() { return title + "\n" + message; }
}
