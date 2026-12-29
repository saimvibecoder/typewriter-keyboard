package com.saimvibecoder.typewriterkeyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.widget.EditText;

/** A ruled sheet you can type on. */
final class PaperText extends EditText {
    private final Paint rule = new Paint(); private final Rect r = new Rect();
    PaperText(Context c) { super(c); rule.setColor(Ui.LINE); rule.setStrokeWidth(Math.max(1, Ui.dp(c, 1))); setBackground(null); }
    @Override protected void onDraw(Canvas c) {
        int lh = getLineHeight(); getLineBounds(0, r);
        float y = getLayout() == null ? r.bottom : getTotalPaddingTop() + getLayout().getLineBaseline(0) + lh * .28f;
        int from = Math.max(0, (int) ((getScrollY() - y) / lh)), n = getHeight() / lh + 2;
        for (int i = from; i < from + n; i++) c.drawLine(getScrollX(), y + i * lh, getScrollX() + getWidth(), y + i * lh, rule);
        super.onDraw(c);
    }
}
