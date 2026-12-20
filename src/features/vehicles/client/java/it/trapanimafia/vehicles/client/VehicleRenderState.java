package it.trapanimafia.vehicles.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Render state of a vehicle: the paint colour on top of the living-entity state. */
public final class VehicleRenderState extends LivingEntityRenderState {
	public int color;
	/** Driven by the city with no player at the wheel: show the driver. */
	public boolean cityDriver;
	/** A taxi: the roof light is shown. */
	public boolean taxi;
	/** The car of the driving school: its sign, its stripe and the instructor. */
	public boolean school;
	/** The load of a street vendor is shown; with nobody at the wheel, his umbrella is open. */
	public boolean seller;
	/** The lamps are lit. */
	public boolean lights;
	/** Broken down: the hazard lights; and whether they are on in this moment of their blinking. */
	public boolean hazard, blink;
	/** What a bus has on its signs, or null. */
	InsegnaLinea.Words words;
	/** The local player sits inside and looks in first person. */
	public boolean occupantView;
}
