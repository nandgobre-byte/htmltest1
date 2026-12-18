package com.nandgobre.crtdeath.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CrtDeathScreen extends Screen {
	private static final Identifier DEATH_MUSIC_ID = Identifier.of("crtdeath", "death_music");
	private static final float TYPE_CPS = 0.025f;
	private static final float DOT_GAP = 0.4f;
	private static final float OK_PAUSE = 0.25f;
	private static final float LINE_GAP = 0.25f;
	private static final float TERM_START = 15.3f;
	private static final float RETURN_RESPAWN_AT = 7.2f;
	private static final int GREEN = 0x7DFF8A;
	private static final int WHITE = 0xFFFFFF;
	private static final int RED = 0xFF6464;

	private final Random random = new Random();
	private final List<String> termLines = new ArrayList<>();
	private final boolean[] termChecks = {false, false, false, true, true, false, false};
	private final float[] lineStarts = new float[7];
	private final String askLine1 = "Y - Возродиться";
	private final String askLine2 = "N - Главное меню";
	private final List<int[]> stars = new ArrayList<>();
	private final List<Tree> farTrees = new ArrayList<>();
	private final List<Tree> nearTrees = new ArrayList<>();
	private final List<Flake> flakes = new ArrayList<>();
	private String score = "123";
	private float termDone;
	private float askStart;
	private int ticks;
	private Phase phase = Phase.DEATH;
	private boolean respawnRequested;
	private int returnSoundStage;
	private int yesX;
	private int yesY;
	private int yesWidth;
	private int yesHeight;
	private int noX;
	private int noY;
	private int noWidth;
	private int noHeight;
	private PositionedSoundInstance musicInstance;
	private boolean musicStarted;
	private int sceneryWidth = -1;
	private int sceneryHeight = -1;

	private enum Phase {
		DEATH,
		RETURN
	}

	private static class Tree {
		private final float x;
		private final float base;
		private final float h;
		private final float w;

		private Tree(float x, float base, float h, float w) {
			this.x = x;
			this.base = base;
			this.h = h;
			this.w = w;
		}
	}

	private static class Flake {
		private float x;
		private float y;
		private final float speed;
		private final float drift;

		private Flake(float x, float y, float speed, float drift) {
			this.x = x;
			this.y = y;
			this.speed = speed;
			this.drift = drift;
		}
	}

	public CrtDeathScreen() {
		super(Text.literal("CRT DEATH SCREEN"));
		rebuildTimeline();
	}

	@Override
	protected void init() {
		super.init();
		if (client.player != null) {
			score = Integer.toString(client.player.getScore());
		}
		rebuildTimeline();
		buildScenery();
		startMusic();
	}

	private void startMusic() {
		if (musicStarted || client == null) {
			return;
		}
		musicStarted = true;
		musicInstance = new PositionedSoundInstance(
			DEATH_MUSIC_ID,
			SoundCategory.MUSIC,
			0.85f,
			1.0f,
			SoundInstance.createRandom(),
			false,
			0,
			SoundInstance.AttenuationType.NONE,
			0,
			0,
			0,
			true
		);
		client.getSoundManager().play(musicInstance);
	}

	@Override
	public void removed() {
		if (musicInstance != null && client != null) {
			client.getSoundManager().stop(musicInstance);
		}
		super.removed();
	}

	private void rebuildTimeline() {
		termLines.clear();
		termLines.add("SYSTEM: SIGNAL LOST");
		termLines.add("CAUSE: ПАДЕНИЕ");
		termLines.add("SCORE: " + score);
		termLines.add("MEM CHECK ... OK");
		termLines.add("AUDIO SUBSYS ... OK");
		termLines.add("REBOOT SEQUENCE READY");
		termLines.add("AWAITING OPERATOR INPUT");

		float acc = 0.2f;
		for (int i = 0; i < termLines.size(); i++) {
			lineStarts[i] = acc;
			acc += lineDuration(termLines.get(i), termChecks[i]) + LINE_GAP;
		}
		termDone = acc;
		askStart = TERM_START + termDone + 0.3f;
	}

	private static float lineDuration(String text, boolean check) {
		if (!check) {
			return text.length() * TYPE_CPS;
		}
		int separator = text.indexOf(" ... ");
		String label = separator >= 0 ? text.substring(0, separator) : text;
		return label.length() * TYPE_CPS + 3 * DOT_GAP + OK_PAUSE;
	}

	private void buildScenery() {
		if (width == sceneryWidth && height == sceneryHeight) {
			return;
		}
		sceneryWidth = width;
		sceneryHeight = height;
		Random r = new Random(123456789L);
		stars.clear();
		farTrees.clear();
		nearTrees.clear();
		flakes.clear();

		for (int i = 0; i < 90; i++) {
			stars.add(new int[]{r.nextInt(Math.max(1, width)), r.nextInt(Math.max(1, height / 2)), 1 + r.nextInt(2)});
		}
		for (float x = -30; x < width + 60; x += 80) {
			farTrees.add(new Tree(x + (r.nextFloat() - 0.5f) * 20, height * 0.72f + (r.nextFloat() - 0.5f) * 10, 48 + r.nextFloat() * 68, 18 + r.nextFloat() * 18));
		}
		for (float x = -40; x < width + 80; x += 160) {
			nearTrees.add(new Tree(x + (r.nextFloat() - 0.5f) * 30, height * 0.81f + (r.nextFloat() - 0.5f) * 16, 82 + r.nextFloat() * 115, 30 + r.nextFloat() * 28));
		}
		for (int i = 0; i < 80; i++) {
			flakes.add(new Flake(r.nextFloat() * width, r.nextFloat() * height, 20 + r.nextFloat() * 40, (r.nextFloat() - 0.5f) * 20));
		}
	}

	private void updateFlakes() {
		float t = ticks / 20.0f;
		for (Flake flake : flakes) {
			flake.y += flake.speed * 0.05f;
			flake.x += (flake.drift + (float) Math.sin(t * 1.3f + flake.y * 0.02f) * 10) * 0.05f;
			if (flake.y > height + 4) {
				flake.y = -4;
				flake.x = random.nextFloat() * width;
			}
			if (flake.x < -4) {
				flake.x = width + 4;
			} else if (flake.x > width + 4) {
				flake.x = -4;
			}
		}
	}

	@Override
	public void tick() {
		super.tick();
		ticks++;
		updateFlakes();
		float t = ticks / 20.0f;
		if (phase == Phase.DEATH) {
			deathSounds(t);
		} else {
			returnSounds(t);
			if (t >= RETURN_RESPAWN_AT && !respawnRequested) {
				respawnRequested = true;
				respawn();
			}
		}
	}

	private void deathSounds(float t) {
		if (ticks == 80 || ticks == 128 || ticks == 176 || ticks == 228) {
			playSound(SoundEvents.BLOCK_NOTE_BLOCK_BASEDRUM.value(), 0.35f, 0.55f);
		}
		if (ticks == 120) {
			playSound(SoundEvents.BLOCK_COMPARATOR_CLICK, 0.18f, 0.35f);
		}
		if (t >= TERM_START && t < TERM_START + termDone && ticks % 3 == 0) {
			playSound(SoundEvents.BLOCK_COMPARATOR_CLICK, 0.035f, 1.1f + random.nextFloat() * 0.9f);
		}
	}

	private void returnSounds(float t) {
		if (returnSoundStage == 0) {
			returnSoundStage = 1;
			playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 0.7f);
		}
		if (returnSoundStage == 1 && t >= 2.7f) {
			returnSoundStage = 2;
			playSound(SoundEvents.BLOCK_NOTE_BLOCK_BASEDRUM.value(), 0.5f, 0.35f);
		}
	}

	private void playSound(SoundEvent sound, float volume, float pitch) {
		if (client != null && client.player != null) {
			client.player.playSoundToPlayer(sound, SoundCategory.PLAYERS, volume, pitch);
		}
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		float t = ticks / 20.0f;
		if (phase == Phase.DEATH) {
			renderDeath(context, t);
		} else {
			renderReturn(context, t);
		}
		super.render(context, mouseX, mouseY, delta);
	}

	private void renderDeath(DrawContext context, float t) {
		drawBackground(context, t, false);
		drawScanlines(context);
		drawNoise(context, 35, 10);

		if (t >= 1.8f && t < TERM_START) {
			drawDeathBand(context, t);
		}
		if (t >= 4.0f && t < 11.4f) {
			drawDeathTitle(context, t);
		}
		if (t >= 6.0f && t < 6.25f) {
			drawNoise(context, 500, 180);
		}
		if (t >= 11.4f && t < 14.2f) {
			drawRestoreProgress(context, t);
		}
		if (t >= TERM_START) {
			drawTerminal(context, t);
		}
	}

	private void drawBackground(DrawContext context, float t, boolean returning) {
		float darkness = returning ? 1 - clamp(t / RETURN_RESPAWN_AT) : clamp(t / TERM_START);
		int top = mixColor(0xFF1A2230, 0xFF05070A, darkness);
		int bottom = mixColor(0xFF101418, 0xFF020303, darkness);
		context.fillGradient(0, 0, width, height, top, bottom);
		drawStars(context);
		drawMoon(context);
		for (Tree tree : farTrees) {
			drawPine(context, tree, t, false);
		}
		for (Tree tree : nearTrees) {
			drawPine(context, tree, t, true);
		}
		drawFlakes(context);
	}

	private static int mixColor(int from, int to, float t) {
		int alpha = Math.round(((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t);
		int red = Math.round(((from >>> 16) & 0xFF) + (((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * t);
		int green = Math.round(((from >>> 8) & 0xFF) + (((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * t);
		int blue = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
		return (alpha << 24) | (red << 16) | (green << 8) | blue;
	}

	private void drawStars(DrawContext context) {
		for (int[] star : stars) {
			int size = star[2];
			context.fill(star[0], star[1], star[0] + size, star[1] + size, 0x80FFFFFF);
		}
	}

	private void drawMoon(DrawContext context) {
		int cx = width * 4 / 5;
		int cy = height / 5;
		int radius = Math.max(18, height / 14);
		drawCircle(context, cx, cy, radius + 10, 0x20DDE5D0);
		drawCircle(context, cx, cy, radius, 0xFFE8E8D0);
	}

	private static void drawCircle(DrawContext context, int cx, int cy, int radius, int color) {
		for (int dy = -radius; dy <= radius; dy++) {
			int dx = (int) Math.sqrt(radius * radius - dy * dy);
			context.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
		}
	}

	private void drawPine(DrawContext context, Tree tree, float t, boolean near) {
		float sway = (float) Math.sin(t * 1.4f + tree.x * 0.013f) * (near ? 5 : 2);
		int color = near ? 0xFF020303 : 0xFF0A0F12;
		int tiers = 4;
		float tierHeight = tree.h / tiers;
		int rows = near ? 5 : 3;
		for (int tier = 0; tier < tiers; tier++) {
			float top = tree.base - tree.h + tier * tierHeight;
			for (int row = 0; row < rows; row++) {
				float p = (row + 1) / (float) rows;
				int y = (int) (top + p * tierHeight);
				int half = (int) (tree.w * 0.5f * p * (0.65f + tier * 0.12f));
				int offset = (int) (sway * p * (tier + 1) / tiers);
				int x = (int) tree.x + offset;
				int tierColor = near && tier == 0 && row < 2 ? 0xFF7D8881 : color;
				context.fill(x - half, y, x + half + 1, y + 1, tierColor);
			}
		}
		context.fill((int) tree.x - 2, (int) (tree.base - 8), (int) tree.x + 3, (int) tree.base, color);
	}

	private void drawFlakes(DrawContext context) {
		for (Flake flake : flakes) {
			context.fill((int) flake.x, (int) flake.y, (int) flake.x + 2, (int) flake.y + 2, 0x80FFFFFF);
		}
	}

	private void drawScanlines(DrawContext context) {
		for (int y = 0; y < height; y += 4) {
			context.fill(0, y, width, y + 1, 0x18000000);
		}
	}

	private void drawNoise(DrawContext context, int count, int alpha) {
		for (int i = 0; i < count; i++) {
			int x = random.nextInt(Math.max(1, width));
			int y = random.nextInt(Math.max(1, height));
			int shade = random.nextInt(160) + 40;
			int color = (alpha << 24) | (shade << 16) | (shade << 8) | shade;
			context.fill(x, y, x + 2, y + 2, color);
		}
	}

	private void drawDeathBand(DrawContext context, float t) {
		float open = clamp((t - 1.8f) / 1.5f);
		float eased = open * open * open;
		float exit = clamp((t - 14.2f) / 1.1f);
		float scaleY = t >= 14.2f ? Math.max(0.001f, 1 - exit * exit) : 1;
		int bandWidth = Math.round(width * (t >= 14.2f ? 1 : eased));
		int fullHeight = Math.max(1, height / 10);
		int bandHeight = Math.max(1, Math.round(fullHeight * scaleY));
		int centerY = height / 2;
		float amplitude = fullHeight * 0.08f * scaleY;
		for (int x = 0; x < bandWidth; x += 12) {
			float waveA = (float) Math.sin(x * 0.014f - t * 1.6f) * amplitude + (float) Math.cos(x * 0.025f + t * 1.3f) * amplitude * 0.6f;
			float waveB = (float) Math.sin(x * 0.011f - t * 1.2f + 1.7f) * amplitude;
			int top = centerY - bandHeight / 2 + (int) waveA;
			int bottom = centerY + bandHeight / 2 + (int) waveB;
			if (bottom <= top) {
				bottom = top + 1;
			}
			int x2 = Math.min(x + 12, bandWidth);
			context.fill(x, top, x2, bottom, 0xFF0B0D0E);
			context.fill(x, top, x2, top + 2, 0xFF252A2C);
			context.fill(x, bottom - 2, x2, bottom, 0xFF252A2C);
		}
	}

	private void drawDeathTitle(DrawContext context, float t) {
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
		int color = t >= 6.4f && t < 8.8f ? 0x808080 : RED;
		context.drawCenteredTextWithShadow(textRenderer, text, width / 2 + offsetX, height / 2 - 4 + offsetY, color);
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

	private void drawRestoreProgress(DrawContext context, float t) {
		String caption = "СОЕДИНЕНИЕ С МИРОМ ПОТЕРЯНО";
		int count = Math.min(caption.length(), (int) Math.floor((t - 11.4f) / 0.03f));
		context.drawCenteredTextWithShadow(textRenderer, caption.substring(0, Math.max(0, count)), width / 2, height / 2 + 60, GREEN);
		int pct = Math.round(jerkyProgress((t - 11.4f) / 2.4f) * 100);
		context.drawCenteredTextWithShadow(textRenderer, "ВОССТАНОВЛЕНИЕ СОХРАНЕНИЯ · " + pct + "%", width / 2, height / 2 + 84, WHITE);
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

	private void drawTerminal(DrawContext context, float t) {
		context.fill(0, 0, width, height, 0xFF030405);
		float local = t - TERM_START;
		for (int i = 0; i < termLines.size(); i++) {
			String txt = typedLine(i, local - lineStarts[i]);
			int y = 36 + i * 30;
			context.drawTextWithShadow(textRenderer, ">", 36, y, 0xC8504A);
			int textX = 36 + textRenderer.getWidth("> ") + 6;
			context.drawTextWithShadow(textRenderer, txt, textX, y, GREEN);
			if (i == termLines.size() - 1 && (ticks / 10) % 2 == 0) {
				int cursorX = textX + textRenderer.getWidth(txt) + 4;
				context.fill(cursorX, y, cursorX + 8, y + 12, 0xFFC9D8D8);
			}
		}
		if (t >= askStart) {
			drawAsk(context, t);
		}
	}

	private String typedLine(int index, float lt) {
		String line = termLines.get(index);
		if (lt <= 0) {
			return "";
		}
		if (!termChecks[index]) {
			int count = Math.min(line.length(), (int) Math.floor(lt / TYPE_CPS));
			return line.substring(0, Math.max(0, count));
		}

		int separator = line.indexOf(" ... ");
		String label = separator >= 0 ? line.substring(0, separator) : line;
		int labelCount = Math.min(label.length(), (int) Math.floor(lt / TYPE_CPS));
		StringBuilder result = new StringBuilder(label.substring(0, Math.max(0, labelCount)));
		if (labelCount >= label.length()) {
			float dotT = lt - label.length() * TYPE_CPS;
			int dots = Math.max(0, Math.min(3, (int) Math.floor(dotT / DOT_GAP)));
			result.append(".".repeat(dots));
			if (dots >= 3 && dotT >= 3 * DOT_GAP + OK_PAUSE) {
				result.append(" OK");
			}
		}
		return result.toString();
	}

	private void drawAsk(DrawContext context, float t) {
		int textWidth = Math.max(textRenderer.getWidth(askLine1), textRenderer.getWidth(askLine2));
		int boxWidth = Math.min(420, Math.max(300, textWidth + 60));
		int boxHeight = 140;
		int boxX = (width - boxWidth) / 2;
		int boxY = (height - boxHeight) / 2;
		context.fill(boxX - 4, boxY - 4, boxX + boxWidth + 4, boxY + boxHeight + 4, 0x127DFF8A);
		context.fill(boxX, boxY, boxX + boxWidth, boxY + boxHeight, 0xFF030405);
		context.fill(boxX, boxY, boxX + boxWidth, boxY + 1, 0x807DFF8A);
		context.fill(boxX, boxY + boxHeight - 1, boxX + boxWidth, boxY + boxHeight, 0x807DFF8A);
		context.fill(boxX, boxY, boxX + 1, boxY + boxHeight, 0x807DFF8A);
		context.fill(boxX + boxWidth - 1, boxY, boxX + boxWidth, boxY + boxHeight, 0x807DFF8A);

		String all = askLine1 + "\n" + askLine2;
		int count = Math.min(all.length(), (int) Math.floor((t - askStart) / TYPE_CPS));
		String line1 = askLine1.substring(0, Math.min(askLine1.length(), Math.max(0, count)));
		String line2 = "";
		if (count > askLine1.length() + 1) {
			line2 = askLine2.substring(0, Math.min(askLine2.length(), count - askLine1.length() - 1));
		}

		context.drawCenteredTextWithShadow(textRenderer, line1, width / 2, boxY + 24, GREEN);
		context.drawCenteredTextWithShadow(textRenderer, line2, width / 2, boxY + 52, GREEN);

		int yesWidth = textRenderer.getWidth("[Y]") + 20;
		int noWidth = textRenderer.getWidth("[N]") + 20;
		int totalWidth = yesWidth + noWidth + 16;
		int startX = width / 2 - totalWidth / 2;
		yesX = startX;
		yesY = boxY + 96;
		yesHeight = 24;
		noX = startX + yesWidth + 16;
		noY = yesY;
		noHeight = 24;
		drawTermButton(context, yesX, yesY, yesWidth, yesHeight, "[Y]");
		drawTermButton(context, noX, noY, noWidth, noHeight, "[N]");
	}

	private void drawTermButton(DrawContext context, int x, int y, int w, int h, String label) {
		context.fill(x, y, x + w, y + h, 0xFF030405);
		context.fill(x, y, x + w, y + 1, 0x807DFF8A);
		context.fill(x, y + h - 1, x + w, y + h, 0x807DFF8A);
		context.fill(x, y, x + 1, y + h, 0x807DFF8A);
		context.fill(x + w - 1, y, x + w, y + h, 0x807DFF8A);
		context.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + 6, GREEN);
	}

	private boolean askReady() {
		return phase == Phase.DEATH && ticks / 20.0f >= askStart + (askLine1.length() + 1 + askLine2.length()) * TYPE_CPS;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (askReady() && button == 0) {
			if (inside(mouseX, mouseY, yesX, yesY, yesWidth, yesHeight)) {
				startReturn();
				return true;
			}
			if (inside(mouseX, mouseY, noX, noY, noWidth, noHeight)) {
				quitToTitle();
				return true;
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (askReady()) {
			if (keyCode == GLFW.GLFW_KEY_Y) {
				startReturn();
				return true;
			}
			if (keyCode == GLFW.GLFW_KEY_N) {
				quitToTitle();
				return true;
			}
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	private static boolean inside(double x, double y, int rx, int ry, int rw, int rh) {
		return x >= rx && x <= rx + rw && y >= ry && y <= ry + rh;
	}

	private void startReturn() {
		phase = Phase.RETURN;
		ticks = 0;
		returnSoundStage = 0;
		respawnRequested = false;
	}

	private void renderReturn(DrawContext context, float t) {
		if (t < 0.25f) {
			context.fill(0, 0, width, height, 0xFF030405);
			drawNoise(context, 1200, 220);
			return;
		}
		drawBackground(context, t, true);
		drawScanlines(context);

		String title = "Возвращение";
		int titleCount = Math.min(title.length(), (int) Math.floor(t / 0.045f));
		context.drawCenteredTextWithShadow(textRenderer, title.substring(0, Math.max(0, titleCount)), width / 2, height / 2 - 20, WHITE);

		String caption = "СИГНАЛ СТАБИЛИЗИРОВАН";
		int captionCount = Math.min(caption.length(), (int) Math.floor((t - 0.65f) / 0.025f));
		if (captionCount > 0) {
			context.drawCenteredTextWithShadow(textRenderer, caption.substring(0, captionCount), width / 2, height / 2 + 20, GREEN);
		}

		if (t >= 2.7f) {
			float peak = clamp((t - 2.7f) / 3.6f);
			float collapse = clamp((t - 6.3f) / 0.6f);
			float scaleY = Math.max(0.004f, 1 - collapse * collapse * 0.996f);
			int lineHeight = Math.max(1, Math.round(height * scaleY));
			int alpha = Math.round(255 * peak * peak);
			int color = (alpha << 24) | 0x00FFFFFF;
			context.fill(0, (height - lineHeight) / 2, width, (height + lineHeight) / 2, color);
		}
	}

	private void respawn() {
		if (client.player != null) {
			client.player.requestRespawn();
		}
		client.setScreen(null);
	}

	private void quitToTitle() {
		if (client.world != null) {
			client.world.disconnect();
		}
		client.disconnect(new MessageScreen(Text.translatable("menu.savingLevel")));
		client.setScreen(new TitleScreen());
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	private static float clamp(float value) {
		return Math.max(0, Math.min(1, value));
	}
}
