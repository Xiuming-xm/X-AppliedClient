package com.xiuming.xappliedclient.client;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import appeng.api.client.AEKeyRendering;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.AEKeyTypes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;

public final class XacResourceDisplay
{
    private static final int CACHE_LIMIT = 16384;
    private static final Map<String, Entry> RESOLVED = new ConcurrentHashMap<String, Entry>();
    private static final Map<String, AEKey> KEYS = new ConcurrentHashMap<String, AEKey>();

    private XacResourceDisplay()
    {
    }

    public static void remember(AEKey key)
    {
        if (key == null)
        {
            return;
        }

        try
        {
            final String canonical = ResourceKeys.canonical(key);

            if (canonical.isEmpty())
            {
                return;
            }

            if (KEYS.size() >= CACHE_LIMIT * 2)
            {
                KEYS.clear();
            }

            KEYS.put(canonical, key);
            RESOLVED.remove(canonical);
        }
        catch (Throwable ignored)
        {
        }
    }

    public static Entry resolve(String raw)
    {
        final String key = raw == null ? "" : raw;
        final Entry cached = RESOLVED.get(key);

        if (cached != null)
        {
            return cached;
        }

        Entry entry;

        try
        {
            entry = compute(key);
        }
        catch (Throwable error)
        {
            entry = fallback(key);
        }

        if (RESOLVED.size() >= CACHE_LIMIT)
        {
            RESOLVED.clear();
        }

        RESOLVED.put(key, entry);
        return entry;
    }

    public static Entry tag(String tagId)
    {
        final String id = tagId == null ? "" : tagId.replaceFirst("^#+", "");
        return new Entry(tagId == null ? "" : tagId, "#" + id, "#" + id,
                lower("#" + id + " " + id), new ItemStack(Items.NAME_TAG), null);
    }

    public static Entry mod(String modId, String displayName)
    {
        final String id = modId == null ? "" : modId;
        final String name = displayName == null || displayName.isBlank() ? id : displayName;
        return new Entry(id, name, id, lower(name + " " + id), new ItemStack(Items.BARRIER), null);
    }

    private static Entry compute(String raw)
    {
        if (raw.isEmpty())
        {
            return fallback(raw);
        }

        if (raw.startsWith("#"))
        {
            return tag(raw.substring(1));
        }

        final AEKey remembered = KEYS.get(raw);

        if (remembered != null)
        {
            return fromKey(raw, remembered);
        }

        if (raw.startsWith(ResourceKeys.FLUID_PREFIX))
        {
            final Entry fluid = resolveFluid(raw);

            if (fluid != null)
            {
                return fluid;
            }
        }

        final int bar = raw.indexOf('|');
        final String base = bar < 0 ? raw : raw.substring(0, bar);
        final ResourceLocation itemId = ResourceLocation.tryParse(base);

        if (itemId != null && BuiltInRegistries.ITEM.keySet().contains(itemId))
        {
            final Item item = BuiltInRegistries.ITEM.get(itemId);

            if (item != null && item != Items.AIR)
            {
                final ItemStack stack = new ItemStack(item);
                final String name = stack.getHoverName().getString();
                return new Entry(raw, name == null || name.isBlank() ? raw : name, raw,
                        lower(name + " " + raw), stack, null);
            }
        }

        if (bar < 0)
        {
            final AEKey parsed = parseGeneric(raw);

            if (parsed != null)
            {
                return fromKey(raw, parsed);
            }
        }

        return fallback(raw);
    }

    private static Entry resolveFluid(String raw)
    {
        final String idText = raw.substring(ResourceKeys.FLUID_PREFIX.length());
        final ResourceLocation id = ResourceLocation.tryParse(idText);

        if (id == null || !BuiltInRegistries.FLUID.keySet().contains(id))
        {
            return null;
        }

        final Fluid fluid = BuiltInRegistries.FLUID.get(id);

        if (fluid == null)
        {
            return null;
        }

        try
        {
            final AEFluidKey key = AEFluidKey.of(fluid);

            if (key != null)
            {
                return fromKey(raw, key);
            }
        }
        catch (Throwable ignored)
        {
        }

        return null;
    }

    private static Entry fromKey(String raw, AEKey key)
    {
        String name = raw;

        try
        {
            final String display = key.getDisplayName().getString();

            if (display != null && !display.isBlank())
            {
                name = display;
            }
        }
        catch (Throwable ignored)
        {
        }

        ItemStack icon = new ItemStack(Items.BARRIER);

        if (key instanceof AEItemKey itemKey)
        {
            try
            {
                final ItemStack stack = itemKey.getReadOnlyStack();

                if (!stack.isEmpty())
                {
                    icon = stack;
                }
            }
            catch (Throwable ignored)
            {
            }
        }

        return new Entry(raw, name, raw, lower(name + " " + raw), icon, key);
    }

    private static AEKey parseGeneric(String raw)
    {
        final HolderLookup.Provider provider = provider();

        if (provider == null)
        {
            return null;
        }

        final int first = raw.indexOf(':');

        if (first <= 0)
        {
            return null;
        }

        for (int i = raw.indexOf(':', first + 1); i > 0; i = raw.indexOf(':', i + 1))
        {
            final ResourceLocation typeId = ResourceLocation.tryParse(raw.substring(0, i));

            if (typeId == null)
            {
                continue;
            }

            final AEKeyType type = AEKeyTypes.get(typeId);

            if (type == null)
            {
                continue;
            }

            try
            {
                final CompoundTag tag = new CompoundTag();
                tag.putString("id", raw.substring(i + 1));
                final AEKey key = type.loadKeyFromTag(provider, tag);

                if (key != null)
                {
                    return key;
                }
            }
            catch (Throwable ignored)
            {
            }
        }

        return null;
    }

    private static HolderLookup.Provider provider()
    {
        final Minecraft mc = Minecraft.getInstance();

        if (mc == null)
        {
            return null;
        }

        if (mc.level != null)
        {
            return mc.level.registryAccess();
        }

        return mc.getConnection() == null ? null : mc.getConnection().registryAccess();
    }

    private static Entry fallback(String raw)
    {
        return new Entry(raw, raw, raw, lower(raw), new ItemStack(Items.BARRIER), null);
    }

    private static String lower(String text)
    {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }

    public static final class Entry
    {
        public final String raw;
        public final String name;
        public final String id;
        public final String search;
        public final ItemStack icon;
        public final AEKey key;

        Entry(String raw, String name, String id, String search, ItemStack icon, AEKey key)
        {
            this.raw = raw;
            this.name = name;
            this.id = id;
            this.search = search;
            this.icon = icon;
            this.key = key;
        }

        public void drawIcon(GuiGraphics graphics, int x, int y)
        {
            if (this.key != null && !(this.key instanceof AEItemKey))
            {
                try
                {
                    AEKeyRendering.drawInGui(Minecraft.getInstance(), graphics, x, y, this.key);
                    return;
                }
                catch (Throwable ignored)
                {
                }
            }

            graphics.renderItem(this.icon, x, y);
        }
    }
}
