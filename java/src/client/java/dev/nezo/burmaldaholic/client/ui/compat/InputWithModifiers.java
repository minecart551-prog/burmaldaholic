package dev.nezo.burmaldaholic.client.ui.compat;

/**
 * 26.x passes the press input to {@code Button#onPress}; 1.20.1 has no such argument, so the ported buttons keep the
 * parameter and this supplies an empty one when a caller needs it.
 */
public record InputWithModifiers(int key, int scancode, int modifiers) {
	public static final InputWithModifiers NONE = new InputWithModifiers(-1, 0, 0);
}
