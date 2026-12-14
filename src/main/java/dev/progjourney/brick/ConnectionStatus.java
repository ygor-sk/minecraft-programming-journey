package dev.progjourney.brick;

import net.minecraft.util.StringRepresentable;

/** The color of a connection brick. */
public enum ConnectionStatus implements StringRepresentable {
	/** Not (fully) connected yet. */
	GREY("grey"),
	/** Connects exactly one String to one or more printlns: the value flows. */
	GREEN("green"),
	/** Connects two or more Strings: not allowed. */
	RED("red");

	private final String name;

	ConnectionStatus(String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
