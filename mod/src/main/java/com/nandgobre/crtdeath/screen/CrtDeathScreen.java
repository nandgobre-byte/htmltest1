package com.nandgobre.crtdeath.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CrtDeathScreen extends Screen {
	private static final Identifier DEATH_MUSIC_ID = Identifier.of("crtdeath", "death_music");
	private static final Identifier FRAME_TEXTURE_ID = Identifier.of("crtdeath", "frame");
	private static final float TYPE_CPS = 0.025f;
	private static final float DOT_GAP = 0.4f;
	private static final float OK_PAUSE = 0.25f;
	private static final float LINE_GAP = 0.25f;
	private static final float TERM_START = 15.3f;
	private static final float RETURN_RESPAWN_AT = 7.2f;

	private final Random random = new Random();
	private final List<String> termLines = new ArrayList<>();
	private final boolean[] termChecks = {false, false, false, true, true, false, false};
	private final float[] lineStarts = new float[7];
	private final String askLine1 = "Y - Возродиться";
	private final String askLine2 = "N - Главное меню";
	private final CrtFrameRenderer renderer = new CrtFrameRenderer();
	private String score = "123";
	private float termDone;
	private float askStart;
	private int ticks;
	private Phase phase = Phase.DEATH;
	private boolean respawnRequested;
	private int returnSoundStage;
	private PositionedSoundInstance musicInstance;
	private boolean musicStarted;
	private BufferedImage frameImage;
	private NativeImageBackedTexture frameTexture;
	private int frameWidth = -1;
	private int frameHeight = -1;
	private int lastRenderedTicks = -1;
	private int lastMouseX = -1;
	private int lastMouseY = -1;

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
		if (client != null && frameTexture != null) {
			client.getTextureManager().destroyTexture(FRAME_TEXTURE_ID);
			frameTexture = null;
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
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		ensureFrameTexture();
		float t = ticks / 20.0f;
		boolean returning = phase == Phase.RETURN;
		boolean needsRender = frameTexture == null || ticks != lastRenderedTicks || mouseX != lastMouseX || mouseY != lastMouseY;
		if (needsRender) {
			List<String> lines = new ArrayList<>();
			String visibleAsk1 = "";
			String visibleAsk2 = "";
			boolean askVisible = false;
			if (!returning && t >= TERM_START) {
				for (int i = 0; i < termLines.size(); i++) {
					lines.add(typedLine(i, (t - TERM_START) - lineStarts[i]));
				}
				if (t >= askStart) {
					String all = askLine1 + "\n" + askLine2;
					int count = Math.min(all.length(), (int) Math.floor((t - askStart) / TYPE_CPS));
					visibleAsk1 = askLine1.substring(0, Math.min(askLine1.length(), Math.max(0, count)));
					if (count > askLine1.length() + 1) {
						visibleAsk2 = askLine2.substring(0, Math.min(askLine2.length(), count - askLine1.length() - 1));
					}
					askVisible = true;
				}
			}
			renderer.render(frameImage, t, returning, lines, visibleAsk1, visibleAsk2, askVisible, mouseX, mouseY);
			copyFrameToTexture();
			lastRenderedTicks = ticks;
			lastMouseX = mouseX;
			lastMouseY = mouseY;
		}
		context.drawTexture(FRAME_TEXTURE_ID, 0, 0, width, height, 0.0f, 0.0f, frameWidth, frameHeight, frameWidth, frameHeight);
		super.render(context, mouseX, mouseY, delta);
	}

	private void ensureFrameTexture() {
		if (frameTexture != null && frameWidth == width && frameHeight == height) {
			return;
		}
		if (client != null && frameTexture != null) {
			client.getTextureManager().destroyTexture(FRAME_TEXTURE_ID);
		}
		frameWidth = width;
		frameHeight = height;
		frameImage = new BufferedImage(frameWidth, frameHeight, BufferedImage.TYPE_INT_ARGB);
		NativeImage nativeImage = new NativeImage(frameWidth, frameHeight, false);
		frameTexture = new NativeImageBackedTexture(nativeImage);
		frameTexture.setFilter(false, false);
		if (client != null) {
			client.getTextureManager().registerTexture(FRAME_TEXTURE_ID, frameTexture);
		}
		lastRenderedTicks = -1;
	}

	private void copyFrameToTexture() {
		NativeImage nativeImage = frameTexture.getImage();
		int[] pixels = ((DataBufferInt) frameImage.getRaster().getDataBuffer()).getData();
		int index = 0;
		for (int y = 0; y < frameHeight; y++) {
			for (int x = 0; x < frameWidth; x++) {
				int argb = pixels[index++];
				int abgr = (argb & 0xFF00FF00) | ((argb & 0x00FF0000) >>> 16) | ((argb & 0x000000FF) << 16);
				nativeImage.setColor(x, y, abgr);
			}
		}
		frameTexture.upload();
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

	private boolean askReady() {
		return phase == Phase.DEATH && ticks / 20.0f >= askStart + (askLine1.length() + 1 + askLine2.length()) * TYPE_CPS;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (askReady() && button == 0) {
			Rectangle yes = renderer.getYesRect();
			Rectangle no = renderer.getNoRect();
			if (yes != null && yes.contains(mouseX, mouseY)) {
				startReturn();
				return true;
			}
			if (no != null && no.contains(mouseX, mouseY)) {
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

	private void startReturn() {
		phase = Phase.RETURN;
		ticks = 0;
		returnSoundStage = 0;
		respawnRequested = false;
		lastRenderedTicks = -1;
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
}
