package com.xiuming.xappliedclient.client;

import java.util.ArrayList;
import java.util.List;

import com.xiuming.xappliedclient.XAppliedClient;
import com.xiuming.xcore.config.ConfigStore;
import com.xiuming.xcore.config.OptionValue;

import appeng.menu.me.common.GridInventoryEntry;
import net.minecraft.client.Minecraft;

public final class XacToggles
{
    private XacToggles()
    {
    }

    public static void toggleFavorite()
    {
        toggle(XacConfig.FAVORITES_LIST, true);
    }

    public static void toggleHidden()
    {
        toggle(XacConfig.HIDING_LIST, false);
    }

    private static void toggle(String optionId, boolean favorite)
    {
        final ConfigStore store = XacConfig.store();

        if (store == null)
        {
            return;
        }

        final GridInventoryEntry hovered = TerminalHover.hoveredEntry(Minecraft.getInstance());

        if (hovered == null || hovered.getWhat() == null)
        {
            return;
        }

        final String key = ResourceKeys.canonical(hovered.getWhat());

        if (key == null || key.isEmpty())
        {
            return;
        }

        XacResourceDisplay.remember(hovered.getWhat());

        final List<String> next = new ArrayList<String>(store.get(optionId).asList());
        final boolean removed = next.removeIf(key::equals);

        if (!removed)
        {
            next.add(key);
        }

        store.set(optionId, OptionValue.ofStringList(next));
        store.flush();
        XAppliedClient.LOG.info(favorite ? "收藏" : "隐藏", removed ? "移出列表" : "加入列表",
                "key={} size={}", key, next.size());
    }
}
