package com.xiuming.xappliedclient.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import com.xiuming.xappliedclient.XAppliedClient;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class ResourceKeys
{

    public static final String FLUID_PREFIX = "fluid:";

    private static final Set<String> IGNORED = Set.of("Damage", "RepairCost");
    private static final int CACHE_LIMIT = 16384;
    private static final Map<AEKey, String> CACHE = new ConcurrentHashMap<AEKey, String>();

    private ResourceKeys()
    {
    }

    public static String canonical(AEKey key)
    {
        if (key == null)
        {
            return "";
        }

        try
        {
            final String cached = CACHE.get(key);

            if (cached != null)
            {
                return cached;
            }

            final String computed = compute(key);

            if (CACHE.size() >= CACHE_LIMIT)
            {
                CACHE.clear();
            }

            CACHE.put(key, computed);
            return computed;
        }
        catch (Throwable error)
        {
            XAppliedClient.LOG.once("canonical-failed-" + key.getClass().getSimpleName(), "资源键", "降级",
                    "生成匹配键失败，使用降级格式: {}", String.valueOf(error));
            return fallback(key);
        }
    }

    public static void clearCache()
    {
        CACHE.clear();
    }

    private static String compute(AEKey key)
    {
        if (key instanceof AEItemKey item)
        {
            return itemCanonical(item);
        }

        if (key instanceof AEFluidKey)
        {
            return FLUID_PREFIX + key.getId();
        }

        final StringBuilder sb = new StringBuilder();
        sb.append(key.getType().getId()).append(':').append(key.getId());

        try
        {
            final CompoundTag tag = key.toTag();

            if (tag != null && !tag.isEmpty())
            {
                sb.append('|').append(sortedTag(tag));
            }
        }
        catch (Throwable ignored)
        {
            sb.append("|?");
        }

        return sb.toString();
    }

    private static String itemCanonical(AEItemKey item)
    {
        final ResourceLocation id = BuiltInRegistries.ITEM.getKey(item.getItem());
        final CompoundTag tag = item.getTag();

        if (tag == null || tag.isEmpty())
        {
            return id.toString();
        }

        final CompoundTag copy = tag.copy();

        for (final String ignored : IGNORED)
        {
            copy.remove(ignored);
        }

        if (copy.isEmpty())
        {
            return id.toString();
        }

        return id.toString() + '|' + sortedTag(copy);
    }

    private static String sortedTag(CompoundTag tag)
    {
        final TreeMap<String, Tag> sorted = new TreeMap<String, Tag>();

        for (final String key : tag.getAllKeys())
        {
            sorted.put(key, tag.get(key));
        }

        final StringBuilder sb = new StringBuilder("{");
        boolean first = true;

        for (final Map.Entry<String, Tag> entry : sorted.entrySet())
        {
            if (!first)
            {
                sb.append(',');
            }

            first = false;
            sb.append(entry.getKey()).append('=').append(entry.getValue());
        }

        return sb.append('}').toString();
    }

    private static String fallback(AEKey key)
    {
        try
        {
            if (key instanceof AEFluidKey)
            {
                return FLUID_PREFIX + key.getId();
            }

            if (key instanceof AEItemKey item)
            {
                return String.valueOf(BuiltInRegistries.ITEM.getKey(item.getItem()));
            }

            return key.getType().getId() + ":" + key.getId();
        }
        catch (Throwable ignored)
        {
            return "";
        }
    }
}
