package it.trapanimafia.residents.entity;

/**
 * What takes along people who are on their feet, and not sitting on it: the men under the poles of a vara, the rows that walk before it. They are its
 * passengers, so that nobody loses the step; their legs go as it says.
 */
public interface Portata {
	/** How far the step has gone, in the measure the game has for the legs of who walks. */
	float stride(float partial);

	/** How wide the step is: 0 for who stands still, 1 for who runs. */
	float width(float partial);
}
