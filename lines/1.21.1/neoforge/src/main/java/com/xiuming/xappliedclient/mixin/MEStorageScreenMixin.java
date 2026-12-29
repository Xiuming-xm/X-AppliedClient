package com.xiuming.xappliedclient.mixin;

import java.util.Set;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.Repo;
import appeng.client.gui.me.common.RepoSlot;
import appeng.menu.me.common.GridInventoryEntry;
import com.xiuming.xappliedclient.client.ResourceKeys;
import com.xiuming.xappliedclient.client.TerminalMarks;
import com.xiuming.xappliedclient.client.TerminalViewAccess;
import com.xiuming.xappliedclient.client.XacConfig;
import com.xiuming.xappliedclient.client.XacHiding;
import com.xiuming.xappliedclient.client.XacResourceDisplay;
import com.xiuming.xappliedclient.client.XacViewLogic;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;

@Mixin(value = MEStorageScreen.class, remap = false)
public abstract class MEStorageScreenMixin implements TerminalViewAccess
{

    @Unique
    private static final float XAC_MARK_Z = 300.0F;

    @Shadow
    @Final
    protected Repo repo;

    @Override
    @Unique
    public void xacRefreshTerminalView()
    {
        if (this.repo != null)
        {
            this.repo.updateView();
        }
    }

    @Override
    @Unique
    public boolean xacTerminalSearching()
    {
        if (this.repo == null)
        {
            return false;
        }

        final String search = this.repo.getSearchString();
        return search != null && !search.isEmpty();
    }

    @Inject(method = "renderSlot(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;)V",
            at = @At("TAIL"))
    private void xacRenderSlotMarks(GuiGraphics graphics, Slot slot, CallbackInfo ci)
    {
        if (!XacConfig.isAvailable() || !(slot instanceof RepoSlot repoSlot))
        {
            return;
        }

        final GridInventoryEntry entry = repoSlot.getEntry();

        if (entry == null || entry.getWhat() == null)
        {
            return;
        }

        final String key = ResourceKeys.canonical(entry.getWhat());

        if (key.isEmpty())
        {
            return;
        }

        XacResourceDisplay.remember(entry.getWhat());

        final Set<String> favorites = XacConfig.favoriteKeys();
        final boolean hidden = XacHiding.isHidden(key, entry.getWhat());
        final boolean dim = XacViewLogic.dimmed(hidden, favorites.contains(key),
                XacConfig.hidingEnabled(), XacConfig.hideSearchable(), this.xacTerminalSearching());
        final boolean star = XacViewLogic.starred(key, favorites);

        if (!dim && !star)
        {
            return;
        }

        final PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(0.0F, 0.0F, XAC_MARK_Z);

        if (dim)
        {
            TerminalMarks.dim(graphics, slot.x, slot.y);
        }

        if (star)
        {
            TerminalMarks.star(graphics, slot.x, slot.y);
        }

        pose.popPose();
    }
}
