package com.baranlogger;

import com.baranlogger.modules.*;
import com.baranlogger.hud.BaranHudElement;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public class BaranLoggerMod extends MeteorAddon implements ClientModInitializer {

    public static final String MOD_ID = "baranlogger";
    public static final String MOD_NAME = "Baran Logger";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    public static final BaranLoggerMod INSTANCE = new BaranLoggerMod();

    // Module category
    public static final meteordevelopment.meteorclient.systems.modules.Category CATEGORY =
            new meteordevelopment.meteorclient.systems.modules.Category("Baran Logger", meteordevelopment.meteorclient.utils.render.color.Color.fromRGBA(255, 215, 0, 255));

    @Override
    public void onInitialize() {
        LOGGER.info("[Baran Logger] Initializing...");
    }

    @Override
    public void onInitializeClient() {
        LOGGER.info("[Baran Logger] Client initializing...");
        init();
    }

    @Override
    public void init() {
        LOGGER.info("[Baran Logger] ✅ Baran Logger v1.0.0 Loaded!");
        LOGGER.info("[Baran Logger] Mio'nun Güvencesi Aktif!");

        // Register Modules
        Modules.get().add(new BaranTrackerModule());
        Modules.get().add(new BlinkModule());
        Modules.get().add(new AntiStaffModule());
        Modules.get().add(new PacketLoggerModule());
        Modules.get().add(new PlayerESPModule());

        // Register HUD Elements
        Hud.get().register(BaranHudElement.INFO);
    }

    @Override
    public String getPackage() {
        return "com.baranlogger";
    }
}