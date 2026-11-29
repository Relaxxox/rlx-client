package dev.rlx.client.hud;

import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;
import java.util.Deque;

/** Klicks pro Sekunde, gezaehlt ueber steigende Flanken des Maus-Status. */
public final class Cps {
	private static final Deque<Long> LEFT = new ArrayDeque<>();
	private static final Deque<Long> RIGHT = new ArrayDeque<>();
	private static boolean prevLeft;
	private static boolean prevRight;

	private Cps() {
	}

	public static void poll(Minecraft client) {
		long now = System.currentTimeMillis();
		boolean left = client.mouseHandler.isLeftPressed();
		boolean right = client.mouseHandler.isRightPressed();
		if (left && !prevLeft) {
			LEFT.addLast(now);
		}
		if (right && !prevRight) {
			RIGHT.addLast(now);
		}
		prevLeft = left;
		prevRight = right;
	}

	public static int left() {
		return count(LEFT);
	}

	public static int right() {
		return count(RIGHT);
	}

	private static int count(Deque<Long> clicks) {
		long cutoff = System.currentTimeMillis() - 1000L;
		while (!clicks.isEmpty() && clicks.peekFirst() < cutoff) {
			clicks.removeFirst();
		}
		return clicks.size();
	}
}
