package com.nandgobre.crtdeath.mixin;

import com.nandgobre.crtdeath.screen.CrtDeathScreen;
import com.nandgobre.crtdeath.web.CrtWebPageServer;
import com.nandgobre.crtdeath.web.CrtWebGuiSupport;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.io.IOException;

@Mixin(value = MinecraftClient.class, priority = 1100)
public abstract class MinecraftClientMixin {
	private static final Logger CRTDEATH$LOGGER = LoggerFactory.getLogger("crtdeath");

	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen crtdeath$replaceDeathScreen(Screen screen) {
		if (!(screen instanceof DeathScreen) || !CrtWebGuiSupport.isBrowserReady()) {
			return screen;
		}
		CrtWebPageServer pageServer = null;
		try {
			pageServer = new CrtWebPageServer();
			return new CrtDeathScreen(pageServer);
		} catch (IOException | RuntimeException e) {
			if (pageServer != null) {
				pageServer.close();
			}
			CRTDEATH$LOGGER.error("Could not open the WebGUI death screen; keeping the vanilla screen", e);
			return screen;
		}
	}
}
