package it.trapanimafia.vehicles.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Render state of a vehicle: the paint colour on top of the living-entity state. */
public final class VehicleRenderState extends LivingEntityRenderState {
	/** The number of who runs the hill climb, or null. */
	net.minecraft.util.FormattedCharSequence number;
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
	/** The blue lights are on; where they are in their flashing, in ticks. */
	public boolean siren;
	/** Who of its crew is aboard an ambulance (VehicleEntity.sign): G who drives, C who sits beside, S who sits by the patient; null for the other vehicles. */
	public String crew;
	/** What a truck of the fire brigade does with its ladder, its crane, its shutters. */
	public it.trapanimafia.vehicles.Opera.Posa opera = it.trapanimafia.vehicles.Opera.Posa.FERMA;
	public float beat;
	/** What a bus has on its signs, or null. */
	InsegnaLinea.Words words;
	/** How far the trailer of a tractor is turned from it, in degrees; what is on it: 0 nothing, 1 grapes, 2 olives, 3 hay. */
	public float trailer;
	public int goods;
	/** The local player sits inside and looks in first person. */
	public boolean occupantView;
	/** How far it has gone, in blocks; which way the front wheels are turned and how much it leans, in radians, more than nothing to the right. */
	public double road;
	public float steer, lean;
	/** How much it has turned, in radians, for what goes on tracks; where its turret and its tube point, in degrees; how many ticks ago it made its noise, less than nothing for never. */
	public double turned;
	public float turret, gun, shot = -1;
	/** How a heavy one lies on the ground: nose up, right side up, in radians; how far over its box, in blocks. */
	public float pitch, roll, lift;
	/** Too far for more than the model of boxes. */
	public boolean far;
	/** How open the doors of its two sides are, 0 to 1 (Sportelli). */
	public float leftDoor, rightDoor;
}
