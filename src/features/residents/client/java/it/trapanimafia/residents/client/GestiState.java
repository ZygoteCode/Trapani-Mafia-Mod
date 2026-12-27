package it.trapanimafia.residents.client;

import it.trapanimafia.residents.model.Gesti;
import it.trapanimafia.residents.model.Gesto;

/** What the hands of a body are doing in one frame. */
public final class GestiState {
	Gesto habit, before, act;
	/** From the habit before to the one of now; how much of the thing done once; how much they talk: 0 to 1. */
	float passage, weight, talk;
	/** How much the body stands still, 0 to 1. */
	float still;
	/** The clock of the habits and the one of the thing done once, in milliseconds. */
	long clock, age;

	/** How far on the ground a body is that is falling on its back, or getting up again: 0 on its feet, 1 lying (Gesto.CADE). */
	public float terra() {
		return act != Gesto.CADE ? 0 : age < 260 ? age / 260f * (age / 260f) : age < 1300 ? 1 : Math.clamp((2000 - age) / 700f, 0f, 1f);
	}

	/** @param id moves the clock, so that no two people fan themselves together */
	public void extract(Gesti hands, int ticks, float partial, int id, float walkingSpeed) {
		float time = ticks + partial;
		habit = hands.habit();
		before = hands.before();
		act = hands.act(time);
		passage = hands.passage(time);
		weight = hands.weight(time);
		talk = hands.talk(time);
		still = Math.clamp(1 - walkingSpeed * 4, 0f, 1f);
		clock = (long) (time * 50) + Math.floorMod(id * 733L, 6000L);
		age = (long) (hands.age(time) * 50);
	}
}
