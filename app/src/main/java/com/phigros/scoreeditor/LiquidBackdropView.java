package com.phigros.scoreeditor;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Reflected studio lights on a swept figure-eight. Draw the rear arc first. */
final class LiquidBackdropView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private Bitmap art;
    private final boolean header;
    private final RectF bounds = new RectF();

    LiquidBackdropView(Context context) {
        this(context, false);
    }

    LiquidBackdropView(Context context, boolean header) {
        super(context);
        this.header = header;
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        if (w == 0 || h == 0) return;
        if (!header) {
            art = Bitmap.createBitmap(180, 280, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(art);
            c.drawColor(0xFFF5F7FD);
            glow(c, 8, 16, 135, 0xFFBFE5FF);
            glow(c, 143, 23, 111, 0xFFDED9FF);
            glow(c, 175, 130, 118, 0xFFE2F5FF);
            glow(c, 5, 215, 120, 0xFFEAE5FF);
            glow(c, 164, 273, 88, 0xFFD6F6FF);
        } else {
            art = Bitmap.createBitmap(960, 400, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(art);
            c.translate(480, 202);
            c.rotate(-7);
            glow(c, -25, 14, 175, 0x334A68B6);
            int[] ramp = {0xFF536EC9,0xFFB0CCFF,0xFFFFFFFF,0xFFCAFAFF,0xFF68B8FF,
                0xFF3F62CA,0xFFB1AAFF,0xFFFCE4FF,0xFFFFFFFF,0xFF777BCA};
            float[] stops = {0,.045f,.09f,.18f,.37f,.6f,.8f,.93f,.97f,1};
            // One continuous sweep. Cross-section width changes with the twist.
            paint.setShader(new LinearGradient(0,-1,0,1,ramp,stops,Shader.TileMode.CLAMP));
            for (int i = 0; i <= 1360; i++) {
                double t = -Math.PI + 2*Math.PI*i/1360;
                float x = 333*(float)Math.cos(t), y = 107*(float)Math.sin(2*t);
                float dx = -333*(float)Math.sin(t), dy = 214*(float)Math.cos(2*t);
                float angle = (float)Math.toDegrees(Math.atan2(dy, dx));
                float r = 44 + 17*(float)Math.sin(3*t+.35);
                c.save();
                c.translate(x,y);
                c.rotate(angle);
                c.scale(1,r);
                c.drawRect(-2.5f,-1,2.5f,1,paint);
                c.restore();
            }
        }
        paint.setShader(null);
        bounds.set(0,0,w,h);
        if (header) {
            float size = Math.min(h*2.4f, w*.49f);
            float mid = w*.52f, y = h*.5f;
            bounds.set(mid-size/2,y-size/4.8f,mid+size/2,y+size/4.8f);
        }
    }

    private void glow(Canvas c,float x,float y,float r,int color) {
        paint.setShader(new RadialGradient(x,y,r,color,color & 0xffffff,Shader.TileMode.CLAMP));
        c.drawCircle(x,y,r,paint);
    }

    @Override protected void onDraw(Canvas canvas) {
        if (art != null) canvas.drawBitmap(art,null,bounds,paint);
    }
}
