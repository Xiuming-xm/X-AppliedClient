package com.xiuming.xappliedclient.client;

import java.util.Map;
import java.util.function.Supplier;

public final class ModNames
{
    private static volatile Supplier<Map<String, String>> supplier;

    private ModNames()
    {
    }

    public static void install(Supplier<Map<String, String>> source)
    {
        supplier = source;
    }

    public static Map<String, String> all()
    {
        try
        {
            final Supplier<Map<String, String>> current = supplier;

            if (current != null)
            {
                final Map<String, String> names = current.get();

                if (names != null)
                {
                    return names;
                }
            }
        }
        catch (Throwable ignored)
        {
        }

        return Map.of();
    }
}
