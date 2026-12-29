package com.xiuming.xappliedclient.neoforge;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import com.xiuming.xappliedclient.XAppliedClient;
import com.xiuming.xappliedclient.client.ModNames;
import com.xiuming.xappliedclient.client.XacConfig;
import com.xiuming.xcore.neoforge.XCoreConfigScreen;

import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforgespi.language.IModInfo;

@Mod(XAppliedClient.MOD_ID)
public final class XAppliedClientNeoForge
{
    public XAppliedClientNeoForge(IEventBus modBus, ModContainer container)
    {
        if (!isClient())
        {
            return;
        }

        try
        {
            XAppliedClient.LOG.open("X-AppliedClient");
            XacConfig.installScreenFactory((store, parent, titleKey) -> new XCoreConfigScreen(store, parent, titleKey));
            ModNames.install(XAppliedClientNeoForge::collectModNames);
            XacConfig.init(FMLPaths.CONFIGDIR.get());

            container.registerExtensionPoint(IConfigScreenFactory.class,
                    (Supplier<IConfigScreenFactory>) () -> (mod, parent) -> XacConfig.createScreen(parent));
            XAppliedClient.LOG.info("模组菜单", "配置入口", "IConfigScreenFactory registered");
        }
        catch (Throwable error)
        {
            XAppliedClient.LOG.error("启动", "初始化", "客户端初始化失败", error);
        }

        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> XacConfig.tickKeys(Minecraft.getInstance()));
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
            final Class<?> environment = Class.forName("net.neoforged.fml.loading.FMLEnvironment");

            try
            {
                return "CLIENT".equals(String.valueOf(environment.getMethod("getDist").invoke(null)));
            }
            catch (NoSuchMethodException olderFml)
            {
                return "CLIENT".equals(String.valueOf(environment.getField("dist").get(null)));
            }
        }
        catch (ReflectiveOperationException absent)
        {
            return false;
        }
    }
}
