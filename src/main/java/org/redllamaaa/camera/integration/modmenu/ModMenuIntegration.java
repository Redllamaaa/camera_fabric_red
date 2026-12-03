package org.redllamaaa.camera.integration.modmenu;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import org.redllamaaa.camera.gui.CameraConfigScreen;
import org.redllamaaa.camera.net.ConfigNetworking;

public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            Minecraft minecraft = Minecraft.getInstance();
            MinecraftServer server = minecraft.getSingleplayerServer();

            if (server == null && minecraft.getConnection() != null) {
                // Remote server: the settings live there, so ask it to open the screen (ops only).
                minecraft.getConnection().sendCommand("camera config");
                return null;
            }

            // Main menu or singleplayer: this JVM owns the config file.
            return CameraConfigScreen.create(parent, ConfigNetworking.currentValues(), values -> {
                if (server == null) {
                    ConfigNetworking.apply(null, values);
                } else {
                    server.execute(() -> ConfigNetworking.apply(server, values));
                }
            });
        };
    }
}
