package com.pickupmobspawn.client;

import java.util.List;

import com.pickupmobspawn.trivia.TriviaQuestion;
import com.pickupmobspawn.trivia.net.TriviaAnswerPayload;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

/**
 * A small trivia panel in the middle of the screen: the question on top and a 2x2 grid
 * of answer buttons below. It cannot be closed until the server says the answer was
 * right.
 *
 * <p>Kept deliberately compact and drawn without the usual blurred backdrop, so the
 * world stays visible around it and the whole thing survives a tight crop for vertical
 * video.
 */
public class TriviaScreen extends Screen {
	/** Vanilla hotbar width; the panel, border included, matches it exactly. */
	private static final int HOTBAR_WIDTH = 182;
	private static final int BORDER = 1;

	private static final int BUTTON_HEIGHT = 20;
	private static final int GAP = 2;
	private static final int PADDING = 4;
	private static final int PANEL_WIDTH = HOTBAR_WIDTH - BORDER * 2;
	private static final int INNER_WIDTH = PANEL_WIDTH - PADDING * 2;
	private static final int BUTTON_WIDTH = (INNER_WIDTH - GAP) / 2;

	/** Long questions wrap; past this many lines the panel would stop being small. */
	private static final int MAX_QUESTION_LINES = 5;

	/** How long "Correct!" stays up before the panel goes away, in ticks. */
	private static final int CLOSE_DELAY = 15;

	private static final int PANEL_COLOR = 0xD0101018;
	private static final int BORDER_COLOR = 0xFFFFAA00;
	private static final int QUESTION_COLOR = 0xFFFFFFFF;

	private final String question;
	private final List<String> choices;

	/** Wrong guesses stay greyed out, and survive the screen being rebuilt on resize. */
	private final boolean[] ruledOut = new boolean[TriviaQuestion.CHOICE_COUNT];
	private final Button[] buttons = new Button[TriviaQuestion.CHOICE_COUNT];

	private Component status = Component.literal("Answer to move!");
	private int statusColor = 0xFFFFAA00;

	/** Which button was clicked last, so a WRONG reply knows what to grey out. */
	private int lastGuess = -1;
	private boolean waitingForReply = false;
	private boolean solved = false;
	private int closeTimer = 0;

	private int panelX;
	private int panelY;
	private int panelHeight;
	private List<FormattedCharSequence> questionLines = List.of();

	public TriviaScreen(String question, List<String> choices) {
		super(Component.literal("Trivia"));
		this.question = question;
		this.choices = choices;
	}

	@Override
	protected void init() {
		questionLines = font.split(Component.literal(question), INNER_WIDTH);
		if (questionLines.size() > MAX_QUESTION_LINES) {
			questionLines = questionLines.subList(0, MAX_QUESTION_LINES);
		}

		int textHeight = font.lineHeight + GAP + questionLines.size() * (font.lineHeight + 1);
		panelHeight = PADDING + textHeight + GAP + BUTTON_HEIGHT * 2 + GAP + PADDING;
		panelX = (width - PANEL_WIDTH) / 2;
		panelY = (height - panelHeight) / 2;

		int buttonsY = panelY + PADDING + textHeight + GAP;
		for (int i = 0; i < TriviaQuestion.CHOICE_COUNT; i++) {
			int choice = i;
			int x = panelX + PADDING + (i % 2) * (BUTTON_WIDTH + GAP);
			int y = buttonsY + (i / 2) * (BUTTON_HEIGHT + GAP);

			String label = (char) ('A' + i) + ") " + (i < choices.size() ? choices.get(i) : "");
			buttons[i] = addRenderableWidget(Button.builder(Component.literal(label), button -> guess(choice))
				.bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT)
				.build());
		}

		updateButtons();
	}

	private void guess(int choice) {
		if (waitingForReply || solved || ruledOut[choice]) {
			return;
		}

		lastGuess = choice;
		waitingForReply = true;
		updateButtons();
		ClientPlayNetworking.send(new TriviaAnswerPayload(choice));
	}

	public void onWrong() {
		waitingForReply = false;
		if (lastGuess >= 0) {
			ruledOut[lastGuess] = true;
		}

		status = Component.literal("Wrong! Try again");
		statusColor = 0xFFFF5555;
		updateButtons();
		playSound(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS, 0.6F));
	}

	public void onCorrect() {
		waitingForReply = false;
		solved = true;
		closeTimer = CLOSE_DELAY;

		status = Component.literal("Correct!");
		statusColor = 0xFF55FF55;
		updateButtons();
		playSound(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0F));
	}

	private void updateButtons() {
		for (int i = 0; i < buttons.length; i++) {
			if (buttons[i] != null) {
				// After a correct answer only the right button stays lit.
				buttons[i].active = solved ? i == lastGuess : !ruledOut[i] && !waitingForReply;
			}
		}
	}

	private void playSound(SimpleSoundInstance sound) {
		minecraft.getSoundManager().play(sound);
	}

	public boolean isSolved() {
		return solved;
	}

	@Override
	public void tick() {
		if (solved && --closeTimer <= 0) {
			close();
		}
	}

	/** The only way this screen goes away, other than a cancel from the server. */
	void close() {
		solved = true;
		if (minecraft.gui.screen() == this) {
			minecraft.gui.setScreen(null);
		}
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void onClose() {
		// Anything that asks politely to close us is ignored until the answer is right.
		if (solved) {
			close();
		}
	}

	/** Keep the world running, and keep the mob-spawn prank dangerous, while answering. */
	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** No blur or dimming: the world should stay fully visible behind the small panel. */
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		int right = panelX + PANEL_WIDTH;
		int bottom = panelY + panelHeight;

		graphics.fill(panelX - BORDER, panelY - BORDER, right + BORDER, bottom + BORDER, BORDER_COLOR);
		graphics.fill(panelX, panelY, right, bottom, PANEL_COLOR);

		int centerX = panelX + PANEL_WIDTH / 2;
		int y = panelY + PADDING;
		graphics.centeredText(font, status, centerX, y, statusColor);

		y += font.lineHeight + GAP;
		for (FormattedCharSequence line : questionLines) {
			graphics.centeredText(font, line, centerX, y, QUESTION_COLOR);
			y += font.lineHeight + 1;
		}

		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}
}
