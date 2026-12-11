package de.taschenrechner;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class TaschenrechnerClient implements ClientModInitializer {
	public static KeyMapping OPEN_KEY;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(
			Identifier.fromNamespaceAndPath("taschenrechner", "main"));

		// Standard-Hotkey: K (aenderbar unter Optionen > Steuerung)
		OPEN_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.taschenrechner.open",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_K,
			category));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (OPEN_KEY.consumeClick()) {
				if (mc.player != null && mc.gui.screen() == null) {
					mc.gui.setScreen(new CalculatorScreen(OPEN_KEY));
				}
			}
		});
	}
}
