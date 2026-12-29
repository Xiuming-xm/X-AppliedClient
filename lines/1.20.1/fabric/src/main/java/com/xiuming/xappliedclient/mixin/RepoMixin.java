package com.xiuming.xappliedclient.mixin;

import java.util.ArrayList;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import appeng.client.gui.me.common.Repo;
import appeng.menu.me.common.GridInventoryEntry;
import com.xiuming.xappliedclient.client.XacRepoFilter;

@Mixin(value = Repo.class, remap = false)
public abstract class RepoMixin
{
    @Shadow
    @Final
    private ArrayList<GridInventoryEntry> view;

    @Shadow
    @Final
    private ArrayList<GridInventoryEntry> pinnedRow;

    @Shadow
    public abstract String getSearchString();

    @Inject(method = "updateView", at = @At(value = "INVOKE", target = "Ljava/lang/Runnable;run()V"))
    private void xacApplyBeforeListener(CallbackInfo ci)
    {
        XacRepoFilter.apply(this.view, this.pinnedRow, this.getSearchString());
    }

    @Inject(method = "updateView", at = @At("RETURN"))
    private void xacApplyOnReturn(CallbackInfo ci)
    {
        XacRepoFilter.apply(this.view, this.pinnedRow, this.getSearchString());
    }
}
