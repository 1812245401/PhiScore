package com.phigros.scoreeditor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;

/**
 * A calm, hardware-accelerated backdrop made from broad colour fields. Android 12+
 * blurs the fields once at the surface level, which keeps scrolling smooth while
 * giving translucent cards something soft and dimensional to refract.
 */
final class LiquidBackdropView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private Shader baseShader;
    private Shader blueGlow;
    private Shader violetGlow;
    private Shader aquaGlow;
    private Shader roseGlow;

    LiquidBackdropView(Context context) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        if (Build.VERSION.SDK_INT >= 31) {
            float radius = 44f * getResources().getDisplayMetrics().density;
            setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        baseShader = new LinearGradient(
            0f,
            0f,
            width,
            height,
            new int[]{
                Color.rgb(250, 252, 255),
                Color.rgb(238, 245, 252),
                Color.rgb(247, 244, 251)
            },
            new float[]{0f, 0.56f, 1f},
            Shader.TileMode.CLAMP
        );
        blueGlow = radial(width * 0.16f, height * 0.10f, width * 0.58f,
            Color.argb(104, 74, 165, 255));
        violetGlow = radial(width * 0.92f, height * 0.28f, width * 0.48f,
            Color.argb(82, 154, 119, 255));
        aquaGlow = radial(width * 0.68f, height * 0.84f, width * 0.60f,
            Color.argb(58, 54, 222, 199));
        roseGlow = radial(width * 0.06f, height * 0.72f, width * 0.42f,
            Color.argb(54, 255, 145, 184));
    }

    private static Shader radial(float centerX, float centerY, float radius, int color) {
        return new RadialGradient(
            centerX,
            centerY,
            radius,
            new int[]{color, withAlpha(color, (color >>> 24) / 2), Color.TRANSPARENT},
            new float[]{0f, 0.52f, 1f},
            Shader.TileMode.CLAMP
        );
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(
            Math.max(0, Math.min(255, alpha)),
            Color.red(color),
            Color.green(color),
            Color.blue(color)
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(baseShader);
        canvas.drawRect(0f, 0f, getWidth(), getHeight(), paint);

        paint.setShader(blueGlow);
        canvas.drawRect(0f, 0f, getWidth(), getHeight(), paint);
        paint.setShader(violetGlow);
        canvas.drawRect(0f, 0f, getWidth(), getHeight(), paint);
        paint.setShader(aquaGlow);
        canvas.drawRect(0f, 0f, getWidth(), getHeight(), paint);
        paint.setShader(roseGlow);
        canvas.drawRect(0f, 0f, getWidth(), getHeight(), paint);

        paint.setShader(null);
        paint.setColor(Color.argb(34, 255, 255, 255));
        canvas.drawRect(0f, 0f, getWidth(), getHeight(), paint);
    }
}
