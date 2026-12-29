package com.xiuming.xappliedclient.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.xiuming.xappliedclient.XAppliedClient;
import com.xiuming.xappliedclient.client.config.XacConfigSchema;
import com.xiuming.xcore.client.ConfigScreenBase;
import com.xiuming.xcore.client.KeyBinds;
import com.xiuming.xcore.config.ConfigSchema;
import com.xiuming.xcore.config.ConfigStore;
import com.xiuming.xcore.config.JsonConfigStore;
import com.xiuming.xcore.config.KeybindSettings;
import com.xiuming.xcore.config.OptionValue;
import com.xiuming.xcore.keybind.KeyBindSpec;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

public final class XacConfig
{
    public static final String FAVORITES_ENABLED = "favorites.enabled";

    public static final String FAVORITES_KEYBIND = "favorites.keybind";
    public static final String FAVORITES_TRIGGER = "favorites.trigger";

    public static final String FAVORITES_ACTION_KEYBIND = "favorites.action_keybind";
    public static final String FAVORITES_LIST = "favorites.list";
    public static final String FAVORITES_MANAGE = "favorites.manage";
    public static final String HIDING_ENABLED = "hiding.enabled";

    public static final String HIDING_KEYBIND = "hiding.keybind";
    public static final String HIDING_TRIGGER = "hiding.trigger";

    public static final String HIDING_ACTION_KEYBIND = "hiding.action_keybind";
    public static final String HIDING_SEARCHABLE = "hiding.searchable";
    public static final String HIDING_LIST = "hiding.list";
    public static final String HIDING_TAGS = "hiding.tags";
    public static final String HIDING_MODS = "hiding.mods";
    public static final String HIDING_WHITELIST = "hiding.whitelist";
    public static final String HIDING_MANAGE = "hiding.manage";
    public static final String OPEN_KEYBIND = "open_config.keybind";

    public static final String TITLE_KEY = "xappliedclient.config.title";

    public interface ScreenFactory
    {
        Screen create(ConfigStore store, Screen parent, String titleKey);
    }

    private static ScreenFactory screenFactory;
    private static JsonConfigStore store;
    private static KeyBinds keyBinds;
    private static boolean available;
    private static volatile boolean favoritesEnabled = true;
    private static volatile boolean hidingEnabled = true;
    private static volatile boolean hideSearchable = false;
    private static volatile Set<String> favorites = Set.of();
    private static volatile Set<String> hidden = Set.of();
    private static volatile XacHideRules hideRules = XacHideRules.empty();

    private XacConfig()
    {
    }

    public static void installScreenFactory(ScreenFactory factory)
    {
        screenFactory = factory;
    }

    public static synchronized void init(Path configDir)
    {
        if (store != null)
        {
            return;
        }

        try
        {
            final ConfigSchema schema = XacConfigSchema.create();
            final Path file = configDir.resolve("xcore").resolve(XAppliedClient.MOD_ID + ".json");
            final boolean existed = Files.isRegularFile(file);
            final JsonConfigStore created = new JsonConfigStore(schema, file);
            created.load();

            if (!existed)
            {
                created.flush();
            }
            else
            {
                migrateLegacyKeybind(file, created);
            }

            store = created;
            rebuild();
            created.addListener((id, oldValue, newValue) -> onStoreChanged());
            keyBinds = buildKeyBinds(created);
            available = true;
            XAppliedClient.LOG.info("配置", "就绪",
                    "file={} favoritesEnabled={} hidingEnabled={} searchable={} favorites={} hidden={} tags={} mods={} whitelist={}",
                    file, favoritesEnabled, hidingEnabled, hideSearchable, favorites.size(), hidden.size(),
                    hideRules.tagCount(), hideRules.modCount(), hideRules.whitelistCount());
        }
        catch (Throwable error)
        {
            available = false;
            store = null;
            keyBinds = null;
            XAppliedClient.LOG.error("配置", "初始化", "失败，收藏/隐藏功能停用", error);
        }
    }

    private static void migrateLegacyKeybind(Path file, JsonConfigStore created)
    {
        try
        {
            final String json = Files.readString(file);
            boolean changed = false;

            if (!json.contains("\"favorites.action_keybind\""))
            {
                final String legacy = jsonString(json, FAVORITES_KEYBIND);

                if (legacy != null && !legacy.isBlank())
                {
                    created.set(FAVORITES_ACTION_KEYBIND, OptionValue.ofKeyBind(legacy));
                    created.set(FAVORITES_KEYBIND, OptionValue.ofKeyBind(""));
                    changed = true;
                }
            }

            if (!json.contains("\"hiding.action_keybind\""))
            {
                final String legacy = jsonString(json, HIDING_KEYBIND);

                if (legacy != null && !legacy.isBlank())
                {
                    created.set(HIDING_ACTION_KEYBIND, OptionValue.ofKeyBind(legacy));
                    created.set(HIDING_KEYBIND, OptionValue.ofKeyBind(""));
                    changed = true;
                }
            }

            if (changed)
            {
                created.flush();
                XAppliedClient.LOG.info("配置", "迁移", "已把旧版收藏/隐藏快捷键迁到子项动作键（父项开关快捷键清空）");
            }
        }
        catch (Throwable error)
        {
            XAppliedClient.LOG.warn("配置", "迁移", "读取旧配置失败，跳过迁移: {}", String.valueOf(error));
        }
    }

