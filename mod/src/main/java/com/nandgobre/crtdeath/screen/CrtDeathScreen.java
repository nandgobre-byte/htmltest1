package com.nandgobre.crtdeath.screen;

import com.nandgobre.crtdeath.web.CrtWebPageServer;
import land.webgui.WebGUIDeathScreen;
import land.webgui.WebViewScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.text.Text;

public class CrtDeathScreen extends WebViewScreen {
	private final CrtWebPageServer pageServer;

	public CrtDeathScreen(CrtWebPageServer pageServer) {
		super(pageServer.url());
		this.pageServer = pageServer;
		WebGUIDeathScreen.setActive(true);
	}

	@Override
	public void close() {
		boolean respawn = !WebGUIDeathScreen.active();
		boolean loadFailed = WebGUIDeathScreen.loadFailed();
		super.close();
		pageServer.close();
		if (!respawn && !loadFailed) {
			quitToTitle();
		}
	}

	@Override
	public void removed() {
		pageServer.close();
		WebGUIDeathScreen.setActive(false);
		super.removed();
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	private void quitToTitle() {
		MinecraftClient minecraft = MinecraftClient.getInstance();
		if (minecraft.world != null) {
			minecraft.world.disconnect();
		}
		minecraft.disconnect(new MessageScreen(Text.translatable("menu.savingLevel")));
		minecraft.setScreen(new TitleScreen());
	}
}
