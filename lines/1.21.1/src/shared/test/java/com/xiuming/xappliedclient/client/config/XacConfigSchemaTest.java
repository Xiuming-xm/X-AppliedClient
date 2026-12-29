package com.xiuming.xappliedclient.client.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.xiuming.xcore.config.ConfigGroup;
import com.xiuming.xcore.config.ConfigSchema;
import com.xiuming.xcore.config.JsonConfigStore;
import com.xiuming.xcore.config.KeybindSettings;
import com.xiuming.xcore.config.OptionFlag;
import com.xiuming.xcore.config.OptionKind;
import com.xiuming.xcore.config.OptionSpec;
import com.xiuming.xcore.config.OptionValue;

class XacConfigSchemaTest
{
    @Test
    void schemaDeclaresTwoFeatureGroupsAndExpectedDefaults()
    {
        final ConfigSchema schema = XacConfigSchema.create();
        assertEquals("xappliedclient", schema.ownerId());

        final OptionSpec openKeybind = schema.find("open_config.keybind");
        assertNotNull(openKeybind);
        assertEquals(OptionKind.KEYBIND, openKeybind.kind());
        assertEquals("A+C", openKeybind.defaultValue().asString());

        assertNull(schema.find("open_config.trigger"));

        final OptionSpec favoritesEnabled = schema.find("favorites.enabled");
        assertNotNull(favoritesEnabled);
        assertEquals(OptionKind.BOOLEAN, favoritesEnabled.kind());
        assertTrue(favoritesEnabled.defaultValue().asBoolean());
        assertEquals("favorites", favoritesEnabled.groupId());
        assertFalse(favoritesEnabled.subItem());

        assertEquals(OptionKind.KEYBIND, schema.find("favorites.keybind").kind());
        assertEquals("", schema.find("favorites.keybind").defaultValue().asString());
        assertEquals(OptionKind.KEYBIND_SETTINGS, schema.find("favorites.trigger").kind());
        assertEquals(KeybindSettings.Context.GUI,
                schema.find("favorites.trigger").defaultValue().asKeybindSettings().context());

        final OptionSpec favoritesAction = schema.find("favorites.action_keybind");
        assertNotNull(favoritesAction);
        assertEquals(OptionKind.KEYBIND, favoritesAction.kind());
        assertEquals("", favoritesAction.defaultValue().asString());
        assertEquals(OptionKind.STRING_LIST, schema.find("favorites.list").kind());
        assertTrue(schema.find("favorites.list").has(OptionFlag.HIDDEN));
        assertEquals(OptionKind.ACTION, schema.find("favorites.manage").kind());
        assertNotNull(schema.find("favorites.manage").action());

        assertTrue(schema.find("hiding.enabled").defaultValue().asBoolean());
        assertEquals("", schema.find("hiding.keybind").defaultValue().asString());
        assertEquals(OptionKind.KEYBIND_SETTINGS, schema.find("hiding.trigger").kind());
        assertEquals(OptionKind.KEYBIND, schema.find("hiding.action_keybind").kind());
        final OptionSpec searchable = schema.find("hiding.searchable");
        assertNotNull(searchable);
        assertEquals(OptionKind.BOOLEAN, searchable.kind());
        assertFalse(searchable.defaultValue().asBoolean());
        assertTrue(searchable.subItem());
        assertEquals(OptionKind.STRING_LIST, schema.find("hiding.list").kind());
        assertTrue(schema.find("hiding.list").has(OptionFlag.HIDDEN));
        assertEquals(OptionKind.STRING_LIST, schema.find("hiding.tags").kind());
        assertEquals(OptionKind.STRING_LIST, schema.find("hiding.mods").kind());
        assertEquals(OptionKind.STRING_LIST, schema.find("hiding.whitelist").kind());
        assertTrue(schema.find("hiding.tags").has(OptionFlag.HIDDEN));
        assertEquals(OptionKind.ACTION, schema.find("hiding.manage").kind());
        assertNotNull(schema.find("hiding.manage").action());

        boolean favoritesGroup = false;
        boolean hidingGroup = false;

        for (final ConfigGroup group : schema.groups())
        {
            if ("favorites".equals(group.id()))
            {
                favoritesGroup = group.feature();
                assertEquals("favorites.enabled", group.enabledId());
                assertEquals("favorites.keybind", group.keybindId());
                assertEquals("favorites.trigger", group.settingsId());
            }

            if ("hiding".equals(group.id()))
            {
                hidingGroup = group.feature();
                assertEquals("hiding.enabled", group.enabledId());
                assertEquals("hiding.keybind", group.keybindId());
                assertEquals("hiding.trigger", group.settingsId());
            }
        }

        assertTrue(favoritesGroup);
        assertTrue(hidingGroup);
    }

    @Test
    void listsAndKeybindsSurviveJsonRoundTrip() throws Exception
    {
        final ConfigSchema schema = XacConfigSchema.create();
        final Path dir = Files.createTempDirectory("xappliedclient-test");
        final Path file = dir.resolve("xappliedclient.json");
        final JsonConfigStore first = new JsonConfigStore(schema, file);
        first.load();
        first.set("favorites.list", OptionValue.ofStringList(
                List.of("minecraft:diamond", "minecraft:diamond_sword|c{minecraft:custom_name=\"Excalibur\"}")));
        first.set("hiding.list", OptionValue.ofStringList(List.of("fluid:minecraft:water", "appmek:chemical:mekanism:fissile_fuel")));
        first.set("hiding.tags", OptionValue.ofStringList(List.of("c:ores")));
        first.set("hiding.mods", OptionValue.ofStringList(List.of("mysticalagriculture")));
        first.set("hiding.whitelist", OptionValue.ofStringList(List.of("minecraft:diamond_ore")));
        first.set("hiding.searchable", OptionValue.ofBoolean(true));
        first.set("favorites.action_keybind", OptionValue.ofKeyBind("LEFT_ALT+F"));
        first.set("favorites.keybind", OptionValue.ofKeyBind("LEFT_ALT+T"));
        first.flush();

        final JsonConfigStore second = new JsonConfigStore(schema, file);
        second.load();
        assertEquals(2, second.get("favorites.list").asList().size());
        assertEquals("fluid:minecraft:water", second.get("hiding.list").asList().get(0));
        assertEquals("c:ores", second.get("hiding.tags").asList().get(0));
        assertEquals("mysticalagriculture", second.get("hiding.mods").asList().get(0));
        assertEquals("minecraft:diamond_ore", second.get("hiding.whitelist").asList().get(0));
        assertTrue(second.get("hiding.searchable").asBoolean());
        assertEquals("LEFT_ALT+F", second.get("favorites.action_keybind").asString());
        assertEquals("LEFT_ALT+T", second.get("favorites.keybind").asString());
    }
}
