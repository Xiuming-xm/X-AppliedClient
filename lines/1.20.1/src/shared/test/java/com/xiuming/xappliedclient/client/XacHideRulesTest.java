package com.xiuming.xappliedclient.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

class XacHideRulesTest
{
    @Test
    void tagRuleHidesOresExceptWhitelistedDiamond()
    {
        final XacHideRules rules = new XacHideRules(Set.of("c:ores"), Set.of(), Set.of("minecraft:diamond_ore"));
        final java.util.function.Predicate<String> oreTag = "c:ores"::equals;

        assertFalse(rules.ruleHidden("minecraft:diamond_ore", "minecraft", true, oreTag));
        assertTrue(rules.ruleHidden("minecraft:iron_ore", "minecraft", true, oreTag));
        assertFalse(rules.ruleHidden("minecraft:stone", "minecraft", true, tag -> false));
        assertFalse(rules.ruleHidden("minecraft:dirt", "minecraft", true, tag -> false));
    }

    @Test
    void modRuleAppliesToAllResourcesButWhitelistOnlyItems()
    {
        final XacHideRules rules = new XacHideRules(Set.of(), Set.of("mysticalagriculture"),
                Set.of("mysticalagriculture:inferium_essence"));

        assertTrue(rules.ruleHidden("mysticalagriculture:prosperity_seed", "mysticalagriculture", true, tag -> false));
        assertFalse(rules.ruleHidden("mysticalagriculture:inferium_essence", "mysticalagriculture", true, tag -> false));
        assertTrue(rules.ruleHidden("mekanism:fissile_fuel", "mysticalagriculture", false, null));
        assertTrue(rules.ruleHidden(null, "mysticalagriculture", false, null));
        assertFalse(rules.ruleHidden("minecraft:stone", "minecraft", true, tag -> false));
    }

    @Test
    void addonKeyTypeNamespaceAlsoCountsAsMod()
    {
        final XacHideRules rules = new XacHideRules(Set.of(), Set.of("appmek"), Set.of());

        assertTrue(rules.ruleHidden(null, Set.of("mekanism", "appmek"), false, null));
        assertFalse(rules.ruleHidden(null, Set.of("mekanism"), false, null));

        final XacHideRules mekanism = new XacHideRules(Set.of(), Set.of("mekanism"), Set.of());
        assertTrue(mekanism.ruleHidden(null, Set.of("mekanism", "appmek"), false, null));
    }

    @Test
    void normalizedTagsAndEmptyRules()
    {
        final XacHideRules rules = new XacHideRules(Set.of("#c:ores", " c:gems "), Set.of("ae2"), Set.of(" ae2:certus_quartz_crystal "));

        assertTrue(rules.ruleHidden("x:y", "minecraft", true, tag -> "c:ores".equals(tag)));
        assertTrue(rules.ruleHidden("x:y", "minecraft", true, tag -> "c:gems".equals(tag)));
        assertFalse(rules.ruleHidden("ae2:certus_quartz_crystal", "ae2", true, tag -> false));

        final XacHideRules empty = XacHideRules.empty();
        assertTrue(empty.isEmpty());
        assertFalse(empty.ruleHidden("minecraft:stone", "minecraft", true, tag -> true));
        assertFalse(empty.ruleHidden("x:y", "mysticalagriculture", false, null));
    }

    @Test
    void ruleHiddenTakesPartInVisibilityAndDim()
    {
        assertFalse(XacViewLogic.visible(true, true, false, false));
        assertTrue(XacViewLogic.visible(true, true, true, true));
        assertFalse(XacViewLogic.dimmed(true, false, true, false, false));
        assertTrue(XacViewLogic.dimmed(true, false, true, true, true));
        assertTrue(XacViewLogic.dimmed(true, false, false, false, false));
        assertFalse(XacViewLogic.dimmed(true, true, false, false, false));
    }
}
