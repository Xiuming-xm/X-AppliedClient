package com.xiuming.xappliedclient.client;

import com.xiuming.xcore.client.GuiDraw2D;

import net.minecraft.client.gui.GuiGraphics;

public final class TerminalMarks
{

    public static final int STAR_GOLD = 0xFFFFD24D;

    public static final int STAR_SHADOW = 0xD03A2A08;

    public static final int DIM_OVERLAY = 0x99000000;

    private static final float STAR_CENTER = 4.5F;
    private static final float SHADOW_OUTER = 4.3F;
    private static final float SHADOW_INNER = 1.85F;
    private static final float STAR_OUTER = 3.6F;
    private static final float STAR_INNER = 1.55F;

    private TerminalMarks()
    {
    }

    public static void dim(GuiGraphics graphics, float x, float y)
    {
        final GuiDraw2D draw = new GuiDraw2D(graphics);
        draw.roundedRect(x + 0.5F, y + 0.5F, 15.0F, 15.0F, 2.0F, DIM_OVERLAY);
    }

    public static void star(GuiGraphics graphics, float x, float y)
    {
        final GuiDraw2D draw = new GuiDraw2D(graphics);
        final float cx = x + STAR_CENTER;
        final float cy = y + STAR_CENTER;
        star(draw, cx, cy, SHADOW_OUTER, SHADOW_INNER, STAR_SHADOW);
        star(draw, cx, cy, STAR_OUTER, STAR_INNER, STAR_GOLD);
    }

    private static void star(GuiDraw2D draw, float cx, float cy, float outer, float inner, int argb)
    {
        final float[] ox = new float[5];
        final float[] oy = new float[5];
        final float[] ix = new float[5];
        final float[] iy = new float[5];

        for (int i = 0; i < 5; i++)
        {
            final double outerAngle = -Math.PI / 2.0D + i * (2.0D * Math.PI / 5.0D);
            final double innerAngle = outerAngle + Math.PI / 5.0D;
            ox[i] = cx + (float) (outer * Math.cos(outerAngle));
            oy[i] = cy + (float) (outer * Math.sin(outerAngle));
            ix[i] = cx + (float) (inner * Math.cos(innerAngle));
            iy[i] = cy + (float) (inner * Math.sin(innerAngle));
        }

        for (int i = 0; i < 5; i++)
        {
            draw.triangle(cx, cy, ox[i], oy[i], ix[i], iy[i], argb);
            draw.triangle(cx, cy, ix[i], iy[i], ox[(i + 1) % 5], oy[(i + 1) % 5], argb);
        }
    }
}
