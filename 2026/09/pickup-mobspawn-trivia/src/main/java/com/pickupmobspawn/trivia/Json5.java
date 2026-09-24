package com.pickupmobspawn.trivia;

/**
 * Turns the JSON5 a hand-edited config actually uses into something Gson's lenient
 * reader accepts.
 *
 * <p>Gson already handles unquoted keys and single-quoted strings, but rejects comments
 * and trailing commas, which are the two features that make a config file pleasant to
 * edit. This strips both, preserving anything inside a string literal.
 */
final class Json5 {
	private Json5() {
	}

	static String toJson(String source) {
		StringBuilder out = new StringBuilder(source.length());

		for (int i = 0; i < source.length(); i++) {
			char c = source.charAt(i);

			if (c == '"' || c == '\'') {
				i = copyString(source, i, c, out);
				continue;
			}

			if (c == '/' && i + 1 < source.length()) {
				char next = source.charAt(i + 1);

				if (next == '/') {
					// Line comment: skip to the newline but keep it, so reported line
					// numbers still match the file the user is looking at.
					while (i < source.length() && source.charAt(i) != '\n') {
						i++;
					}
					out.append('\n');
					continue;
				}

				if (next == '*') {
					i = skipBlockComment(source, i, out);
					continue;
				}
			}

			if (c == ',' && isTrailingComma(source, i)) {
				continue;
			}

			out.append(c);
		}

		return out.toString();
	}

	/** Copies a string literal verbatim, honouring backslash escapes. */
	private static int copyString(String source, int start, char quote, StringBuilder out) {
		out.append(quote);

		for (int i = start + 1; i < source.length(); i++) {
			char c = source.charAt(i);
			out.append(c);

			if (c == '\\' && i + 1 < source.length()) {
				out.append(source.charAt(++i));
				continue;
			}

			if (c == quote) {
				return i;
			}
		}

		return source.length();
	}

	/** Replaces the comment with its newlines so line numbers stay put. */
	private static int skipBlockComment(String source, int start, StringBuilder out) {
		for (int i = start + 2; i < source.length(); i++) {
			char c = source.charAt(i);

			if (c == '\n') {
				out.append('\n');
				continue;
			}

			if (c == '*' && i + 1 < source.length() && source.charAt(i + 1) == '/') {
				return i + 1;
			}
		}

		return source.length();
	}

	/** A comma is trailing when the next thing that is not space or a comment closes a block. */
	private static boolean isTrailingComma(String source, int commaIndex) {
		for (int i = commaIndex + 1; i < source.length(); i++) {
			char c = source.charAt(i);

			if (Character.isWhitespace(c)) {
				continue;
			}

			if (c == '/' && i + 1 < source.length()) {
				char next = source.charAt(i + 1);

				if (next == '/') {
					while (i < source.length() && source.charAt(i) != '\n') {
						i++;
					}
					continue;
				}

				if (next == '*') {
					int end = source.indexOf("*/", i + 2);
					if (end < 0) {
						return false;
					}
					i = end + 1;
					continue;
				}
			}

			return c == '}' || c == ']';
		}

		return false;
	}
}
