package com.xiuming.xappliedclient.forge;

import java.util.LinkedHashMap;
import java.util.Map;

import com.xiuming.xappliedclient.XAppliedClient;
import com.xiuming.xappliedclient.client.ModNames;
import com.xiuming.xappliedclient.client.XacConfig;
import com.xiuming.xcore.forge.XCoreConfigScreen;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.forgespi.language.IModInfo;

@Mod(XAppliedClient.MOD_ID)
public final class XAppliedClientForge
{
    public XAppliedClientForge()
    {
        if (!isClient())
        {
            return;
        }

        try
        {
            XAppliedClient.LOG.open("X-AppliedClient");
            XacConfig.installScreenFactory((store, parent, titleKey) -> new XCoreConfigScreen(store, parent, titleKey));
            ModNames.install(XAppliedClientForge::collectModNames);
            XacConfig.init(FMLPaths.CONFIGDIR.get());
            ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> XacConfig.createScreen(parent)));
        }
        catch (Throwable error)
        {
            XAppliedClient.LOG.error("启动", "初始化", "客户端初始化失败", error);
        }

        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) ->
        {
            if (event.phase == TickEvent.Phase.END)
            {
                XacConfig.tickKeys(Minecraft.getInstance());
            }
        });
    }

    private static Map<String, String> collectModNames()
    {
        final Map<String, String> names = new LinkedHashMap<String, String>();

        for (final IModInfo info : ModList.get().getMods())
        {
            String display = info.getDisplayName();

            if (display == null || display.isBlank())
            {
                display = info.getModId();
            }

            names.put(info.getModId(), display.replaceAll("\u00a7.", ""));
        }

        return names;
    }

    private static boolean isClient()
    {
        try
        {
            return "CLIENT".equals(String.valueOf(FMLEnvironment.class.getField("dist").get(null)));
        }
        catch (ReflectiveOperationException absent)
        {
            return false;
        }
    }
}
