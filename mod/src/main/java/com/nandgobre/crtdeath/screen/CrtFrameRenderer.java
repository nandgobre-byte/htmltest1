package com.nandgobre.crtdeath.screen;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.awt.Rectangle;

public class CrtFrameRenderer {
	private static final float TERM_START = 15.3f;
	private static final float RETURN_RESPAWN_AT = 7.2f;
	private static final Color GREEN = new Color(125, 255, 138);
	private static final Color RED = new Color(255, 100, 100);
	private static final Color WHITE = new Color(255, 255, 255);

	private final Random random = new Random();
	private final List<int[]> stars = new ArrayList<>();
	private final List<Tree> farTrees = new ArrayList<>();
	private final List<Tree> nearTrees = new ArrayList<>();
	private final List<Flake> flakes = new ArrayList<>();
	private int cachedWidth = -1;
	private int cachedHeight = -1;
	private Font monoFont;
	private Rectangle yesRect;
	private Rectangle noRect;

	private static class Tree {
		private final float x;
		private final float base;
		private final float h;
		private final float w;
		private final float phase;

		private Tree(float x, float base, float h, float w, float phase) {
			this.x = x;
			this.base = base;
			this.h = h;
			this.w = w;
			this.phase = phase;
		}
	}

	private static class Flake {
		private final float baseX;
		private final float baseY;
		private final float speed;
		private final float drift;

		private Flake(float baseX, float baseY, float speed, float drift) {
			this.baseX = baseX;
			this.baseY = baseY;
			this.speed = speed;
			this.drift = drift;
		}
	}

	public Rectangle getYesRect() {
		return yesRect;
	}

	public Rectangle getNoRect() {
		return noRect;
	}

	public void render(BufferedImage image, float t, boolean returning, List<String> terminalLines, String askLine1, String askLine2, boolean askVisible, int mouseX, int mouseY) {
		ensureScenery(image.getWidth(), image.getHeight());
		if (monoFont == null) {
			monoFont = loadFont();
		}
		yesRect = null;
		noRect = null;
		Graphics2D g = image.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		if (returning) {
			renderReturn(g, image.getWidth(), image.getHeight(), t);
		} else {
			renderDeath(g, image.getWidth(), image.getHeight(), t, terminalLines, askLine1, askLine2, askVisible, mouseX, mouseY);
		}
		g.dispose();
	}

	private void renderDeath(Graphics2D g, int w, int h, float t, List<String> terminalLines, String askLine1, String askLine2, boolean askVisible, int mouseX, int mouseY) {
		drawBackground(g, w, h, t, clamp(t / TERM_START), mouseX, mouseY);
		drawScanlines(g, w, h);
		drawNoise(g, w, h, 35, 10);
		if (t >= 1.8f && t < TERM_START) {
			drawDeathBand(g, w, h, t);
		}
		if (t >= 4.0f && t < 11.4f) {
			drawDeathTitle(g, w, h, t);
		}
		if (t >= 8.8f && t < 11.4f) {
			drawOoze(g, w, h, t);
		}
		if (t >= 6.0f && t < 6.25f) {
			drawNoise(g, w, h, 500, 180);
		}
		if (t >= 11.4f && t < 14.2f) {
			drawRestoreProgress(g, w, h, t);
		}
		if (t >= TERM_START) {
			drawTerminal(g, w, h, t, terminalLines, askLine1, askLine2, askVisible, mouseX, mouseY);
		}
	}

	private void renderReturn(Graphics2D g, int w, int h, float t) {
		if (t < 0.25f) {
			g.setColor(new Color(3, 4, 5));
			g.fillRect(0, 0, w, h);
			drawNoise(g, w, h, 1200, 220);
			return;
		}
		drawBackground(g, w, h, t, 1 - clamp(t / RETURN_RESPAWN_AT), w / 2, h / 2);
		drawScanlines(g, w, h);
		g.setFont(monoFont.deriveFont(Font.BOLD, Math.max(24, h / 30)));
		String title = "Возвращение";
		int titleCount = Math.min(title.length(), (int) Math.floor(t / 0.045f));
		g.setColor(WHITE);
		drawCenteredString(g, w, title.substring(0, Math.max(0, titleCount)), h / 2 - 20);
		g.setFont(monoFont.deriveFont(Font.PLAIN, Math.max(14, h / 60)));
		String caption = "СИГНАЛ СТАБИЛИЗИРОВАН";
		int captionCount = Math.min(caption.length(), (int) Math.floor((t - 0.65f) / 0.025f));
		if (captionCount > 0) {
			g.setColor(GREEN);
			drawCenteredString(g, w, caption.substring(0, captionCount), h / 2 + 20);
		}
		if (t >= 2.7f) {
			float peak = clamp((t - 2.7f) / 3.6f);
			float collapse = clamp((t - 6.3f) / 0.6f);
			float scaleY = Math.max(0.004f, 1 - collapse * collapse * 0.996f);
			int lineHeight = Math.max(1, Math.round(h * scaleY));
			int alpha = Math.round(255 * peak * peak);
			g.setColor(new Color(255, 255, 255, alpha));
			g.fillRect(0, (h - lineHeight) / 2, w, lineHeight);
		}
	}

