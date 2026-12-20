package com.nandgobre.crtdeath.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "land.webgui.browser.BrowserBoot", remap = false)
public abstract class BrowserBootAutoplayMixin {
	@Inject(method = "start", at = @At("HEAD"), require = 0)
	private static void crtdeath$enableAutoplay(CallbackInfo ci) {
		try {
			Class<?> config = Class.forName(
				"land.webgui.WebGUIClientConfig",
				false,
				BrowserBootAutoplayMixin.class.getClassLoader()
			);
			config.getMethod("setAllowPageAutoplay", boolean.class).invoke(null, true);
		} catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
		}
	}
}
