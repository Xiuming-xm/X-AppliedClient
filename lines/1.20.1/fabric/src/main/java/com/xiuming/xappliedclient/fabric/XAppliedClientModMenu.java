package com.xiuming.xappliedclient.fabric;

import com.xiuming.xappliedclient.client.XacConfig;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

import net.minecraft.client.gui.screens.Screen;

public final class XAppliedClientModMenu implements ModMenuApi
{
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory()
    {
        return (Screen parent) -> XacConfig.createScreen(parent);
    }
}
