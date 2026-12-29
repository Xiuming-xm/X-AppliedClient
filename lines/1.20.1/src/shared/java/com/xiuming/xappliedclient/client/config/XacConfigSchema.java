package com.xiuming.xappliedclient.client.config;

import com.xiuming.xappliedclient.client.XacListScreen;
import com.xiuming.xcore.config.ConfigGroup;
import com.xiuming.xcore.config.ConfigSchema;
import com.xiuming.xcore.config.KeybindSettings;
import com.xiuming.xcore.config.OptionFlag;
import com.xiuming.xcore.config.OptionKind;
import com.xiuming.xcore.config.OptionSpec;

public final class XacConfigSchema
{
    private XacConfigSchema()
    {
    }

    public static ConfigSchema create()
    {
        final ConfigSchema.Builder b = ConfigSchema.of("xappliedclient");

        b.group(ConfigGroup.section("shortcuts", "xappliedclient.config.group.shortcuts", 0)
                .category("general", "xappliedclient.config.category.general"));
        b.group(ConfigGroup.feature("favorites", "xappliedclient.config.group.favorites", 10)
                .category("terminal", "xappliedclient.config.category.terminal"));
        b.group(ConfigGroup.feature("hiding", "xappliedclient.config.group.hiding", 20)
                .category("terminal", "xappliedclient.config.category.terminal"));

        b.option(OptionSpec.of("open_config.keybind", OptionKind.KEYBIND).defaultKeyBind("A+C").group("shortcuts")
                .label("xappliedclient.config.open.keybind.label")
                .comment("xappliedclient.config.open.keybind.comment")
                .build());

        b.option(OptionSpec.bool("favorites.enabled", true).group("favorites")
                .label("xappliedclient.config.favorites.enabled.label")
                .comment("xappliedclient.config.favorites.enabled.comment")
                .build());
        b.option(OptionSpec.of("favorites.keybind", OptionKind.KEYBIND).defaultKeyBind("").group("favorites")
                .label("xappliedclient.config.favorites.keybind.label")
                .comment("xappliedclient.config.favorites.keybind.comment")
                .build());
        b.option(OptionSpec.keybindSettings("favorites.trigger", guiTrigger()).group("favorites")
                .label("xappliedclient.config.favorites.trigger.label")
                .comment("xappliedclient.config.favorites.trigger.comment")
                .build());
        b.option(OptionSpec.of("favorites.action_keybind", OptionKind.KEYBIND).defaultKeyBind("").group("favorites")
                .label("xappliedclient.config.favorites.action.label")
                .comment("xappliedclient.config.favorites.action.comment")
                .build());
        b.option(OptionSpec.stringList("favorites.list").group("favorites").subItem(true)
                .flags(OptionFlag.HIDDEN)
                .label("xappliedclient.config.favorites.list.label")
                .comment("xappliedclient.config.favorites.list.comment")
                .build());
        b.option(OptionSpec.of("favorites.manage", OptionKind.ACTION).defaultAction().group("favorites")
                .label("xappliedclient.config.favorites.manage.label")
                .comment("xappliedclient.config.favorites.manage.comment")
                .actionLabel("xappliedclient.config.list.open")
                .onAction(store -> XacListScreen.open(store, XacListScreen.Mode.FAVORITES))
                .build());

        b.option(OptionSpec.bool("hiding.enabled", true).group("hiding")
                .label("xappliedclient.config.hiding.enabled.label")
                .comment("xappliedclient.config.hiding.enabled.comment")
                .build());
        b.option(OptionSpec.of("hiding.keybind", OptionKind.KEYBIND).defaultKeyBind("").group("hiding")
                .label("xappliedclient.config.hiding.keybind.label")
                .comment("xappliedclient.config.hiding.keybind.comment")
                .build());
        b.option(OptionSpec.keybindSettings("hiding.trigger", guiTrigger()).group("hiding")
                .label("xappliedclient.config.hiding.trigger.label")
                .comment("xappliedclient.config.hiding.trigger.comment")
                .build());
        b.option(OptionSpec.of("hiding.action_keybind", OptionKind.KEYBIND).defaultKeyBind("").group("hiding")
                .label("xappliedclient.config.hiding.action.label")
                .comment("xappliedclient.config.hiding.action.comment")
                .build());
        b.option(OptionSpec.bool("hiding.searchable", false).group("hiding").subItem(true)
                .label("xappliedclient.config.hiding.searchable.label")
                .comment("xappliedclient.config.hiding.searchable.comment")
                .build());

        b.option(OptionSpec.stringList("hiding.list").group("hiding").subItem(true)
                .flags(OptionFlag.HIDDEN)
                .label("xappliedclient.config.hiding.list.label")
                .comment("xappliedclient.config.hiding.list.comment")
                .build());
        b.option(OptionSpec.stringList("hiding.tags").group("hiding").subItem(true)
                .flags(OptionFlag.HIDDEN)
                .label("xappliedclient.config.hiding.tags.label")
                .comment("xappliedclient.config.hiding.tags.comment")
                .build());
        b.option(OptionSpec.stringList("hiding.mods").group("hiding").subItem(true)
                .flags(OptionFlag.HIDDEN)
                .label("xappliedclient.config.hiding.mods.label")
                .comment("xappliedclient.config.hiding.mods.comment")
                .build());
        b.option(OptionSpec.stringList("hiding.whitelist").group("hiding").subItem(true)
                .flags(OptionFlag.HIDDEN)
                .label("xappliedclient.config.hiding.whitelist.label")
                .comment("xappliedclient.config.hiding.whitelist.comment")
                .build());
        b.option(OptionSpec.of("hiding.manage", OptionKind.ACTION).defaultAction().group("hiding")
                .label("xappliedclient.config.hiding.manage.label")
                .comment("xappliedclient.config.hiding.manage.comment")
                .actionLabel("xappliedclient.config.list.open")
                .onAction(store -> XacListScreen.open(store, XacListScreen.Mode.HIDING))
                .build());

        return b.build();
    }

    private static KeybindSettings guiTrigger()
    {
        return KeybindSettings.defaults().withContext(KeybindSettings.Context.GUI);
    }
}
