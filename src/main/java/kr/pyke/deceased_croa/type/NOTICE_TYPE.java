package kr.pyke.deceased_croa.type;

public enum NOTICE_TYPE {
    NOTICE(0xFFE8C25A, 0xFFFFD75A),
    DISASTER(0xFFE04848, 0xFFFF8A80),
    GIFT(0xFFE87AE8, 0xFFFFA6FF);

    public final int lineColor;
    public final int titleColor;

    NOTICE_TYPE(int lineColor, int titleColor) {
        this.lineColor = lineColor;
        this.titleColor = titleColor;
    }
}
