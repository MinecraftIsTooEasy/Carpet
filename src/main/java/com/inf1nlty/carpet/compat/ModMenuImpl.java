package com.inf1nlty.carpet.compat;

import com.inf1nlty.carpet.config.CarpetConfig;
import io.github.prospector.modmenu.api.ConfigScreenFactory;
import io.github.prospector.modmenu.api.ModMenuApi;

public class ModMenuImpl implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> CarpetConfig.getInstance().getConfigScreen(parent);
    }
}
