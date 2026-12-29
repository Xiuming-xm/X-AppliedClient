package com.xiuming.xappliedclient.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class XacViewLogic
{
    private XacViewLogic()
    {
    }

    public static List<String> pinnedFirst(List<String> keys, boolean favoritesEnabled, Set<String> favorites)
    {
        final List<String> out = new ArrayList<String>(keys.size());

        if (!favoritesEnabled || favorites == null || favorites.isEmpty())
        {
            out.addAll(keys);
            return out;
        }

        final List<String> rest = new ArrayList<String>(keys.size());

        for (final String key : keys)
        {
            if (key != null && favorites.contains(key))
            {
                out.add(key);
            }
            else
            {
                rest.add(key);
            }
        }

        out.addAll(rest);
        return out;
    }

    public static boolean hidingReveals(boolean hidingEnabled, boolean searchable, boolean searching)
    {
        return !hidingEnabled || (searchable && searching);
    }

    public static boolean visible(boolean hiddenEntry, boolean hidingEnabled, boolean searchable, boolean searching)
    {
        if (!hiddenEntry)
        {
            return true;
        }

        return hidingReveals(hidingEnabled, searchable, searching);
    }

    public static boolean visible(String key, Set<String> hidden, boolean hidingEnabled, boolean searchable,
            boolean searching)
    {
        if (hidden == null || key == null || !hidden.contains(key))
        {
            return true;
        }

        return hidingReveals(hidingEnabled, searchable, searching);
    }

    public static boolean visible(String key, Set<String> hidden, boolean ruleHidden, boolean hidingEnabled,
            boolean searchable, boolean searching)
    {
        final boolean hiddenEntry = ruleHidden || (hidden != null && key != null && hidden.contains(key));
        return visible(hiddenEntry, hidingEnabled, searchable, searching);
    }

    public static boolean dimmed(boolean hiddenEntry, boolean favorite, boolean hidingEnabled, boolean searchable,
            boolean searching)
    {
        if (!hiddenEntry)
        {
            return false;
        }

        if (!hidingEnabled)
        {
            return !favorite;
        }

        return searchable && searching;
    }

    public static boolean dimmed(String key, Set<String> hidden, Set<String> favorites, boolean hidingEnabled,
            boolean searchable, boolean searching)
    {
        if (hidden == null || key == null || !hidden.contains(key))
        {
            return false;
        }

        return dimmed(true, favorites != null && favorites.contains(key), hidingEnabled, searchable, searching);
    }

    public static boolean dimmed(String key, Set<String> hidden, boolean ruleHidden, Set<String> favorites,
            boolean hidingEnabled, boolean searchable, boolean searching)
    {
        final boolean hiddenEntry = ruleHidden || (hidden != null && key != null && hidden.contains(key));
        return dimmed(hiddenEntry, favorites != null && key != null && favorites.contains(key), hidingEnabled,
                searchable, searching);
    }

    public static boolean starred(String key, Set<String> favorites)
    {
        return favorites != null && key != null && favorites.contains(key);
    }
}
