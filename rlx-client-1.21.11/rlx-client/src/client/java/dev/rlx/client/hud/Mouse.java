package dev.rlx.client.hud;

import org.lwjgl.glfw.GLFW;

/** Liest den Maus-Status direkt von GLFW (unabhaengig von Minecrafts Maus-Handler). */
public final class Mouse {
	private Mouse() {
	}

	private static boolean down(int button) {
		long window = GLFW.glfwGetCurrentContext();
		return window != 0L && GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS;
	}

	public static boolean left() {
		return down(GLFW.GLFW_MOUSE_BUTTON_LEFT);
	}

	public static boolean right() {
		return down(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
	}
}
