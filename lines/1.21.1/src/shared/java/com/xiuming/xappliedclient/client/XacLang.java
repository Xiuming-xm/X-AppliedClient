package com.xiuming.xappliedclient.client;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.xiuming.xcore.config.Json;

import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

public final class XacLang
{
    private static final String NAMESPACE = "xappliedclient";
    private static final Map<String, Map<String, String>> CACHE = new ConcurrentHashMap<String, Map<String, String>>();

    private XacLang()
    {
    }

    public static String text(String key, Object... args)
    {
        final String template = resolve(key);

        if (args == null || args.length == 0)
        {
            return template;
        }

        try
        {
            return String.format(Locale.ROOT, template, args);
        }
        catch (Throwable ignored)
        {
            return template;
        }
    }

    public static String resolve(String key)
    {
        if (key == null)
        {
            return "";
        }

        try
        {
            final String viaGame = Language.getInstance().getOrDefault(key);

            if (viaGame != null && !viaGame.equals(key))
            {
                return viaGame;
            }
        }
        catch (Throwable ignored)
        {
        }

        if (key.startsWith(NAMESPACE + "."))
        {
            final String lang = languageCode();
            final String hit = map(lang).get(key);

            if (hit != null)
            {
                return hit;
            }

            if (!"zh_cn".equals(lang))
            {
                final String zh = map("zh_cn").get(key);

                if (zh != null)
                {
                    return zh;
                }
            }

            if (!"en_us".equals(lang))
            {
                final String en = map("en_us").get(key);

                if (en != null)
                {
                    return en;
                }
            }
        }

        return key;
    }

    public static void clearCache()
    {
        CACHE.clear();
    }

    private static String languageCode()
    {
        try
        {
            final Minecraft mc = Minecraft.getInstance();
            final String code = mc == null || mc.options == null ? null : mc.options.languageCode;
            return code == null || code.isEmpty() ? "zh_cn" : code;
        }
        catch (Throwable ignored)
        {
            return "zh_cn";
        }
    }

    private static Map<String, String> map(String lang)
    {
        Map<String, String> map = CACHE.get(lang);

        if (map == null)
        {
            map = load(lang);
            CACHE.put(lang, map);
        }

        return map;
    }

    private static Map<String, String> load(String lang)
    {
        try
        {
            final Minecraft mc = Minecraft.getInstance();
            final ResourceManager manager = mc == null ? null : mc.getResourceManager();

            if (manager != null)
            {

                final List<Resource> stack = manager.getResourceStack(ResourceLocation.fromNamespaceAndPath(NAMESPACE, "lang/" + lang + ".json"));

                if (stack != null && !stack.isEmpty())
                {
                    final Resource resource = stack.get(stack.size() - 1);

                    try (InputStream in = resource.open())
                    {
                        final Map<String, String> parsed = parse(in);

                        if (!parsed.isEmpty())
                        {
                            return parsed;
                        }
                    }
                }
            }
        }
        catch (Throwable ignored)
        {
        }

        try (InputStream in = XacLang.class.getResourceAsStream("/assets/" + NAMESPACE + "/lang/" + lang + ".json"))
        {
            if (in != null)
            {
                final Map<String, String> parsed = parse(in);

                if (!parsed.isEmpty())
                {
                    return parsed;
                }
            }
        }
        catch (Throwable ignored)
        {
        }

        return Collections.emptyMap();
    }

    private static Map<String, String> parse(InputStream in)
    {
        try
        {
            final String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            final Object value = Json.parse(text);

            if (value instanceof Map)
            {
                final Map<String, String> out = new LinkedHashMap<String, String>();

                for (final Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet())
                {
                    if (entry.getKey() instanceof String entryKey && entry.getValue() instanceof String entryValue)
                    {
                        out.put(entryKey, entryValue);
                    }
                }

                return out;
            }
        }
        catch (Throwable ignored)
        {
        }

        return Collections.emptyMap();
    }
}
