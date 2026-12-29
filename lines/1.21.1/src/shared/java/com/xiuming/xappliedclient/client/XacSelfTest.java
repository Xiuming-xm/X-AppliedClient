package com.xiuming.xappliedclient.client;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;

import com.xiuming.xappliedclient.XAppliedClient;
import com.xiuming.xappliedclient.client.XacListScreen.Mode;
import com.xiuming.xcore.config.ConfigStore;
import com.xiuming.xcore.config.OptionValue;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;

public final class XacSelfTest
{
    private static final boolean ENABLED = Boolean.getBoolean("xappliedclient.selftest");
    private static final String MARKER = "[XAC-SELFTEST] DONE";
    private static int ticks;
    private static int ok;
    private static int fail;
    private static boolean started;

    private XacSelfTest()
    {
    }

    public static void onTick(Minecraft mc)
    {
        if (!ENABLED || started || mc == null || mc.screen == null || !(mc.screen instanceof TitleScreen))
        {
            return;
        }

        if (++ticks < 20)
        {
            return;
        }

        started = true;

        try
        {
            run(mc);
        }
        catch (Throwable error)
        {
            fail++;
            System.out.println("[XAC-SELFTEST] FAIL exception " + error);
            error.printStackTrace();
        }

        System.out.println(MARKER + " ok=" + ok + " fail=" + fail);
        XAppliedClient.LOG.info("自检", "完成", "ok={} fail={}", ok, fail);
    }

