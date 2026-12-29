package com.xiuming.xappliedclient.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.xiuming.xappliedclient.XAppliedClient;

import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class ResourceKeys
{

    public static final String FLUID_PREFIX = "fluid:";

    private static final Set<DataComponentType<?>> IGNORED =
            Set.<DataComponentType<?>>of(DataComponents.DAMAGE, DataComponents.MAX_DAMAGE);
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

        if (key.hasComponents())
        {
            try
            {
                final HolderLookup.Provider provider = registryProvider();

                if (provider != null)
                {
                    final CompoundTag tag = key.toTagGeneric(provider);

                    if (!tag.isEmpty())
                    {
                        sb.append('|').append(tag);
                    }
                }
            }
            catch (Throwable ignored)
            {
                sb.append("|?");
            }
        }

        return sb.toString();
    }

    private static String itemCanonical(AEItemKey item)
    {
        final ItemStack stack = item.getReadOnlyStack();
        final ResourceLocation id = BuiltInRegistries.ITEM.getKey(item.getItem());
        final DataComponentPatch patch = stack.getComponentsPatch().forget(type -> IGNORED.contains(type));

        if (patch.entrySet().isEmpty())
        {
            return id.toString();
        }

        final List<Map.Entry<DataComponentType<?>, Optional<?>>> entries =
                new ArrayList<Map.Entry<DataComponentType<?>, Optional<?>>>(patch.entrySet());
        entries.sort(Comparator.comparing(entry -> componentId(entry.getKey())));

        final DynamicOps<Tag> ops = ops();
        final StringBuilder sb = new StringBuilder(id.toString()).append("|c{");

        for (int i = 0; i < entries.size(); i++)
        {
            if (i > 0)
            {
                sb.append(',');
            }

            final Map.Entry<DataComponentType<?>, Optional<?>> entry = entries.get(i);
            sb.append(componentId(entry.getKey())).append('=');

            final Optional<?> value = entry.getValue();

            if (value != null && value.isPresent())
            {
                sb.append(encodeValue(entry.getKey(), value.get(), ops));
            }
            else
            {
                sb.append('!');
            }
        }

        return sb.append('}').toString();
    }

    private static String componentId(DataComponentType<?> type)
    {
        final ResourceLocation id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
        return id == null ? String.valueOf(type) : id.toString();
    }

    @SuppressWarnings("unchecked")
    private static String encodeValue(DataComponentType<?> type, Object value, DynamicOps<Tag> ops)
    {
        try
        {
            final DataComponentType<Object> typed = (DataComponentType<Object>) type;
            final DataResult<Tag> encoded = typed.codec().encodeStart(ops, value);
            final Optional<Tag> tag = encoded.result();

            if (tag.isPresent())
            {
                return tag.get().toString();
            }
        }
        catch (Throwable ignored)
        {

        }

        return value.getClass().getName() + ':' + String.valueOf(value);
    }

    private static DynamicOps<Tag> ops()
    {
        final HolderLookup.Provider provider = registryProvider();

        if (provider == null)
        {
            return NbtOps.INSTANCE;
        }

        return provider.createSerializationContext(NbtOps.INSTANCE);
    }

    private static HolderLookup.Provider registryProvider()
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
