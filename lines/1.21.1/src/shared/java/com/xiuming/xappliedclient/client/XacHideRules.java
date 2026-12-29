package com.xiuming.xappliedclient.client;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

public final class XacHideRules
{
    private final Set<String> tagIds;
    private final Set<String> modIds;
    private final Set<String> whitelist;

    public XacHideRules(Set<String> tagIds, Set<String> modIds, Set<String> whitelist)
    {
        this.tagIds = normalizeTags(tagIds);
        this.modIds = normalize(modIds);
        this.whitelist = normalize(whitelist);
    }

    public static XacHideRules empty()
    {
        return new XacHideRules(Set.of(), Set.of(), Set.of());
    }

    public boolean isEmpty()
    {
        return this.tagIds.isEmpty() && this.modIds.isEmpty();
    }

    public int tagCount()
    {
        return this.tagIds.size();
    }

    public int modCount()
    {
        return this.modIds.size();
    }

    public int whitelistCount()
    {
        return this.whitelist.size();
    }

    public boolean ruleHidden(String itemId, String namespace, boolean item, Predicate<String> hasTag)
    {
        return this.ruleHidden(itemId, namespace == null || namespace.isEmpty() ? Set.<String>of() : Set.of(namespace),
                item, hasTag);
    }

    public boolean ruleHidden(String itemId, Collection<String> namespaces, boolean item, Predicate<String> hasTag)
    {
        if (item && itemId != null && this.whitelist.contains(itemId))
        {
            return false;
        }

        if (namespaces != null && !this.modIds.isEmpty())
        {
            for (final String namespace : namespaces)
            {
                if (namespace != null && !namespace.isEmpty() && this.modIds.contains(namespace))
                {
                    return true;
                }
            }
        }

        if (item && hasTag != null && !this.tagIds.isEmpty())
        {
            for (final String tag : this.tagIds)
            {
                if (hasTag.test(tag))
                {
                    return true;
                }
            }
        }

        return false;
    }

    private static Set<String> normalize(Set<String> values)
    {
        if (values == null || values.isEmpty())
        {
            return Set.of();
        }

        final Set<String> out = new HashSet<String>();

        for (final String value : values)
        {
            if (value != null && !value.isBlank())
            {
                out.add(value.trim());
            }
        }

        return Set.copyOf(out);
    }

    private static Set<String> normalizeTags(Set<String> values)
    {
        if (values == null || values.isEmpty())
        {
            return Set.of();
        }

        final Set<String> out = new HashSet<String>();

        for (final String value : values)
        {
            if (value == null)
            {
                continue;
            }

            String tag = value.trim();

            if (tag.startsWith("#"))
            {
                tag = tag.substring(1);
            }

            if (!tag.isEmpty())
            {
                out.add(tag);
            }
        }

        return Set.copyOf(out);
    }
}
