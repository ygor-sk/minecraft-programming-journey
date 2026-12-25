package dev.progjourney.brick;

/** How often a "do" brick runs its line. */
public enum DoMode {
	/** "Do once": runs the line one time. */
	ONCE,
	/** "Do n times": runs the line as many times as its count says (1 to 10). */
	TIMES,
	/** "Do forever": starts over each time it reaches the end, until stopped. */
	FOREVER
}
