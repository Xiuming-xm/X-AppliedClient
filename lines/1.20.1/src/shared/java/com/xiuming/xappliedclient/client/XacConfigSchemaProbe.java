package com.xiuming.xappliedclient.client;

import com.xiuming.xappliedclient.client.config.XacConfigSchema;
import com.xiuming.xcore.config.ConfigSchema;

final class XacConfigSchemaProbe
{
    private XacConfigSchemaProbe()
    {
    }

    static boolean schemaOk()
    {
        try
        {
            final ConfigSchema schema = XacConfigSchema.create();
            return schema != null && schema.find(XacConfig.HIDING_LIST) != null
                    && schema.find(XacConfig.FAVORITES_LIST) != null && schema.find(XacConfig.OPEN_KEYBIND) != null;
        }
        catch (Throwable error)
        {
            return false;
        }
    }
}
