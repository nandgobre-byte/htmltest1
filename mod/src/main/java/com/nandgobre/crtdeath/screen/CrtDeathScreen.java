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

	private enum Phase {
		DEATH,
		RETURN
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

	@Override
	public void tick() {
		super.tick();
		ticks++;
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
		context.fill(0, 0, width, height, 0xFF030405);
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
		int y = height / 2 - bandHeight / 2;
		context.fill(0, y, bandWidth, y + bandHeight, 0xFF0B0D0E);
		context.fill(0, y, bandWidth, y + 2, 0xFF252A2C);
		context.fill(0, y + bandHeight - 2, bandWidth, y + bandHeight, 0xFF252A2C);
	}

	private void drawDeathTitle(DrawContext context, float t) {
		String text = "СМЕРТЬ";
		int offsetX = 0;
		int offsetY = 0;
		if (t < 8.8f && random.nextFloat() < 0.08f) {
			offsetX = random.nextInt(17) - 8;
			offsetY = random.nextInt(9) - 4;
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
		float local = t - TERM_START;
		for (int i = 0; i < termLines.size(); i++) {
			String txt = typedLine(i, local - lineStarts[i]);
			int y = 36 + i * 24;
			context.drawTextWithShadow(textRenderer, "> " + txt, 36, y, GREEN);
			if (i == termLines.size() - 1 && (ticks / 10) % 2 == 0) {
				int cursorX = 36 + textRenderer.getWidth("> " + txt) + 4;
				context.fill(cursorX, y, cursorX + 8, y + 12, 0xFF7DFF8A);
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
		int boxWidth = Math.min(420, width - 40);
		int boxHeight = 116;
		int boxX = (width - boxWidth) / 2;
		int boxY = (height - boxHeight) / 2;
		context.fill(boxX, boxY, boxX + boxWidth, boxY + boxHeight, 0xFF7DFF8A);
		context.fill(boxX + 2, boxY + 2, boxX + boxWidth - 2, boxY + boxHeight - 2, 0xFF030405);

		String all = askLine1 + "\n" + askLine2;
		int count = Math.min(all.length(), (int) Math.floor((t - askStart) / TYPE_CPS));
		String line1 = askLine1.substring(0, Math.min(askLine1.length(), Math.max(0, count)));
		String line2 = "";
		if (count > askLine1.length() + 1) {
			line2 = askLine2.substring(0, Math.min(askLine2.length(), count - askLine1.length() - 1));
		}

		int line1Y = boxY + 30;
		int line2Y = boxY + 66;
		context.drawCenteredTextWithShadow(textRenderer, line1, width / 2, line1Y, GREEN);
		context.drawCenteredTextWithShadow(textRenderer, line2, width / 2, line2Y, GREEN);

		yesX = width / 2 - textRenderer.getWidth(askLine1) / 2 - 8;
		yesY = line1Y - 4;
		yesWidth = textRenderer.getWidth(askLine1) + 16;
		yesHeight = 20;
		noX = width / 2 - textRenderer.getWidth(askLine2) / 2 - 8;
		noY = line2Y - 4;
		noWidth = textRenderer.getWidth(askLine2) + 16;
		noHeight = 20;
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
		context.fill(0, 0, width, height, 0xFF030405);
		if (t < 0.25f) {
			drawNoise(context, 1200, 220);
			return;
		}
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
