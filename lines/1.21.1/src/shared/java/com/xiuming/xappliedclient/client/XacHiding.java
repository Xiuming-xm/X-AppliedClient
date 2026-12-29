package com.xiuming.xappliedclient.client;

import java.util.HashSet;
import java.util.Set;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class XacHiding
{
    private XacHiding()
    {
    }

    public static boolean isHidden(String canonical, AEKey what)
    {
        if (canonical != null && !canonical.isEmpty() && XacConfig.hiddenKeys().contains(canonical))
        {
            return true;
        }

        return isRuleHidden(what);
    }

    public static boolean isRuleHidden(AEKey what)
    {
        if (what == null)
        {
            return false;
        }

        final XacHideRules rules = XacConfig.hideRules();

        if (rules == null || rules.isEmpty())
        {
            return false;
        }

        if (what instanceof AEItemKey itemKey)
        {
            final Item item = itemKey.getItem();
            final ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            final String itemId = id == null ? "" : id.toString();
            final String namespace = id == null ? "" : id.getNamespace();
            ItemStack stack = itemKey.getReadOnlyStack();

            if (stack.isEmpty())
            {
                stack = new ItemStack(item);
            }

            final ItemStack probe = stack;
            return rules.ruleHidden(itemId, namespace, true, tag ->
            {
                final ResourceLocation tagId = ResourceLocation.tryParse(tag);
                return tagId != null && probe.is(TagKey.create(Registries.ITEM, tagId));
            });
        }

        final ResourceLocation id = what.getId();
        final Set<String> namespaces = new HashSet<String>();

        if (id != null)
        {
            namespaces.add(id.getNamespace());
        }

        try
        {
            final ResourceLocation typeId = what.getType().getId();

            if (typeId != null)
            {
                final String typeNamespace = typeId.getNamespace();

                if (!typeNamespace.isEmpty() && !"ae2".equals(typeNamespace) && !"minecraft".equals(typeNamespace))
                {
                    namespaces.add(typeNamespace);
                }
            }
        }
        catch (Throwable ignored)
        {
        }

        if (namespaces.isEmpty())
        {
            return rules.ruleHidden(null, "", false, null);
        }

        return rules.ruleHidden(id == null ? null : id.toString(), namespaces, false, null);
    }
}
