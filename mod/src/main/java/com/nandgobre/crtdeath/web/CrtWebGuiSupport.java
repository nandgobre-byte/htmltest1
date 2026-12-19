package com.nandgobre.crtdeath.web;

public final class CrtWebGuiSupport {
	private CrtWebGuiSupport() {
	}

	public static boolean isBrowserReady() {
		try {
			Class<?> browser = Class.forName("land.webgui.browser.WebBrowser", false, CrtWebGuiSupport.class.getClassLoader());
			return (boolean) browser.getMethod("ready").invoke(null);
		} catch (ReflectiveOperationException | LinkageError ignored) {
		}
		try {
			Class<?> rinku = Class.forName("de.keksuccino.rinku.Rinku", false, CrtWebGuiSupport.class.getClassLoader());
			return (boolean) rinku.getMethod("isInitialized").invoke(null);
		} catch (ReflectiveOperationException | LinkageError ignored) {
			return false;
		}
	}
}
