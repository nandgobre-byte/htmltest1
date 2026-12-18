package com.nandgobre.crtdeath.mixin;

import com.nandgobre.crtdeath.screen.CrtDeathScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
	@Inject(method = "setScreen", at = @At("head"), cancellable = true)
	private void crtdeath$replaceDeathScreen(Screen screen, CallbackInfo ci) {
		if (screen instanceof DeathScreen) {
			ci.cancel();
			((MinecraftClient) (Object) this).setScreen(new CrtDeathScreen());
		}
	}
}
