package dev.rlx.client;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

/** Borderless Fullscreen: Fenster ohne Rahmen ueber den ganzen Bildschirm (per GLFW). */
public final class Borderless {
	private static boolean startupDone;

	private Borderless() {
	}

	/** Beim ersten Tick die gespeicherte Einstellung anwenden. */
	public static void tick() {
		if (startupDone) {
			return;
		}
		startupDone = true;
		if (RlxConfig.borderless) {
			apply(true, false);
		}
	}

	public static void set(boolean on) {
		RlxConfig.borderless = on;
		apply(on, true);
		RlxConfig.save();
	}

	private static void apply(boolean on, boolean remember) {
		long window = GLFW.glfwGetCurrentContext();
		if (window == 0L) {
			return;
		}
		if (on) {
			if (remember || RlxConfig.winW <= 0) {
				int[] x = new int[1];
				int[] y = new int[1];
				int[] w = new int[1];
				int[] h = new int[1];
				GLFW.glfwGetWindowPos(window, x, y);
				GLFW.glfwGetWindowSize(window, w, h);
				RlxConfig.winX = x[0];
				RlxConfig.winY = y[0];
				RlxConfig.winW = w[0];
				RlxConfig.winH = h[0];
			}
			long monitor = GLFW.glfwGetPrimaryMonitor();
			GLFWVidMode mode = monitor == 0L ? null : GLFW.glfwGetVideoMode(monitor);
			if (mode == null) {
				return;
			}
			GLFW.glfwSetWindowAttrib(window, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
			GLFW.glfwSetWindowPos(window, 0, 0);
			GLFW.glfwSetWindowSize(window, mode.width(), mode.height());
		} else {
			GLFW.glfwSetWindowAttrib(window, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
			int w = RlxConfig.winW > 0 ? RlxConfig.winW : 854;
			int h = RlxConfig.winH > 0 ? RlxConfig.winH : 480;
			GLFW.glfwSetWindowSize(window, w, h);
			GLFW.glfwSetWindowPos(window, RlxConfig.winW > 0 ? RlxConfig.winX : 100, RlxConfig.winW > 0 ? RlxConfig.winY : 100);
		}
	}
}
