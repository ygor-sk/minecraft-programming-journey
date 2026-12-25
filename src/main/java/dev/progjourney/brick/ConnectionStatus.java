package dev.progjourney.brick;

import net.minecraft.util.StringRepresentable;

/** The color of a connection brick. */
public enum ConnectionStatus implements StringRepresentable {
	/** Not (fully) connected yet. */
	GREY("grey"),
	/** Sequence connection (from a "do" brick) that is valid and reaches a println. */
	GREEN("green"),
	/** Data connection from exactly one String to one or more printlns: the value flows. */
	BLUE("blue"),
	/** Something is wrong, e.g. two Strings, or a sequence line that splits into three. */
	RED("red"),
	/** A running sequence is passing through right now. */
	LIT("lit");

	private final String name;

	ConnectionStatus(String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
