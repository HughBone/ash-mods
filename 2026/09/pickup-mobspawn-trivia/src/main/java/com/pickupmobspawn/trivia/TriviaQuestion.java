package com.pickupmobspawn.trivia;

import java.util.List;

/**
 * One multiple-choice question. {@code choices} is always exactly four entries,
 * matching the letters A-D the player types to answer.
 */
public record TriviaQuestion(String question, List<String> choices, int answerIndex) {
	public static final int CHOICE_COUNT = 4;

	public TriviaQuestion {
		choices = List.copyOf(choices);
	}

	/** The letter the player has to type for the correct choice. */
	public char answerLetter() {
		return (char) ('A' + answerIndex);
	}

	/** {@code 'A'} -> 0, and -1 for anything that is not one of our letters. */
	public static int letterToIndex(char letter) {
		int index = Character.toUpperCase(letter) - 'A';
		return index >= 0 && index < CHOICE_COUNT ? index : -1;
	}
}
