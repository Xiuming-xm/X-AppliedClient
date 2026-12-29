package com.xiuming.xappliedclient.client;

import appeng.api.stacks.AEKey;
import appeng.client.gui.me.common.RepoSlot;
import appeng.menu.me.common.GridInventoryEntry;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

public final class TerminalHover
{
    private TerminalHover()
    {
    }

    public static GridInventoryEntry hoveredEntry(Minecraft mc)
    {
        if (mc == null || mc.getWindow() == null || mc.mouseHandler == null)
        {
            return null;
        }

        final Screen screen = mc.screen;

        if (!(screen instanceof AbstractContainerScreen<?> container) || !(container instanceof GuiOrigin origin))
        {
            return null;
        }

        final double scaledX = mc.mouseHandler.xpos() * (double) mc.getWindow().getGuiScaledWidth()
                / (double) mc.getWindow().getScreenWidth();
        final double scaledY = mc.mouseHandler.ypos() * (double) mc.getWindow().getGuiScaledHeight()
                / (double) mc.getWindow().getScreenHeight();
        final double localX = scaledX - origin.xacGuiLeft();
        final double localY = scaledY - origin.xacGuiTop();

        for (final Slot slot : container.getMenu().slots)
        {
            if (!(slot instanceof RepoSlot repoSlot))
            {
                continue;
            }

            if (localX >= slot.x && localX < slot.x + 16 && localY >= slot.y && localY < slot.y + 16)
            {
                return repoSlot.getEntry();
            }
        }

        return null;
    }

    public static AEKey hoveredKey(Minecraft mc)
    {
        final GridInventoryEntry entry = hoveredEntry(mc);
        return entry == null ? null : entry.getWhat();
    }
}
