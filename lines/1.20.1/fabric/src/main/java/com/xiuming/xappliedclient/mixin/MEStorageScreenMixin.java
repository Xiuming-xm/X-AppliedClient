package com.xiuming.xappliedclient.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.Repo;
import com.xiuming.xappliedclient.client.TerminalViewAccess;

@Mixin(value = MEStorageScreen.class, remap = false)
public abstract class MEStorageScreenMixin implements TerminalViewAccess
{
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
}
