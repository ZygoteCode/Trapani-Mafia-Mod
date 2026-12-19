package it.trapanimafia.world;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * What the side of a wall that looks into a room wears (IN-04): lime plaster, plaster over a skirting board, the washable band of
 * the halls and of the schools, white tiles, majolica. In the order of {@code gen.interior.Finish}, its pure twin.
 */
public enum Finitura implements StringRepresentable {
	CALCE, ZOCCOLO, BANDA, PIASTRELLE, MAIOLICA;

	private final String id = name().toLowerCase(Locale.ROOT);

	@Override
	public String getSerializedName() {
		return id;
	}
}
