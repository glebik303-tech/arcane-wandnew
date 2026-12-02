package com.example.arcanewand;

import java.util.ArrayList;
import java.util.List;

/** Простой планировщик «покадровых» эффектов (метеоры, расширяющееся кольцо). */
public final class WandEffects {
	public interface Task {
		/** @return true, когда задача завершена */
		boolean tick();
	}

	private static final List<Task> TASKS = new ArrayList<>();

	private WandEffects() {}

	public static void add(Task task) {
		TASKS.add(task);
	}

	public static void tick() {
		if (TASKS.isEmpty()) return;
		List<Task> snapshot = new ArrayList<>(TASKS);
		for (Task t : snapshot) {
			if (t.tick()) TASKS.remove(t);
		}
	}

	public static void clear() {
		TASKS.clear();
	}
}
