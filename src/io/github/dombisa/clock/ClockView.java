package io.github.dombisa.clock;

import android.content.Context;
import android.graphics.*;
import android.text.format.DateFormat;
import android.view.View;
import java.util.Date;

/** Digits with an outline of the opposite colour, no background. */
class ClockView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean dark;

    ClockView(Context c, int size) {
        super(c);
        p.setTextSize(size);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        p.setStrokeWidth(Math.max(2f, size / 18f));
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    void setLuma(float luma) {
        // hysteresis: no flicker around the middle
        boolean d = dark ? luma > 0.42f : luma > 0.50f;
        if (d != dark) { dark = d; invalidate(); }
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension((int) p.measureText("00:00") + 12, (int) (p.getTextSize() * 1.2f));
    }

    @Override protected void onDraw(Canvas c) {
        String t = DateFormat.format(DateFormat.is24HourFormat(getContext()) ? "HH:mm" : "h:mm", new Date()).toString();
        float y = p.getTextSize();
        p.setStyle(Paint.Style.STROKE);
        p.setColor(dark ? 0x99FFFFFF : 0xB0000000);
        c.drawText(t, 6, y, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(dark ? Color.BLACK : Color.WHITE);
        c.drawText(t, 6, y, p);
    }
}