    private static String jsonString(String json, String key)
    {
        final Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static void onStoreChanged()
    {
        rebuild();
        refreshOpenTerminal();
    }

    private static void rebuild()
    {
        if (store == null)
        {
            return;
        }

        favoritesEnabled = store.get(FAVORITES_ENABLED).asBoolean();
        hidingEnabled = store.get(HIDING_ENABLED).asBoolean();
        hideSearchable = store.get(HIDING_SEARCHABLE).asBoolean();
        favorites = Set.copyOf(store.get(FAVORITES_LIST).asList());
        hidden = Set.copyOf(store.get(HIDING_LIST).asList());
        hideRules = new XacHideRules(
                Set.copyOf(store.get(HIDING_TAGS).asList()),
                Set.copyOf(store.get(HIDING_MODS).asList()),
                Set.copyOf(store.get(HIDING_WHITELIST).asList()));
    }

    public static void refreshOpenTerminal()
    {
        final Minecraft mc = Minecraft.getInstance();

        if (mc != null && mc.screen instanceof TerminalViewAccess access)
        {
            try
            {
                access.xacRefreshTerminalView();
            }
            catch (Throwable error)
            {
                XAppliedClient.LOG.warn("显示", "刷新", "刷新终端失败: {}", String.valueOf(error));
            }
        }
    }

    public static Screen createScreen(Screen parent)
    {
        if (!available || store == null || screenFactory == null)
        {
            return parent;
        }

        try
        {
            final Screen screen = screenFactory.create(store, parent, TITLE_KEY);
            return screen != null ? screen : parent;
        }
        catch (Throwable error)
        {
            XAppliedClient.LOG.warn("配置", "界面", "创建配置界面失败: {}", String.valueOf(error));
            return parent;
        }
    }

    public static void openConfigScreen()
    {
        final Minecraft mc = Minecraft.getInstance();

        if (!available || store == null || mc == null)
        {
            return;
        }

        final Screen current = mc.screen;

        if (current instanceof ConfigScreenBase
                || current instanceof XacListScreen
                || current instanceof LevelLoadingScreen
                || current instanceof ReceivingLevelScreen)
        {
            return;
        }

        if (mc.player == null && !(current instanceof TitleScreen))
        {
            return;
        }

        if (current != null && current.getFocused() instanceof EditBox)
        {
            return;
        }

        mc.setScreen(createScreen(current));
    }

    public static void toggleFavoritesEnabled()
    {
        toggleFlag(FAVORITES_ENABLED);
    }

    public static void toggleHidingEnabled()
    {
        toggleFlag(HIDING_ENABLED);
    }

    private static void toggleFlag(String optionId)
    {
        final JsonConfigStore current = store;

        if (current == null)
        {
            return;
        }

        current.set(optionId, OptionValue.ofBoolean(!current.get(optionId).asBoolean()));
        current.flush();
    }

    private static KeyBinds buildKeyBinds(JsonConfigStore target)
    {
        final KeyBinds binds = new KeyBinds();
        binds.setChordProvider(id -> target.get(id).asString());
        binds.setSettingsProvider(id ->
        {
            if (OPEN_KEYBIND.equals(id))
            {
                return anyTrigger();
            }

            if (FAVORITES_KEYBIND.equals(id))
            {
                return target.get(FAVORITES_TRIGGER).asKeybindSettings();
            }

            if (HIDING_KEYBIND.equals(id))
            {
                return target.get(HIDING_TRIGGER).asKeybindSettings();
            }

            return guiTrigger();
        });

        binds.register(KeyBindSpec.of(OPEN_KEYBIND, "xappliedclient.config.key.category",
                "xappliedclient.config.open.keybind.label", "A+C"), XacConfig::openConfigScreen);

        binds.register(KeyBindSpec.of(FAVORITES_KEYBIND, "xappliedclient.config.key.category",
                "xappliedclient.config.favorites.keybind.label", "").allowInGui(true),
                XacConfig::toggleFavoritesEnabled);
        binds.register(KeyBindSpec.of(HIDING_KEYBIND, "xappliedclient.config.key.category",
                "xappliedclient.config.hiding.keybind.label", "").allowInGui(true),
                XacConfig::toggleHidingEnabled);

        binds.register(KeyBindSpec.of(FAVORITES_ACTION_KEYBIND, "xappliedclient.config.key.category",
                "xappliedclient.config.favorites.action.label", "").allowInGui(true),
                XacToggles::toggleFavorite);
        binds.register(KeyBindSpec.of(HIDING_ACTION_KEYBIND, "xappliedclient.config.key.category",
                "xappliedclient.config.hiding.action.label", "").allowInGui(true),
                XacToggles::toggleHidden);
        return binds;
    }

    private static KeybindSettings guiTrigger()
    {
        return KeybindSettings.defaults().withContext(KeybindSettings.Context.GUI);
    }

    private static KeybindSettings anyTrigger()
    {
        return KeybindSettings.defaults()
                .withContext(KeybindSettings.Context.ANY)
                .withAllowExtraKeys(true)
                .withOrderSensitive(false);
    }

    public static void tickKeys(Minecraft mc)
    {
        if (keyBinds != null)
        {
            keyBinds.tick(mc);
        }

        XacSelfTest.onTick(mc);
    }

    public static boolean isAvailable()
    {
        return available;
    }

    public static ConfigStore store()
    {
        return store;
    }

    public static boolean favoritesEnabled()
    {
        return favoritesEnabled;
    }

    public static boolean hidingEnabled()
    {
        return hidingEnabled;
    }

    public static boolean hideSearchable()
    {
        return hideSearchable;
    }

    public static Set<String> favoriteKeys()
    {
        return favorites;
    }

    public static Set<String> hiddenKeys()
    {
        return hidden;
    }

    public static XacHideRules hideRules()
    {
        return hideRules;
    }
}
