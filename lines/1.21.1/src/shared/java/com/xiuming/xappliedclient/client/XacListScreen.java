package com.xiuming.xappliedclient.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import com.xiuming.xcore.config.ConfigStore;
import com.xiuming.xcore.config.OptionValue;
import com.xiuming.xcore.gui.GuiTheme;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class XacListScreen extends Screen
{
    public enum Mode
    {
        FAVORITES,
        HIDING
    }

    private enum PickerKind
    {
        ITEM,
        TAG,
        MOD
    }

    private static final GuiTheme THEME = GuiTheme.terminalDark();
    private static final int ROW_H = 22;
    private static final int TAB_H = 22;

    private final Screen parent;
    private final ConfigStore store;
    private final Mode mode;
    private final List<TabDef> tabs = new ArrayList<TabDef>();
    private int activeTab;
    private EditBox searchBox;
    private EditBox pickerSearch;
    private String listSearch = "";
    private String pickerQuery = "";
    private int listScroll;
    private int pickerScroll;
    private List<Row> rows = List.of();
    private Set<String> currentValues = Set.of();
    private int totalEntries;
    private PickerKind pickerKind;
    private List<Candidate> pickerShown = List.of();
    private final Map<PickerKind, List<Candidate>> candidateCache = new EnumMap<PickerKind, List<Candidate>>(PickerKind.class);
    private final Map<String, String> modNames = new HashMap<String, String>();
    private final List<int[]> tabRects = new ArrayList<int[]>();

    private int px;
    private int py;
    private int pw;
    private int ph;
    private int listX;
    private int listY;
    private int listW;
    private int listH;
    private int searchY;
    private int searchH;
    private int searchW;
    private int addX;
    private int addY;
    private int addW;
    private int addH;
    private int closeX;
    private int closeY;

    private XacListScreen(Screen parent, ConfigStore store, Mode mode)
    {
        super(Component.literal(XacLang.text(mode == Mode.FAVORITES
                ? "xappliedclient.list.title.favorites" : "xappliedclient.list.title.hiding")));
        this.parent = parent;
        this.store = store;
        this.mode = mode;

        if (mode == Mode.FAVORITES)
        {
            this.tabs.add(new TabDef(XacConfig.FAVORITES_LIST, "xappliedclient.list.tab.favorites", PickerKind.ITEM,
                    "xappliedclient.list.empty.exact", "xappliedclient.list.hint.exact"));
        }
        else
        {
            this.tabs.add(new TabDef(XacConfig.HIDING_LIST, "xappliedclient.list.tab.exact", PickerKind.ITEM,
                    "xappliedclient.list.empty.exact", "xappliedclient.list.hint.exact"));
            this.tabs.add(new TabDef(XacConfig.HIDING_TAGS, "xappliedclient.list.tab.tags", PickerKind.TAG,
                    "xappliedclient.list.empty.tags", "xappliedclient.list.hint.tags"));
            this.tabs.add(new TabDef(XacConfig.HIDING_MODS, "xappliedclient.list.tab.mods", PickerKind.MOD,
                    "xappliedclient.list.empty.mods", "xappliedclient.list.hint.mods"));
            this.tabs.add(new TabDef(XacConfig.HIDING_WHITELIST, "xappliedclient.list.tab.whitelist", PickerKind.ITEM,
                    "xappliedclient.list.empty.whitelist", "xappliedclient.list.hint.whitelist"));
        }
    }

    public static void open(ConfigStore store, Mode mode)
    {
        final Minecraft mc = Minecraft.getInstance();

        if (mc == null || store == null)
        {
            return;
        }

        final Screen current = mc.screen;
        mc.setScreen(new XacListScreen(current, store, mode));
    }

    @Override
    protected void init()
    {
        this.layout();

        if (this.searchBox == null)
        {
            this.searchBox = new EditBox(this.font, this.listX, this.searchY, this.searchW, 18, Component.empty());
            this.searchBox.setBordered(false);
            this.searchBox.setMaxLength(80);
            this.searchBox.setTextColor(THEME.text());
            this.searchBox.setHint(Component.literal(XacLang.text("xappliedclient.list.search")));
            this.searchBox.setResponder(value ->
            {
                final String next = value == null ? "" : value;

                if (!next.equals(this.listSearch))
                {
                    this.listSearch = next;
                    this.listScroll = 0;
                    this.refreshRows();
                }
            });

            this.pickerSearch = new EditBox(this.font, this.listX, this.searchY, this.searchW, 18, Component.empty());
            this.pickerSearch.setBordered(false);
            this.pickerSearch.setMaxLength(80);
            this.pickerSearch.setTextColor(THEME.text());
            this.pickerSearch.setResponder(value ->
            {
                final String next = value == null ? "" : value;

                if (!next.equals(this.pickerQuery))
                {
                    this.pickerQuery = next;
                    this.pickerScroll = 0;
                    this.refreshPickerShown();
                }
            });
        }

        this.positionBoxes();
        this.searchBox.setFocused(this.pickerKind == null);
        this.pickerSearch.setFocused(this.pickerKind != null);
        this.refreshRows();

        if (this.pickerKind != null)
        {
            this.refreshPickerShown();
        }
    }

    private void layout()
    {
        this.pw = Math.max(220, Math.min(900, this.width - 24));
        this.ph = Math.max(180, Math.min(600, this.height - 24));
        this.px = (this.width - this.pw) / 2;
        this.py = (this.height - this.ph) / 2;

        this.searchY = this.py + 36 + TAB_H + 8;
        this.searchH = 18;
        this.listX = this.px + 14;
        this.listW = this.pw - 28;
        this.listY = this.searchY + this.searchH + 8;
        this.listH = Math.max(40, this.py + this.ph - 22 - this.listY);

        this.addW = 92;
        this.addH = this.searchH;
        this.addX = this.px + this.pw - 14 - this.addW;
        this.addY = this.searchY;
        this.searchW = Math.max(60, this.listW - this.addW - 8);
        this.closeX = this.px + this.pw - 28;
        this.closeY = this.py + 8;

        this.tabRects.clear();
        int x = this.px + 14;

        for (final TabDef tab : this.tabs)
        {
            final int w = this.font.width(tr(tab.labelKey)) + 20;
            this.tabRects.add(new int[] { x, this.py + 36, w, TAB_H });
            x += w + 4;
        }
    }

    private void positionBoxes()
    {
        if (this.searchBox != null)
        {
            this.searchBox.setX(this.listX + 5);
            this.searchBox.setY(this.searchY + 2);
            this.searchBox.setWidth(this.searchW - 10);
            this.searchBox.setHeight(14);
            this.pickerSearch.setX(this.listX + 5);
            this.pickerSearch.setY(this.searchY + 2);
            this.pickerSearch.setWidth(this.searchW - 10);
            this.pickerSearch.setHeight(14);
        }
    }

    private TabDef tab()
    {
        return this.tabs.get(this.activeTab);
    }

    private void refreshRows()
    {
        final List<String> values = this.store.get(this.tab().optionId).asList();
        this.totalEntries = values.size();
        this.currentValues = new LinkedHashSet<String>(values);
        final String needle = lower(this.listSearch.trim());
        final List<Row> out = new ArrayList<Row>(values.size());

        for (final String raw : values)
        {
            final XacResourceDisplay.Entry entry = this.entryFor(this.tab(), raw);

            if (needle.isEmpty() || entry.search.contains(needle))
            {
                out.add(new Row(raw, entry));
            }
        }

        this.rows = out;
        this.clampScroll();
    }

    private XacResourceDisplay.Entry entryFor(TabDef tab, String raw)
    {
        if (tab.picker == PickerKind.TAG)
        {
            return XacResourceDisplay.tag(raw);
        }

        if (tab.picker == PickerKind.MOD)
        {
            return XacResourceDisplay.mod(raw, this.modDisplayName(raw));
        }

        return XacResourceDisplay.resolve(raw);
    }

    private String modDisplayName(String modId)
    {
        if (this.modNames.isEmpty())
        {
            this.loadModNames();
        }

        return this.modNames.getOrDefault(modId, modId);
    }

    private void loadModNames()
    {
        try
        {
            for (final Map.Entry<String, String> entry : ModNames.all().entrySet())
            {
                String display = entry.getValue();

                if (display == null || display.isBlank())
                {
                    display = entry.getKey();
                }

                this.modNames.put(entry.getKey(), display.replaceAll("\u00a7.", ""));
            }
        }
        catch (Throwable ignored)
        {
        }
    }

    private void addValue(String value)
    {
        if (value == null || value.isEmpty())
        {
            return;
        }

        final List<String> current = new ArrayList<String>(this.store.get(this.tab().optionId).asList());

        if (current.contains(value))
        {
            return;
        }

        current.add(value);
        this.store.set(this.tab().optionId, OptionValue.ofStringList(current));
        this.store.flush();
        this.refreshRows();
    }

    private void removeValue(String value)
    {
        if (value == null)
        {
            return;
        }

        final List<String> current = new ArrayList<String>(this.store.get(this.tab().optionId).asList());

        if (!current.removeIf(value::equals))
        {
            return;
        }

        this.store.set(this.tab().optionId, OptionValue.ofStringList(current));
        this.store.flush();
        this.refreshRows();
    }

    private void openPicker()
    {
        this.pickerKind = this.tab().picker;
        this.pickerQuery = "";
        this.pickerScroll = 0;
        this.pickerShown = List.of();
        this.pickerSearch.setValue("");
        this.pickerSearch.setHint(Component.literal(XacLang.text(this.pickerHintKey(this.pickerKind))));
        this.searchBox.setFocused(false);
        this.pickerSearch.setFocused(true);
        this.buildCandidates(this.pickerKind);
        this.refreshPickerShown();
    }

    private void closePicker()
    {
        this.pickerKind = null;
        this.pickerQuery = "";
        this.pickerScroll = 0;
        this.pickerShown = List.of();

        if (this.pickerSearch != null)
        {
            this.pickerSearch.setValue("");
            this.pickerSearch.setFocused(false);
        }

        if (this.searchBox != null)
        {
            this.searchBox.setFocused(false);
        }
    }

    private void selectTab(int index)
    {
        if (index < 0 || index >= this.tabs.size())
        {
            return;
        }

        this.activeTab = index;
        this.closePicker();
        this.listSearch = "";
        this.listScroll = 0;
        this.searchBox.setValue("");
        this.refreshRows();
    }

    private void refreshPickerShown()
    {
        if (this.pickerKind == null)
        {
            return;
        }

        final List<Candidate> all = this.candidateCache.getOrDefault(this.pickerKind, List.of());
        final String needle = lower(this.pickerQuery.trim());
        final List<Candidate> out = new ArrayList<Candidate>(all.size());

        for (final Candidate candidate : all)
        {
            if (needle.isEmpty() || candidate.search.contains(needle))
            {
                out.add(candidate);
            }
        }

        this.pickerShown = out;
        this.clampScroll();
    }

    private void buildCandidates(PickerKind kind)
    {
        if (this.candidateCache.containsKey(kind))
        {
            return;
        }

        final List<Candidate> out = new ArrayList<Candidate>();

        try
        {
            if (kind == PickerKind.ITEM)
            {
                final List<ResourceLocation> ids = new ArrayList<ResourceLocation>(BuiltInRegistries.ITEM.keySet());
                ids.sort(Comparator.comparing(ResourceLocation::toString));

                for (final ResourceLocation id : ids)
                {
                    final Item item = BuiltInRegistries.ITEM.get(id);

                    if (item == null || item == Items.AIR)
                    {
                        continue;
                    }

                    final ItemStack stack = new ItemStack(item);
                    final String name = stack.getHoverName().getString();
                    final String display = name == null || name.isBlank() ? id.toString() : name;
                    out.add(new Candidate(id.toString(), display, lower(display + " " + id), stack));
                }
            }
            else if (kind == PickerKind.TAG)
            {
                final Set<ResourceLocation> tagIds = new TreeSet<ResourceLocation>(Comparator.comparing(ResourceLocation::toString));

                try
                {
                    BuiltInRegistries.ITEM.getTagNames().forEach(tag -> tagIds.add(tag.location()));
                }
                catch (Throwable ignored)
                {
                }

                if (tagIds.isEmpty())
                {
                    for (final Item item : BuiltInRegistries.ITEM)
                    {
                        try
                        {
                            item.builtInRegistryHolder().tags().forEach((TagKey<Item> tag) -> tagIds.add(tag.location()));
                        }
                        catch (Throwable ignored)
                        {
                        }
                    }
                }

                final ItemStack icon = new ItemStack(Items.NAME_TAG);

                for (final ResourceLocation id : tagIds)
                {
                    final String text = "#" + id;
                    out.add(new Candidate(id.toString(), text, lower(text + " " + id), icon));
                }
            }
            else
            {
                this.loadModNames();
                final List<String> ids = new ArrayList<String>(this.modNames.keySet());
                ids.sort(String::compareTo);
                final ItemStack icon = new ItemStack(Items.BARRIER);

                for (final String id : ids)
                {
                    final String name = this.modNames.getOrDefault(id, id);
                    out.add(new Candidate(id, name, lower(name + " " + id), icon));
                }
            }
        }
        catch (Throwable error)
        {

        }

        this.candidateCache.put(kind, List.copyOf(out));
    }

    private static String pickerHintKey(PickerKind kind)
    {
        switch (kind)
        {
            case TAG:
                return "xappliedclient.list.picker.search.tags";
            case MOD:
                return "xappliedclient.list.picker.search.mods";
            case ITEM:
            default:
                return "xappliedclient.list.picker.search.items";
        }
    }

    private static String pickerTitleKey(PickerKind kind)
    {
        switch (kind)
        {
            case TAG:
                return "xappliedclient.list.picker.title.tags";
            case MOD:
                return "xappliedclient.list.picker.title.mods";
            case ITEM:
            default:
                return "xappliedclient.list.picker.title.items";
        }
    }

    private static String addKey(PickerKind kind)
    {
        switch (kind)
        {
            case TAG:
                return "xappliedclient.list.add.tags";
            case MOD:
                return "xappliedclient.list.add.mods";
            case ITEM:
            default:
                return "xappliedclient.list.add.items";
        }
    }

    private int maxListScroll()
    {
        return Math.max(0, this.rows.size() * ROW_H - this.listH);
    }

    private int maxPickerScroll()
    {
        return Math.max(0, this.pickerShown.size() * ROW_H - this.listH);
    }

    private void clampScroll()
    {
        this.listScroll = Math.max(0, Math.min(this.maxListScroll(), this.listScroll));
        this.pickerScroll = Math.max(0, Math.min(this.maxPickerScroll(), this.pickerScroll));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        this.layout();
        this.positionBoxes();

        graphics.fill(0, 0, this.width, this.height, 0x99000000);
        graphics.fill(this.px, this.py, this.px + this.pw, this.py + this.ph, THEME.panel());
        graphics.fill(this.px, this.py, this.px + this.pw, this.py + 1, THEME.border());
        graphics.fill(this.px, this.py + this.ph - 1, this.px + this.pw, this.py + this.ph, THEME.border());
        graphics.fill(this.px, this.py, this.px + 1, this.py + this.ph, THEME.border());
        graphics.fill(this.px + this.pw - 1, this.py, this.px + this.pw, this.py + this.ph, THEME.border());

        final String title = this.pickerKind == null ? tr(this.titleKey()) : tr(pickerTitleKey(this.pickerKind));
        graphics.drawString(this.font, title, this.px + 14, this.py + 12, THEME.text(), false);

        final boolean closeHover = inside(mouseX, mouseY, this.closeX, this.closeY, 18, 18);
        graphics.fill(this.closeX, this.closeY, this.closeX + 18, this.closeY + 18,
                closeHover ? THEME.panelAlt() : THEME.panel());
        graphics.drawCenteredString(this.font, "\u00d7", this.closeX + 9, this.closeY + 5, THEME.textMuted());

        this.drawTabs(graphics, mouseX, mouseY);

        final boolean searchHover = inside(mouseX, mouseY, this.listX, this.searchY, this.searchW, this.searchH);
        graphics.fill(this.listX, this.searchY, this.listX + this.searchW, this.searchY + this.searchH,
                THEME.panelAlt());
        graphics.fill(this.listX, this.searchY, this.listX + this.searchW, this.searchY + 1,
                searchHover ? THEME.accent() : THEME.border());
        graphics.fill(this.listX, this.searchY + this.searchH - 1, this.listX + this.searchW,
                this.searchY + this.searchH, searchHover ? THEME.accent() : THEME.border());
        final EditBox box = this.pickerKind == null ? this.searchBox : this.pickerSearch;

        if (box != null)
        {
            box.render(graphics, mouseX, mouseY, partialTick);
        }

        final boolean addHover = inside(mouseX, mouseY, this.addX, this.addY, this.addW, this.addH);
        graphics.fill(this.addX, this.addY, this.addX + this.addW, this.addY + this.addH,
                addHover ? THEME.accent() : THEME.panelAlt());
        final String addLabel = this.pickerKind == null ? tr(addKey(this.tab().picker)) : tr("xappliedclient.list.back");
        graphics.drawCenteredString(this.font, this.trim(addLabel, this.addW - 10),
                this.addX + this.addW / 2, this.addY + 5, THEME.text());

        if (this.pickerKind == null)
        {
            this.drawRows(graphics, mouseX, mouseY);
        }
        else
        {
            this.drawCandidates(graphics, mouseX, mouseY);
        }

        final String hint = this.pickerKind == null ? tr(this.tab().hintKey) : tr("xappliedclient.list.picker.hint");
        graphics.drawString(this.font, this.trim(hint, this.pw - 150), this.px + 14, this.py + this.ph - 14,
                THEME.textMuted(), false);

        if (this.pickerKind == null)
        {
            final String count = tr("xappliedclient.list.count", this.rows.size(), this.totalEntries);
            graphics.drawString(this.font, count, this.px + this.pw - 14 - this.font.width(count),
                    this.py + this.ph - 14, THEME.textMuted(), false);
        }
    }

    private String titleKey()
    {
        return this.mode == Mode.FAVORITES
                ? "xappliedclient.list.title.favorites" : "xappliedclient.list.title.hiding";
    }

    private void drawTabs(GuiGraphics graphics, int mouseX, int mouseY)
    {
        for (int i = 0; i < this.tabRects.size(); i++)
        {
            final int[] rect = this.tabRects.get(i);
            final boolean active = i == this.activeTab;
            final boolean hover = inside(mouseX, mouseY, rect[0], rect[1], rect[2], rect[3]);
            graphics.fill(rect[0], rect[1], rect[0] + rect[2], rect[1] + rect[3],
                    active ? THEME.panelAlt() : (hover ? THEME.panelAlt() : THEME.panel()));
            graphics.fill(rect[0], rect[1] + rect[3] - 2, rect[0] + rect[2], rect[1] + rect[3],
                    active ? THEME.accent() : THEME.border());
            graphics.drawString(this.font, tr(this.tabs.get(i).labelKey), rect[0] + 10, rect[1] + 7,
                    active ? THEME.text() : THEME.textMuted(), false);
        }
    }

    private void drawRows(GuiGraphics graphics, int mouseX, int mouseY)
    {
        if (this.rows.isEmpty())
        {
            final String text = tr(this.listSearch.trim().isEmpty()
                    ? this.tab().emptyKey : "xappliedclient.list.empty.search");
            graphics.drawCenteredString(this.font, text, this.listX + this.listW / 2,
                    this.listY + this.listH / 2 - 4, THEME.textMuted());
            return;
        }

        final int top = this.listY;
        final int bottom = this.listY + this.listH;
        graphics.enableScissor(this.listX, top, this.listX + this.listW, bottom);
        int index = Math.max(0, this.listScroll / ROW_H);
        int y = top + index * ROW_H - this.listScroll;

        for (; index < this.rows.size() && y < bottom; index++, y += ROW_H)
        {
            final Row row = this.rows.get(index);
            final boolean hover = mouseX >= this.listX && mouseX < this.listX + this.listW
                    && mouseY >= y && mouseY < y + ROW_H - 1;

            if (hover)
            {
                graphics.fill(this.listX, y, this.listX + this.listW, y + ROW_H - 1, THEME.panelAlt());
            }

            row.entry.drawIcon(graphics, this.listX + 5, y + 3);
            final int nameX = this.listX + 25;
            final int textY = y + 7;
            final int nameMax = Math.max(40, (int) ((this.listW - 70) * 0.55F));
            final String name = this.trim(row.entry.name, nameMax);
            graphics.drawString(this.font, name, nameX, textY, THEME.text(), false);
            final int idX = nameX + this.font.width(name) + 8;
            final int idMax = this.listX + this.listW - 26 - idX;

            if (idMax > 12)
            {
                graphics.drawString(this.font, this.trim(row.entry.id, idMax), idX, textY, THEME.textMuted(), false);
            }

            final boolean deleteHover = mouseX >= this.listX + this.listW - 24 && mouseX < this.listX + this.listW - 4
                    && mouseY >= y + 2 && mouseY < y + ROW_H - 3;

            if (deleteHover)
            {
                graphics.fill(this.listX + this.listW - 24, y + 2, this.listX + this.listW - 4, y + ROW_H - 3,
                        THEME.danger());
            }

            graphics.drawCenteredString(this.font, "\u00d7", this.listX + this.listW - 14, y + 7,
                    deleteHover ? THEME.text() : THEME.textMuted());
        }

        graphics.disableScissor();
        this.drawScrollbar(graphics, this.listScroll, this.rows.size() * ROW_H);
    }

    private void drawCandidates(GuiGraphics graphics, int mouseX, int mouseY)
    {
        if (this.pickerShown.isEmpty())
        {
            final String text = tr(this.pickerQuery.trim().isEmpty()
                    ? "xappliedclient.list.empty.candidates" : "xappliedclient.list.picker.empty");
            graphics.drawCenteredString(this.font, text, this.listX + this.listW / 2,
                    this.listY + this.listH / 2 - 4, THEME.textMuted());
            return;
        }

        final int top = this.listY;
        final int bottom = this.listY + this.listH;
        graphics.enableScissor(this.listX, top, this.listX + this.listW, bottom);
        int index = Math.max(0, this.pickerScroll / ROW_H);
        int y = top + index * ROW_H - this.pickerScroll;

        for (; index < this.pickerShown.size() && y < bottom; index++, y += ROW_H)
        {
            final Candidate candidate = this.pickerShown.get(index);
            final boolean hover = mouseX >= this.listX && mouseX < this.listX + this.listW
                    && mouseY >= y && mouseY < y + ROW_H - 1;

            if (hover)
            {
                graphics.fill(this.listX, y, this.listX + this.listW, y + ROW_H - 1, THEME.panelAlt());
            }

            graphics.renderItem(candidate.icon, this.listX + 5, y + 3);
            final int nameX = this.listX + 25;
            final int textY = y + 7;
            final boolean added = this.currentValues.contains(candidate.id);
            final int badgeW = added ? this.font.width(tr("xappliedclient.list.picker.added")) + 8 : 0;
            final int nameMax = Math.max(40, (int) ((this.listW - 70 - badgeW) * 0.6F));
            final String name = this.trim(candidate.name, nameMax);
            graphics.drawString(this.font, name, nameX, textY, THEME.text(), false);
            final int idX = nameX + this.font.width(name) + 8;
            final int idMax = this.listX + this.listW - 16 - badgeW - idX;

            if (idMax > 12)
            {
                graphics.drawString(this.font, this.trim(candidate.id, idMax), idX, textY, THEME.textMuted(), false);
            }

            if (added)
            {
                final String badge = tr("xappliedclient.list.picker.added");
                graphics.drawString(this.font, badge, this.listX + this.listW - 12 - this.font.width(badge),
                        textY, THEME.accent(), false);
            }
        }

        graphics.disableScissor();
        this.drawScrollbar(graphics, this.pickerScroll, this.pickerShown.size() * ROW_H);
    }

    private void drawScrollbar(GuiGraphics graphics, int scroll, int contentHeight)
    {
        if (contentHeight <= this.listH)
        {
            return;
        }

        final int trackX = this.listX + this.listW - 3;
        final int thumbH = Math.max(12, this.listH * this.listH / contentHeight);
        final int max = Math.max(1, contentHeight - this.listH);
        final int thumbY = this.listY + (int) ((long) (this.listH - thumbH) * Math.min(scroll, max) / max);
        graphics.fill(trackX, this.listY, trackX + 2, this.listY + this.listH, THEME.panelAlt());
        graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, THEME.accent());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button)
    {
        if (button != 0)
        {
            return false;
        }

        if (inside(mouseX, mouseY, this.closeX, this.closeY, 18, 18))
        {
            this.onClose();
            return true;
        }

        for (int i = 0; i < this.tabRects.size(); i++)
        {
            final int[] rect = this.tabRects.get(i);

            if (inside(mouseX, mouseY, rect[0], rect[1], rect[2], rect[3]))
            {
                this.selectTab(i);
                return true;
            }
        }

        if (inside(mouseX, mouseY, this.addX, this.addY, this.addW, this.addH))
        {
            if (this.pickerKind == null)
            {
                this.openPicker();
            }
            else
            {
                this.closePicker();
            }

            return true;
        }

        if (inside(mouseX, mouseY, this.listX, this.searchY, this.searchW, this.searchH))
        {
            final boolean picker = this.pickerKind != null;
            this.searchBox.setFocused(!picker);
            this.pickerSearch.setFocused(picker);
            (picker ? this.pickerSearch : this.searchBox).mouseClicked(mouseX, mouseY, button);
            return true;
        }

        if (inside(mouseX, mouseY, this.listX, this.listY, this.listW, this.listH))
        {
            if (this.pickerKind == null)
            {
                final int index = (mouseY < this.listY) ? -1
                        : (int) Math.floor((mouseY - this.listY + this.listScroll) / (double) ROW_H);

                if (index >= 0 && index < this.rows.size() && mouseX >= this.listX + this.listW - 24)
                {
                    this.removeValue(this.rows.get(index).raw);
                    return true;
                }
            }
            else
            {
                final int index = (mouseY < this.listY) ? -1
                        : (int) Math.floor((mouseY - this.listY + this.pickerScroll) / (double) ROW_H);

                if (index >= 0 && index < this.pickerShown.size())
                {
                    this.addValue(this.pickerShown.get(index).id);
                    return true;
                }
            }

            this.searchBox.setFocused(false);
            this.pickerSearch.setFocused(false);
            return true;
        }

        this.searchBox.setFocused(false);
        this.pickerSearch.setFocused(false);
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)
    {
        if (inside(mouseX, mouseY, this.listX, this.listY, this.listW, this.listH))
        {
            final int delta = (int) Math.round(scrollY * ROW_H * 2.0D);

            if (this.pickerKind == null)
            {
                this.listScroll -= delta;
            }
            else
            {
                this.pickerScroll -= delta;
            }

            this.clampScroll();
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers)
    {
        if (keyCode == 256)
        {
            if (this.pickerKind != null)
            {
                this.closePicker();
                return true;
            }

            this.onClose();
            return true;
        }

        final EditBox box = this.pickerKind == null ? this.searchBox : this.pickerSearch;

        if (box != null && box.isFocused() && box.keyPressed(keyCode, scanCode, modifiers))
        {
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers)
    {
        final EditBox box = this.pickerKind == null ? this.searchBox : this.pickerSearch;

        if (box != null && box.isFocused() && box.charTyped(codePoint, modifiers))
        {
            return true;
        }

        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }

    @Override
    public void onClose()
    {
        if (this.minecraft != null)
        {
            this.minecraft.setScreen(this.parent);
        }
    }

    private String trim(String text, int maxWidth)
    {
        if (text == null)
        {
            return "";
        }

        if (maxWidth <= 0)
        {
            return "";
        }

        if (this.font.width(text) <= maxWidth)
        {
            return text;
        }

        final String ellipsis = "\u2026";

        if (this.font.width(ellipsis) > maxWidth)
        {
            return "";
        }

        int end = text.length();

        while (end > 0 && this.font.width(text.substring(0, end) + ellipsis) > maxWidth)
        {
            end--;
        }

        return text.substring(0, Math.max(0, end)) + ellipsis;
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h)
    {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private static String tr(String key, Object... args)
    {
        return XacLang.text(key, args);
    }

    private static String lower(String text)
    {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }

    private static final class TabDef
    {
        final String optionId;
        final String labelKey;
        final PickerKind picker;
        final String emptyKey;
        final String hintKey;

        TabDef(String optionId, String labelKey, PickerKind picker, String emptyKey, String hintKey)
        {
            this.optionId = optionId;
            this.labelKey = labelKey;
            this.picker = picker;
            this.emptyKey = emptyKey;
            this.hintKey = hintKey;
        }
    }

    private static final class Row
    {
        final String raw;
        final XacResourceDisplay.Entry entry;

        Row(String raw, XacResourceDisplay.Entry entry)
        {
            this.raw = raw;
            this.entry = entry;
        }
    }

    private static final class Candidate
    {
        final String id;
        final String name;
        final String search;
        final ItemStack icon;

        Candidate(String id, String name, String search, ItemStack icon)
        {
            this.id = id;
            this.name = name;
            this.search = search;
            this.icon = icon;
        }
    }
}
