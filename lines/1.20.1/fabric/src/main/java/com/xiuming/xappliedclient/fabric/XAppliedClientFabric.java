package com.xiuming.xappliedclient.fabric;

import java.util.LinkedHashMap;
import java.util.Map;

import com.xiuming.xappliedclient.XAppliedClient;
import com.xiuming.xappliedclient.client.ModNames;
import com.xiuming.xappliedclient.client.XacConfig;
import com.xiuming.xcore.fabric.XCoreConfigScreen;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;

public final class XAppliedClientFabric implements ClientModInitializer
{
    @Override
    public void onInitializeClient()
    {
        try
        {
            XAppliedClient.LOG.open("X-AppliedClient");
            XacConfig.installScreenFactory((store, parent, titleKey) -> new XCoreConfigScreen(store, parent, titleKey));
            ModNames.install(XAppliedClientFabric::collectModNames);
            XacConfig.init(FabricLoader.getInstance().getConfigDir());
        }
        catch (Throwable error)
        {
            XAppliedClient.LOG.error("启动", "初始化", "客户端初始化失败", error);
        }

        ClientTickEvents.END_CLIENT_TICK.register(client -> XacConfig.tickKeys(client));
    }

    private static Map<String, String> collectModNames()
    {
        final Map<String, String> names = new LinkedHashMap<String, String>();

        for (final ModContainer mod : FabricLoader.getInstance().getAllMods())
        {
            final ModMetadata metadata = mod.getMetadata();
            names.put(metadata.getId(), metadata.getName().replaceAll("\u00a7.", ""));
        }

        return names;
    }
}
