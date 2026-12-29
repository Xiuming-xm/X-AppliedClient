package com.xiuming.xappliedclient.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class XacViewLogicTest
{
    private static final Set<String> NO_FAVORITES = Set.of();
    private static final Set<String> NO_HIDDEN = Set.of();

    @Test
    void favoritesArePinnedPreservingAeSortOrder()
    {
        final List<String> view = List.of("a", "b", "c", "d", "e");
        final Set<String> favorites = Set.of("b", "d");

        assertEquals(List.of("b", "d", "a", "c", "e"), XacViewLogic.pinnedFirst(view, true, favorites));
    }

    @Test
    void favoritesAreNotPinnedWhenFeatureDisabled()
    {
        final List<String> view = List.of("a", "b", "c", "d");
        final Set<String> favorites = Set.of("b", "d");

        assertEquals(view, XacViewLogic.pinnedFirst(view, false, favorites));
        assertEquals(view, XacViewLogic.pinnedFirst(view, true, NO_FAVORITES));
    }

    @Test
    void hiddenEntriesOnlyAppearInSearchWhenSearchableIsOn()
    {
        final Set<String> hidden = Set.of("dirt");

        assertFalse(XacViewLogic.visible("dirt", hidden, true, false, false));
        assertFalse(XacViewLogic.visible("dirt", hidden, true, false, true));
        assertFalse(XacViewLogic.visible("dirt", hidden, true, true, false));

        assertTrue(XacViewLogic.visible("dirt", hidden, true, true, true));

        assertTrue(XacViewLogic.visible("dirt", hidden, false, false, false));

        assertTrue(XacViewLogic.visible("stone", hidden, true, false, false));
        assertTrue(XacViewLogic.visible("stone", NO_HIDDEN, true, false, false));
    }

    @Test
    void dimmedOnlyWhileHiddenEntryIsRevealed()
    {
        final Set<String> hidden = Set.of("dirt");
        final Set<String> favorites = Set.of("dirt", "stone");

        assertTrue(XacViewLogic.dimmed("dirt", hidden, NO_FAVORITES, true, true, true));
        assertFalse(XacViewLogic.dimmed("dirt", hidden, NO_FAVORITES, true, true, false));

        assertTrue(XacViewLogic.dimmed("dirt", hidden, NO_FAVORITES, false, false, false));

        assertFalse(XacViewLogic.dimmed("dirt", hidden, favorites, false, false, false));

        assertTrue(XacViewLogic.dimmed("dirt", hidden, favorites, true, true, true));

        assertFalse(XacViewLogic.dimmed("stone", hidden, favorites, true, true, true));
    }

    @Test
    void starIgnoresFeatureSwitch()
    {
        final Set<String> favorites = Set.of("a");

        assertTrue(XacViewLogic.starred("a", favorites));
        assertFalse(XacViewLogic.starred("b", favorites));
        assertFalse(XacViewLogic.starred("a", NO_FAVORITES));
    }

    @Test
    void hidingRevealsMatrix()
    {
        assertTrue(XacViewLogic.hidingReveals(false, false, false));
        assertFalse(XacViewLogic.hidingReveals(true, false, false));
        assertFalse(XacViewLogic.hidingReveals(true, false, true));
        assertFalse(XacViewLogic.hidingReveals(true, true, false));
        assertTrue(XacViewLogic.hidingReveals(true, true, true));
    }
}