    private static void run(Minecraft mc)
    {
        final Screen title = mc.screen;
        System.out.println("[XAC-SELFTEST] info language=" + mc.options.languageCode
                + " resolvedTitle=" + net.minecraft.locale.Language.getInstance().getOrDefault("xappliedclient.config.title")
                + " screen=" + (title == null ? "null" : title.getClass().getName()));
        check("config available", XacConfig.isAvailable());
        check("config store present", XacConfig.store() != null);
        check("config file schema readable", XacConfigSchemaProbe.schemaOk());

        final Screen config = XacConfig.createScreen(title);
        check("config screen created", config != null && config != title
                && config.getClass().getName().contains("XCoreConfigScreen"));
        check("config screen title", config != null && isTranslated(com.xiuming.xcore.config.ConfigText.resolve("xappliedclient.config.title"),
                "xappliedclient.config.title"));
        check("config label resolves", isTranslated(com.xiuming.xcore.config.ConfigText.resolve("xappliedclient.config.hiding.enabled.label"),
                "xappliedclient.config.hiding.enabled.label"));
        check("own lang resolves", isTranslated(XacLang.text("xappliedclient.config.title"), "xappliedclient.config.title"));
        mc.setScreen(config);
        check("config screen shown", mc.screen == config);

        final ConfigStore store = XacConfig.store();

        if (store != null)
        {
            XacListScreen.open(store, Mode.HIDING);
            check("hiding list screen shown", mc.screen instanceof XacListScreen);
            check("hiding list title", mc.screen != null
                    && isTranslated(mc.screen.getTitle().getString(), "xappliedclient.list.title.hiding"));
            XacListScreen.open(store, Mode.FAVORITES);
            check("favorites list screen shown", mc.screen instanceof XacListScreen);
            check("favorites list title", mc.screen != null
                    && isTranslated(mc.screen.getTitle().getString(), "xappliedclient.list.title.favorites"));
        }

        mc.setScreen(title);
        check("title screen restored", mc.screen == title);

        check("ae2 Repo present", classPresent("appeng.client.gui.me.common.Repo"));
        check("ae2 MEStorageScreen present", classPresent("appeng.client.gui.me.common.MEStorageScreen"));
        check("Repo.updateView mixin (before listener)", hasDeclaredMethod("appeng.client.gui.me.common.Repo", "xacApplyBeforeListener"));
        check("Repo.updateView mixin (return)", hasDeclaredMethod("appeng.client.gui.me.common.Repo", "xacApplyOnReturn"));
        check("MEStorageScreen TerminalViewAccess mixin", hasDeclaredMethod("appeng.client.gui.me.common.MEStorageScreen", "xacRefreshTerminalView")
                && hasDeclaredMethod("appeng.client.gui.me.common.MEStorageScreen", "xacTerminalSearching"));

        final boolean marks = hasDeclaredMethod("appeng.client.gui.me.common.MEStorageScreen", "xacRenderSlotMarks")
                || hasDeclaredMethod("net.minecraft.client.gui.screens.inventory.AbstractContainerScreen", "xacRenderSlotMarks")
                || hasDeclaredMethod("net.minecraft.class_465", "xacRenderSlotMarks");
        check("slot marks mixin applied", marks);

        final AEKey diamond = AEItemKey.of(Items.DIAMOND);
        final AEKey water = AEFluidKey.of(Fluids.WATER);
        check("canonical item", "minecraft:diamond".equals(ResourceKeys.canonical(diamond)));
        check("canonical fluid", "fluid:minecraft:water".equals(ResourceKeys.canonical(water)));
        check("canonical stable", ResourceKeys.canonical(diamond).equals(ResourceKeys.canonical(AEItemKey.of(Items.DIAMOND))));
        check("display resolve item", XacResourceDisplay.resolve("minecraft:diamond").id.equals("minecraft:diamond"));
        check("display resolve fluid", XacResourceDisplay.resolve("fluid:minecraft:water").name != null
                && !XacResourceDisplay.resolve("fluid:minecraft:water").name.isBlank());
        check("display fallback", "modid:thing".equals(XacResourceDisplay.resolve("modid:thing").name));

        final XacHideRules rules = new XacHideRules(Set.of("c:ores"), Set.of("minecraft"), Set.of("minecraft:diamond_ore"));
        check("rules mod hit", rules.ruleHidden("minecraft:diamond", List.of("minecraft"), true, tag -> false));
        check("rules whitelist exempts mod", !rules.ruleHidden("minecraft:diamond_ore", List.of("minecraft"), true, tag -> false));
        check("rules tag hit", rules.ruleHidden("minecraft:coal_ore", List.of("minecraft"), true, tag -> "c:ores".equals(tag)));
        check("rules mod namespace hits non-item", rules.ruleHidden("minecraft:water", List.of("minecraft"), false, tag -> false));
        check("rules tag ignored for non-item", !rules.ruleHidden("minecraft:water", List.of("othermod"), false, tag -> "c:ores".equals(tag)));

        if (store != null && XacConfig.isAvailable())
        {
            store.set(XacConfig.HIDING_MODS, OptionValue.ofStringList(List.of("minecraft")));
            store.set(XacConfig.HIDING_WHITELIST, OptionValue.ofStringList(List.of("minecraft:diamond_ore")));
            store.flush();
            final XacHideRules projected = XacConfig.hideRules();
            check("store projected mods", projected.modCount() == 1 && projected.ruleHidden("minecraft:diamond",
                    List.of("minecraft"), true, tag -> false));
            check("store projected whitelist", projected.whitelistCount() == 1
                    && !projected.ruleHidden("minecraft:diamond_ore", List.of("minecraft"), true, tag -> false));
            store.set(XacConfig.HIDING_MODS, OptionValue.ofStringList(List.of()));
            store.set(XacConfig.HIDING_WHITELIST, OptionValue.ofStringList(List.of()));
            store.flush();
            check("store cleared", XacConfig.hideRules().isEmpty());
        }

        try
        {
            XacConfig.tickKeys(mc);
            check("key bindings tick", true);
        }
        catch (Throwable error)
        {
            check("key bindings tick", false);
        }
    }

    private static boolean isTranslated(String title, String key)
    {
        return title != null && !title.isEmpty() && !title.equals(key) && !title.contains(key);
    }

    private static void check(String name, boolean condition)
    {
        if (condition)
        {
            ok++;
        }
        else
        {
            fail++;
        }

        System.out.println("[XAC-SELFTEST] " + (condition ? "OK " : "FAIL ") + name);
    }

    private static boolean classPresent(String name)
    {
        try
        {
            Class.forName(name, false, XacSelfTest.class.getClassLoader());
            return true;
        }
        catch (Throwable error)
        {
            return false;
        }
    }

    private static boolean hasDeclaredMethod(String className, String methodName)
    {
        try
        {
            final Class<?> type = Class.forName(className, false, XacSelfTest.class.getClassLoader());

            for (final Method method : type.getDeclaredMethods())
            {

                if (method.getName().contains(methodName))
                {
                    return true;
                }
            }

            return false;
        }
        catch (Throwable error)
        {
            return false;
        }
    }
}