	private void drawBackground(Graphics2D g, int w, int h, float t, float darkness, int mouseX, int mouseY) {
		Color top = mixColor(0xFF1A2230, 0xFF05070A, darkness);
		Color bottom = mixColor(0xFF101418, 0xFF020303, darkness);
		g.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
		g.fillRect(0, 0, w, h);
		float parX = (mouseX - w / 2) * 0.008f;
		float parY = (mouseY - h / 2) * 0.004f;
		drawStars(g, parX * 0.3f, parY * 0.3f, t);
		drawMoon(g, w, h, parX * 0.5f, parY * 0.5f);
		for (Tree tree : farTrees) {
			drawPine(g, tree, t, false, parX * 0.7f, parY * 0.7f);
		}
		g.setColor(new Color(160, 180, 180, (int) (35 * darkness)));
		g.fillRect(0, h * 68 / 100, w, h * 32 / 100);
		for (Tree tree : nearTrees) {
			drawPine(g, tree, t, true, parX, parY);
		}
		drawFlakes(g, w, h, t, parX);
	}

	private static Color mixColor(int from, int to, float t) {
		int alpha = Math.round(((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t);
		int red = Math.round(((from >>> 16) & 0xFF) + (((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * t);
		int green = Math.round(((from >>> 8) & 0xFF) + (((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * t);
		int blue = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
		return new Color(red, green, blue, alpha);
	}

	private void drawStars(Graphics2D g, float parX, float parY, float t) {
		for (int i = 0; i < stars.size(); i++) {
			int[] star = stars.get(i);
			int alpha = 110 + (int) (70 * Math.sin(t * 2 + i));
			g.setColor(new Color(255, 255, 255, Math.max(40, alpha)));
			int size = star[2];
			g.fillRect(star[0] + (int) parX, star[1] + (int) parY, size, size);
		}
	}

	private void drawMoon(Graphics2D g, int w, int h, float parX, float parY) {
		int cx = w * 4 / 5 + (int) parX;
		int cy = h / 5 + (int) parY;
		int radius = Math.max(18, h / 14);
		g.setColor(new Color(221, 229, 208, 32));
		g.fill(new Ellipse2D.Double(cx - radius - 10, cy - radius - 10, (radius + 10) * 2.0, (radius + 10) * 2.0));
		g.setColor(new Color(232, 232, 208));
		g.fill(new Ellipse2D.Double(cx - radius, cy - radius, radius * 2.0, radius * 2.0));
		g.setColor(new Color(205, 205, 185, 120));
		g.fill(new Ellipse2D.Double(cx - radius * 0.35, cy - radius * 0.2, radius * 0.35, radius * 0.35));
	}

	private void drawPine(Graphics2D g, Tree tree, float t, boolean near, float parX, float parY) {
		float sway = (float) Math.sin(t * 1.4f + tree.phase) * (near ? 6 : 3);
		Color color = near ? new Color(2, 3, 3) : new Color(10, 15, 18);
		int tiers = 4;
		float tierHeight = tree.h / tiers;
		for (int tier = 0; tier < tiers; tier++) {
			float top = tree.base - tree.h + tier * tierHeight;
			float offset = sway * (1 - tier / (float) tiers);
			int tipX = (int) (tree.x + parX + offset);
			int tipY = (int) (top + parY);
			int baseY = (int) (top + tierHeight * 1.35f + parY);
			int half = (int) (tree.w * 0.5 * (0.75 + tier * 0.15));
			g.setColor(color);
			g.fillPolygon(new int[]{tipX, tipX - half, tipX + half}, new int[]{tipY, baseY, baseY}, 3);
			if (near && tier == 0) {
				g.setColor(new Color(125, 136, 129, 210));
				int snowHalf = Math.max(2, half / 3);
				int snowBase = (int) (top + tierHeight * 0.35 + parY);
				g.fillPolygon(new int[]{tipX, tipX - snowHalf, tipX + snowHalf}, new int[]{tipY, snowBase, snowBase}, 3);
			}
		}
		g.setColor(color);
		g.fillRect((int) (tree.x + parX) - 2, (int) (tree.base + parY) - 8, 5, 8);
	}

	private void drawFlakes(Graphics2D g, int w, int h, float t, float parX) {
		g.setColor(new Color(255, 255, 255, 160));
		for (Flake flake : flakes) {
			float y = (flake.baseY + t * flake.speed) % (h + 20) - 10;
			float x = flake.baseX + (float) Math.sin(t * 1.3 + flake.baseY * 0.02) * flake.drift + parX;
			if (x < 0) x += w;
			if (x > w) x -= w;
			g.fillRect((int) x, (int) y, 2, 2);
		}
	}

	private void drawScanlines(Graphics2D g, int w, int h) {
		g.setColor(new Color(0, 0, 0, 24));
		for (int y = 0; y < h; y += 4) {
			g.fillRect(0, y, w, 1);
		}
	}

	private void drawNoise(Graphics2D g, int w, int h, int count, int alpha) {
		for (int i = 0; i < count; i++) {
			int shade = random.nextInt(160) + 40;
			g.setColor(new Color(shade, shade, shade, alpha));
			g.fillRect(random.nextInt(Math.max(1, w)), random.nextInt(Math.max(1, h)), 2, 2);
		}
	}

	private void drawDeathBand(Graphics2D g, int w, int h, float t) {
		float open = clamp((t - 1.8f) / 1.5f);
		float eased = open * open * open;
		float exit = clamp((t - 14.2f) / 1.1f);
		float scaleY = t >= 14.2f ? Math.max(0.001f, 1 - exit * exit) : 1;
		int bandWidth = Math.round(w * (t >= 14.2f ? 1 : eased));
		int fullHeight = Math.max(1, h / 10);
		int bandHeight = Math.max(1, Math.round(fullHeight * scaleY));
		int centerY = h / 2;
		float amplitude = fullHeight * 0.08f * scaleY;
		Path2D path = new Path2D.Float();
		Path2D topPath = new Path2D.Float();
		Path2D bottomPath = new Path2D.Float();
		boolean first = true;
		for (int x = 0; x <= bandWidth; x += 12) {
			float waveA = (float) Math.sin(x * 0.014f - t * 1.6f) * amplitude + (float) Math.cos(x * 0.025f + t * 1.3f) * amplitude * 0.6f;
			int y = centerY - bandHeight / 2 + (int) waveA;
			if (first) {
				path.moveTo(x, y);
				topPath.moveTo(x, y);
				first = false;
			} else {
				path.lineTo(x, y);
				topPath.lineTo(x, y);
			}
		}
		boolean firstBottom = true;
		for (int x = bandWidth; x >= 0; x -= 12) {
			float waveB = (float) Math.sin(x * 0.011f - t * 1.2f + 1.7f) * amplitude;
			int y = centerY + bandHeight / 2 + (int) waveB;
			path.lineTo(x, y);
			if (firstBottom) {
				bottomPath.moveTo(x, y);
				firstBottom = false;
			} else {
				bottomPath.lineTo(x, y);
			}
		}
		path.closePath();
		g.setColor(new Color(11, 13, 14));
		g.fill(path);
		g.setStroke(new BasicStroke(2f));
		g.setColor(new Color(37, 42, 44));
		g.draw(topPath);
		g.draw(bottomPath);
	}

	private void drawDeathTitle(Graphics2D g, int w, int h, float t) {
		String text = "СМЕРТЬ";
		int offsetX = 0;
		int offsetY = 0;
		if (t < 8.8f && random.nextFloat() < 0.04f) {
			offsetX = random.nextInt(9) - 4;
			offsetY = random.nextInt(5) - 2;
			if (random.nextFloat() < 0.5f) {
				text = corrupt(text);
			}
		}
		g.setFont(monoFont.deriveFont(Font.BOLD, Math.max(28, h / 18)));
		g.setColor(t >= 6.4f && t < 8.8f ? new Color(128, 128, 128) : RED);
		drawCenteredString(g, w, text, h / 2 + offsetY, offsetX);
	}

	private String corrupt(String text) {
		String chars = "§#%&@*/\\|=+<>";
		StringBuilder result = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			result.append(random.nextFloat() < 0.5f ? c : chars.charAt(random.nextInt(chars.length())));
		}
		return result.toString();
	}

	private void drawOoze(Graphics2D g, int w, int h, float t) {
		float active = clamp((t - 8.8f) / 2.6f);
		g.setColor(new Color(2, 3, 3));
		for (int i = 0; i < 14; i++) {
			double a = (i / 14.0) * Math.PI * 2;
			double sx = w * 0.5 + Math.cos(a) * w * 0.52;
			double sy = h * 0.5 + Math.sin(a) * h * 0.6;
			double tx = w * (0.15 + ((i * 37) % 100) / 140.0);
			double ty = h * (0.32 + ((i * 53) % 100) / 260.0);
			double cx = sx + (tx - sx) * active;
			double cy = sy + (ty - sy) * active;
			double radius = (24 + active * 104) * (1 + Math.sin(t * 3.1 + i * 1.7) * 0.09);
			g.fill(new Ellipse2D.Double(cx - radius, cy - radius, radius * 2, radius * 2));
		}
	}

	private void drawRestoreProgress(Graphics2D g, int w, int h, float t) {
		g.setFont(monoFont.deriveFont(Font.PLAIN, Math.max(14, h / 60)));
		String caption = "СОЕДИНЕНИЕ С МИРОМ ПОТЕРЯНО";
		int count = Math.min(caption.length(), (int) Math.floor((t - 11.4f) / 0.03f));
		g.setColor(GREEN);
		drawCenteredString(g, w, caption.substring(0, Math.max(0, count)), h / 2 + 60);
		int pct = Math.round(jerkyProgress((t - 11.4f) / 2.4f) * 100);
		g.setColor(WHITE);
		drawCenteredString(g, w, "ВОССТАНОВЛЕНИЕ СОХРАНЕНИЯ · " + terminalBar(pct) + " " + pct + "%", h / 2 + 84);
	}

	private static String terminalBar(int pct) {
		int width = 12;
		int filled = Math.round((pct / 100.0f) * width);
		return "[" + "█".repeat(filled) + "░".repeat(width - filled) + "]";
	}

	private static float jerkyProgress(float value) {
		float t = clamp(value);
		if (t < 0.14f) return (t / 0.14f) * 0.11f;
		if (t < 0.24f) return 0.11f + ((t - 0.14f) / 0.10f) * 0.02f;
		if (t < 0.42f) return 0.13f + ((t - 0.24f) / 0.18f) * 0.31f;
		if (t < 0.56f) return 0.44f + ((t - 0.42f) / 0.14f) * 0.03f;
		if (t < 0.78f) return 0.47f + ((t - 0.56f) / 0.22f) * 0.29f;
		if (t < 0.89f) return 0.76f + ((t - 0.78f) / 0.11f) * 0.03f;
		return 0.79f + ((t - 0.89f) / 0.11f) * 0.21f;
	}

	private void drawTerminal(Graphics2D g, int w, int h, float t, List<String> terminalLines, String askLine1, String askLine2, boolean askVisible, int mouseX, int mouseY) {
		g.setColor(new Color(3, 4, 5));
		g.fillRect(0, 0, w, h);
		g.setFont(monoFont.deriveFont(Font.PLAIN, Math.max(14, h / 60)));
		FontMetrics fm = g.getFontMetrics();
		for (int i = 0; i < terminalLines.size(); i++) {
			String txt = terminalLines.get(i);
			int y = 36 + i * 30;
			g.setColor(new Color(200, 80, 74, 190));
			g.drawString(">", 36, y + fm.getAscent());
			int textX = 36 + fm.stringWidth("> ") + 6;
			g.setColor(GREEN);
			g.drawString(txt, textX, y + fm.getAscent());
			if (i == terminalLines.size() - 1 && (t * 20 / 10) % 2 == 0) {
				g.setColor(new Color(201, 216, 216));
				g.fillRect(textX + fm.stringWidth(txt) + 4, y, 8, 12);
			}
		}
		if (askVisible) {
			drawAsk(g, w, h, askLine1, askLine2, mouseX, mouseY);
		}
	}

	private void drawAsk(Graphics2D g, int w, int h, String askLine1, String askLine2, int mouseX, int mouseY) {
		g.setFont(monoFont.deriveFont(Font.PLAIN, Math.max(14, h / 60)));
		FontMetrics fm = g.getFontMetrics();
		int textWidth = Math.max(fm.stringWidth(askLine1), fm.stringWidth(askLine2));
		int boxWidth = Math.min(420, Math.max(300, textWidth + 60));
		int boxHeight = 140;
		int boxX = (w - boxWidth) / 2;
		int boxY = (h - boxHeight) / 2;
		g.setColor(new Color(125, 255, 138, 18));
		g.fillRect(boxX - 4, boxY - 4, boxWidth + 8, boxHeight + 8);
		g.setColor(new Color(3, 4, 5));
		g.fillRect(boxX, boxY, boxWidth, boxHeight);
		g.setColor(new Color(125, 255, 138, 128));
		g.setStroke(new BasicStroke(1f));
		g.drawRect(boxX, boxY, boxWidth - 1, boxHeight - 1);
		g.setColor(GREEN);
		drawCenteredString(g, w, askLine1, boxY + 24 + fm.getAscent());
		drawCenteredString(g, w, askLine2, boxY + 52 + fm.getAscent());

		int yesWidth = fm.stringWidth("[Y]") + 20;
		int noWidth = fm.stringWidth("[N]") + 20;
		int totalWidth = yesWidth + noWidth + 16;
		int startX = w / 2 - totalWidth / 2;
		int buttonY = boxY + 96;
		yesRect = new Rectangle(startX, buttonY, yesWidth, 24);
		noRect = new Rectangle(startX + yesWidth + 16, buttonY, noWidth, 24);
		drawTermButton(g, yesRect, "[Y]", mouseX, mouseY);
		drawTermButton(g, noRect, "[N]", mouseX, mouseY);
	}

	private void drawTermButton(Graphics2D g, Rectangle rect, String label, int mouseX, int mouseY) {
		boolean hover = rect.contains(mouseX, mouseY);
		g.setColor(hover ? new Color(10, 26, 13) : new Color(3, 4, 5));
		g.fillRect(rect.x, rect.y, rect.width, rect.height);
		g.setColor(hover ? GREEN : new Color(125, 255, 138, 128));
		g.setStroke(new BasicStroke(1f));
		g.drawRect(rect.x, rect.y, rect.width - 1, rect.height - 1);
		g.setColor(GREEN);
		FontMetrics fm = g.getFontMetrics();
		g.drawString(label, rect.x + (rect.width - fm.stringWidth(label)) / 2, rect.y + 6 + fm.getAscent());
	}

	private static void drawCenteredString(Graphics2D g, int w, String text, int y) {
		drawCenteredString(g, w, text, y, 0);
	}

	private static void drawCenteredString(Graphics2D g, int w, String text, int y, int offsetX) {
		FontMetrics fm = g.getFontMetrics();
		g.drawString(text, (w - fm.stringWidth(text)) / 2 + offsetX, y);
	}

	private void ensureScenery(int w, int h) {
		if (w == cachedWidth && h == cachedHeight) {
			return;
		}
		cachedWidth = w;
		cachedHeight = h;
		Random r = new Random(123456789L);
		stars.clear();
		farTrees.clear();
		nearTrees.clear();
		flakes.clear();
		for (int i = 0; i < 90; i++) {
			stars.add(new int[]{r.nextInt(Math.max(1, w)), r.nextInt(Math.max(1, h / 2)), 1 + r.nextInt(2)});
		}
		for (float x = -30; x < w + 60; x += 60) {
			farTrees.add(new Tree(x + (r.nextFloat() - 0.5f) * 20, h * 0.72f + (r.nextFloat() - 0.5f) * 10, 48 + r.nextFloat() * 68, 18 + r.nextFloat() * 18, r.nextFloat() * 6.28f));
		}
		for (float x = -40; x < w + 80; x += 100) {
			nearTrees.add(new Tree(x + (r.nextFloat() - 0.5f) * 30, h * 0.81f + (r.nextFloat() - 0.5f) * 16, 82 + r.nextFloat() * 115, 30 + r.nextFloat() * 28, r.nextFloat() * 6.28f));
		}
		for (int i = 0; i < 80; i++) {
			flakes.add(new Flake(r.nextFloat() * w, r.nextFloat() * h, 20 + r.nextFloat() * 40, (r.nextFloat() - 0.5f) * 20));
		}
	}

	private static Font loadFont() {
		try (InputStream in = CrtFrameRenderer.class.getResourceAsStream("/assets/crtdeath/fonts/RobotoMono.ttf")) {
			if (in != null) {
				return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(Font.PLAIN, 16f);
			}
		} catch (Exception ignored) {
		}
		return new Font(Font.MONOSPACED, Font.PLAIN, 16);
	}

	private static float clamp(float value) {
		return Math.max(0, Math.min(1, value));
	}
}
