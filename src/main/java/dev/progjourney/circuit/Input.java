package dev.progjourney.circuit;

/** What a println receives: either a value, or (as a translation key) an explanation of why there is none. */
public sealed interface Input {
	String text();

	default boolean isValue() {
		return this instanceof Value;
	}

	record Value(String text) implements Input {
	}

	record Problem(String text) implements Input {
	}
}
