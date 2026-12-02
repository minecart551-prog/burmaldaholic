package dev.nezo.burmaldaholic.client.ui.compat;

import dev.nezo.burmaldaholic.client.input.Inputs;

/** 26.x's key event record; 1.20.1's hooks take {@code (int keyCode, int scanCode, int modifiers)}. */
public record KeyEvent(int key, int scancode, int modifiers) {
	public boolean isEscape() {
		return key == Inputs.KEY_ESCAPE;
	}

	public boolean isUp() {
		return key == Inputs.KEY_UP;
	}

	public boolean isDown() {
		return key == Inputs.KEY_DOWN;
	}

	public boolean isLeft() {
		return key == Inputs.KEY_LEFT;
	}

	public boolean isRight() {
		return key == Inputs.KEY_RIGHT;
	}

	public boolean isConfirmation() {
		return key == Inputs.KEY_RETURN || key == Inputs.KEY_NUMPADENTER;
	}

	/** Ctrl+A, the select-all shortcut 26.x names. */
	public boolean isSelection() {
		return (modifiers & Inputs.MOD_CONTROL) != 0 && key == Inputs.KEY_A;
	}

	/** Ctrl+V / Shift+Insert. */
	public boolean isPaste() {
		return ((modifiers & Inputs.MOD_CONTROL) != 0 && key == Inputs.KEY_V)
				|| ((modifiers & Inputs.MOD_SHIFT) != 0 && key == Inputs.KEY_INSERT);
	}
}
