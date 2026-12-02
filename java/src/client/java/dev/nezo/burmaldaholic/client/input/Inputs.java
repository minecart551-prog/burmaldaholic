package dev.nezo.burmaldaholic.client.input;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Mouse buttons and key codes, read from {@link InputConstants} at class-init instead of being inlined.
 *
 * <p>Every field is initialised through {@link #key(int)}: a method call is not a constant expression, so javac emits no
 * {@code ConstantValue} attribute and callers always load the number at runtime. That keeps the values coming from the
 * running game (the mod was written for a version that renumbered buttons and keys) instead of baking compiled-in
 * literals into every caller. Never compare raw button or key numbers anywhere else in the mod.
 *
 * <p>Do not go back to reflecting on {@code InputConstants} field names: Fabric remaps the game to intermediary names at
 * runtime, so {@code getField("MOUSE_BUTTON_LEFT")} throws {@link NoSuchFieldException} on a production client
 * (0.2.0 crashed on startup that way). Direct field references are remapped by Loom and stay correct.
 */
public final class Inputs {
	private Inputs() {}

	public static final int MOUSE_LEFT = key(InputConstants.MOUSE_BUTTON_LEFT);
	public static final int MOUSE_RIGHT = key(InputConstants.MOUSE_BUTTON_RIGHT);
	public static final int MOUSE_MIDDLE = key(InputConstants.MOUSE_BUTTON_MIDDLE);

	public static boolean isLeft(int button) {
		return button == MOUSE_LEFT;
	}

	public static boolean isRight(int button) {
		return button == MOUSE_RIGHT;
	}

	public static boolean isMiddle(int button) {
		return button == MOUSE_MIDDLE;
	}

	/** Modifier bits of the running version ({@code InputConstants.MOD_*}; GLFW on 26.2, SDL3 on 26.3). */
	public static final int MOD_SHIFT = glfw(org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT);
	public static final int MOD_CONTROL = glfw(org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL);

	/** True when {@code mods} (a key / mouse event's modifiers) has Shift held. */
	public static boolean shift(int mods) {
		return (mods & MOD_SHIFT) != 0;
	}

	/** True when {@code mods} has Control held. */
	public static boolean ctrl(int mods) {
		return (mods & MOD_CONTROL) != 0;
	}

	public static final int KEY_0 = key(InputConstants.KEY_0);
	public static final int KEY_1 = key(InputConstants.KEY_1);
	public static final int KEY_2 = key(InputConstants.KEY_2);
	public static final int KEY_3 = key(InputConstants.KEY_3);
	public static final int KEY_4 = key(InputConstants.KEY_4);
	public static final int KEY_5 = key(InputConstants.KEY_5);
	public static final int KEY_6 = key(InputConstants.KEY_6);
	public static final int KEY_7 = key(InputConstants.KEY_7);
	public static final int KEY_8 = key(InputConstants.KEY_8);
	public static final int KEY_9 = key(InputConstants.KEY_9);
	public static final int KEY_A = key(InputConstants.KEY_A);
	public static final int KEY_ADD = key(InputConstants.KEY_ADD);
	public static final int KEY_APOSTROPHE = key(InputConstants.KEY_APOSTROPHE);
	public static final int KEY_B = key(InputConstants.KEY_B);
	public static final int KEY_BACKSLASH = key(InputConstants.KEY_BACKSLASH);
	public static final int KEY_BACKSPACE = key(InputConstants.KEY_BACKSPACE);
	public static final int KEY_C = key(InputConstants.KEY_C);
	public static final int KEY_CAPSLOCK = key(InputConstants.KEY_CAPSLOCK);
	public static final int KEY_COMMA = key(InputConstants.KEY_COMMA);
	public static final int KEY_D = key(InputConstants.KEY_D);
	public static final int KEY_DELETE = key(InputConstants.KEY_DELETE);
	public static final int KEY_DOWN = key(InputConstants.KEY_DOWN);
	public static final int KEY_E = key(InputConstants.KEY_E);
	public static final int KEY_END = key(InputConstants.KEY_END);
	public static final int KEY_EQUALS = key(InputConstants.KEY_EQUALS);
	public static final int KEY_ESCAPE = key(InputConstants.KEY_ESCAPE);
	public static final int KEY_F = key(InputConstants.KEY_F);
	public static final int KEY_F1 = key(InputConstants.KEY_F1);
	public static final int KEY_F10 = key(InputConstants.KEY_F10);
	public static final int KEY_F11 = key(InputConstants.KEY_F11);
	public static final int KEY_F12 = key(InputConstants.KEY_F12);
	public static final int KEY_F13 = key(InputConstants.KEY_F13);
	public static final int KEY_F14 = key(InputConstants.KEY_F14);
	public static final int KEY_F15 = key(InputConstants.KEY_F15);
	public static final int KEY_F16 = key(InputConstants.KEY_F16);
	public static final int KEY_F17 = key(InputConstants.KEY_F17);
	public static final int KEY_F18 = key(InputConstants.KEY_F18);
	public static final int KEY_F19 = key(InputConstants.KEY_F19);
	public static final int KEY_F2 = key(InputConstants.KEY_F2);
	public static final int KEY_F20 = key(InputConstants.KEY_F20);
	public static final int KEY_F21 = key(InputConstants.KEY_F21);
	public static final int KEY_F22 = key(InputConstants.KEY_F22);
	public static final int KEY_F23 = key(InputConstants.KEY_F23);
	public static final int KEY_F24 = key(InputConstants.KEY_F24);
	public static final int KEY_F3 = key(InputConstants.KEY_F3);
	public static final int KEY_F4 = key(InputConstants.KEY_F4);
	public static final int KEY_F5 = key(InputConstants.KEY_F5);
	public static final int KEY_F6 = key(InputConstants.KEY_F6);
	public static final int KEY_F7 = key(InputConstants.KEY_F7);
	public static final int KEY_F8 = key(InputConstants.KEY_F8);
	public static final int KEY_F9 = key(InputConstants.KEY_F9);
	public static final int KEY_G = key(InputConstants.KEY_G);
	public static final int KEY_GRAVE = key(InputConstants.KEY_GRAVE);
	public static final int KEY_H = key(InputConstants.KEY_H);
	public static final int KEY_HOME = key(InputConstants.KEY_HOME);
	public static final int KEY_I = key(InputConstants.KEY_I);
	public static final int KEY_INSERT = key(InputConstants.KEY_INSERT);
	public static final int KEY_J = key(InputConstants.KEY_J);
	public static final int KEY_K = key(InputConstants.KEY_K);
	public static final int KEY_L = key(InputConstants.KEY_L);
	public static final int KEY_LALT = key(InputConstants.KEY_LALT);
	public static final int KEY_LBRACKET = key(InputConstants.KEY_LBRACKET);
	public static final int KEY_LCONTROL = key(InputConstants.KEY_LCONTROL);
	public static final int KEY_LEFT = key(InputConstants.KEY_LEFT);
	public static final int KEY_LSHIFT = key(InputConstants.KEY_LSHIFT);
	public static final int KEY_M = key(InputConstants.KEY_M);
	public static final int KEY_MINUS = key(InputConstants.KEY_MINUS);
	public static final int KEY_MULTIPLY = key(InputConstants.KEY_MULTIPLY);
	public static final int KEY_N = key(InputConstants.KEY_N);
	public static final int KEY_NUMLOCK = key(InputConstants.KEY_NUMLOCK);
	public static final int KEY_NUMPAD0 = key(InputConstants.KEY_NUMPAD0);
	public static final int KEY_NUMPAD1 = key(InputConstants.KEY_NUMPAD1);
	public static final int KEY_NUMPAD2 = key(InputConstants.KEY_NUMPAD2);
	public static final int KEY_NUMPAD3 = key(InputConstants.KEY_NUMPAD3);
	public static final int KEY_NUMPAD4 = key(InputConstants.KEY_NUMPAD4);
	public static final int KEY_NUMPAD5 = key(InputConstants.KEY_NUMPAD5);
	public static final int KEY_NUMPAD6 = key(InputConstants.KEY_NUMPAD6);
	public static final int KEY_NUMPAD7 = key(InputConstants.KEY_NUMPAD7);
	public static final int KEY_NUMPAD8 = key(InputConstants.KEY_NUMPAD8);
	public static final int KEY_NUMPAD9 = key(InputConstants.KEY_NUMPAD9);
	public static final int KEY_NUMPADCOMMA = key(InputConstants.KEY_NUMPADCOMMA);
	public static final int KEY_NUMPADENTER = key(InputConstants.KEY_NUMPADENTER);
	public static final int KEY_NUMPADEQUALS = key(InputConstants.KEY_NUMPADEQUALS);
	public static final int KEY_O = key(InputConstants.KEY_O);
	public static final int KEY_P = key(InputConstants.KEY_P);
	public static final int KEY_PAGEDOWN = key(InputConstants.KEY_PAGEDOWN);
	public static final int KEY_PAGEUP = key(InputConstants.KEY_PAGEUP);
	public static final int KEY_PAUSE = key(InputConstants.KEY_PAUSE);
	public static final int KEY_PERIOD = key(InputConstants.KEY_PERIOD);
	public static final int KEY_PRINTSCREEN = key(InputConstants.KEY_PRINTSCREEN);
	public static final int KEY_Q = key(InputConstants.KEY_Q);
	public static final int KEY_R = key(InputConstants.KEY_R);
	public static final int KEY_RALT = key(InputConstants.KEY_RALT);
	public static final int KEY_RBRACKET = key(InputConstants.KEY_RBRACKET);
	public static final int KEY_RCONTROL = key(InputConstants.KEY_RCONTROL);
	public static final int KEY_RETURN = key(InputConstants.KEY_RETURN);
	public static final int KEY_RIGHT = key(InputConstants.KEY_RIGHT);
	public static final int KEY_RSHIFT = key(InputConstants.KEY_RSHIFT);
	public static final int KEY_S = key(InputConstants.KEY_S);
	public static final int KEY_SCROLLLOCK = key(InputConstants.KEY_SCROLLLOCK);
	public static final int KEY_SEMICOLON = key(InputConstants.KEY_SEMICOLON);
	public static final int KEY_SLASH = key(InputConstants.KEY_SLASH);
	public static final int KEY_SPACE = key(InputConstants.KEY_SPACE);
	public static final int KEY_T = key(InputConstants.KEY_T);
	public static final int KEY_TAB = key(InputConstants.KEY_TAB);
	public static final int KEY_U = key(InputConstants.KEY_U);
	public static final int KEY_UP = key(InputConstants.KEY_UP);
	public static final int KEY_V = key(InputConstants.KEY_V);
	public static final int KEY_W = key(InputConstants.KEY_W);
	public static final int KEY_X = key(InputConstants.KEY_X);
	public static final int KEY_Y = key(InputConstants.KEY_Y);
	public static final int KEY_Z = key(InputConstants.KEY_Z);

	/** Returns its argument: keeps the field a runtime read rather than a compile-time constant. */
	private static int key(int value) {
		return value;
	}

	/** Returns its argument: keeps the field a runtime read rather than a compile-time constant. */
	private static int glfw(int value) {
		return value;
	}
}
