package com.xiuming.xappliedclient.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import appeng.menu.me.common.GridInventoryEntry;

public final class XacRepoFilter
{
    private XacRepoFilter()
    {
    }

    public static void apply(List<GridInventoryEntry> view, List<GridInventoryEntry> pinnedRow, String searchString)
    {
        if (view == null || !XacConfig.isAvailable())
        {
            return;
        }

        rememberKeys(view);
        rememberKeys(pinnedRow);

        final Set<String> hidden = XacConfig.hiddenKeys();
        final Set<String> favorites = XacConfig.favoriteKeys();
        final boolean hidingEnabled = XacConfig.hidingEnabled();
        final boolean searchable = XacConfig.hideSearchable();
        final boolean searching = searchString != null && !searchString.isEmpty();
        final boolean rules = !XacConfig.hideRules().isEmpty();

        if (hidingEnabled && (!hidden.isEmpty() || rules))
        {
            removeHidden(view, hidden, searchable, searching);

            if (pinnedRow != null)
            {
                removeHidden(pinnedRow, hidden, searchable, searching);
            }
        }

        if (XacConfig.favoritesEnabled() && !favorites.isEmpty() && view.size() > 1)
        {
            final List<GridInventoryEntry> first = new ArrayList<GridInventoryEntry>(view.size());
            final List<GridInventoryEntry> rest = new ArrayList<GridInventoryEntry>(view.size());

            for (final GridInventoryEntry entry : view)
            {
                final String key = keyOf(entry);

                if (!key.isEmpty() && favorites.contains(key))
                {
                    first.add(entry);
                }
                else
                {
                    rest.add(entry);
                }
            }

            if (!first.isEmpty() && !rest.isEmpty())
            {
                view.clear();
                view.addAll(first);
                view.addAll(rest);
            }
        }
    }

    private static void rememberKeys(List<GridInventoryEntry> entries)
    {
        if (entries == null)
        {
            return;
        }

        for (final GridInventoryEntry entry : entries)
        {
            if (entry != null && entry.getWhat() != null)
            {
                XacResourceDisplay.remember(entry.getWhat());
            }
        }
    }

    private static void removeHidden(List<GridInventoryEntry> entries, Set<String> hidden, boolean searchable,
            boolean searching)
    {
        entries.removeIf(entry ->
        {
            if (entry == null || entry.getWhat() == null)
            {
                return false;
            }

            final String key = ResourceKeys.canonical(entry.getWhat());

            if (key.isEmpty())
            {
                return false;
            }

            final boolean ruleHidden = XacHiding.isRuleHidden(entry.getWhat());
            return !XacViewLogic.visible(key, hidden, ruleHidden, true, searchable, searching);
        });
    }

    private static String keyOf(GridInventoryEntry entry)
    {
        if (entry == null || entry.getWhat() == null)
        {
            return "";
        }

        return ResourceKeys.canonical(entry.getWhat());
    }
}
