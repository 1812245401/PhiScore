package com.phigros.scoreeditor;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Brushed metal under one fixed studio light. Only the centre label varies. */
final class DiscView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Shader foil = new SweepGradient(24, 24, new int[]{
        0xFF839DBA, 0xFFCDE4FC, 0xFFFFFFFF, 0xFFCCD9F1, 0xFF8191BC,
        0xFF839DBA, 0xFFD8EDFD, 0xFFFFFFFF, 0xFFD1DAF5, 0xFF7D98B3, 0xFF839DBA
    }, new float[]{0,.07f,.125f,.19f,.33f,.5f,.57f,.625f,.69f,.83f,1});
    private int tone;

    DiscView(Context context) { super(context); }

    void bind(int tint) {
        if (tone == tint) return;
        tone = tint;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        c.scale(getWidth()/48f,getHeight()/48f);

        p.setStyle(Paint.Style.FILL);
        p.setShader(foil);
        c.drawCircle(24,24,23,p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(.38f);
        p.setColor(0x5567777F);
        c.drawCircle(24,24,23,p);
        p.setColor(0x75FFFFFF);
        for(int r=10;r<23;r+=2) c.drawCircle(24,24,r,p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFCFCF9);
        c.drawCircle(24,24,9,p);
        p.setColor(tone);
        c.drawCircle(24,24,8,p);
        p.setColor(Color.WHITE);
        c.drawCircle(24,24,2.3f,p);
    }
}
