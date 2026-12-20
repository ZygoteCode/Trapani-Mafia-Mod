package it.trapanimafia.economy.shop;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.city.CityEnums.PoiKind;

import java.util.Set;

/**
 * The chain of the bread (phase 16 [NC-46]). The semola of durum wheat comes from the mills of the province; the bakers knead it at night, from three, and
 * the first bread comes out of the oven at five, when the bakery already sells it hot to whoever is up; at seven one of the bakers takes the baskets to the
 * nearest grocer, whose bread is on the counter from eight. The town buys its bread in the morning: who comes late finds little, who comes in the evening
 * almost nothing. On Sunday and on the holidays the ovens bake half. What is left at night is toasted into the muddica of the next day, the cheese of the poor.
 * Worked out from the hour and the day, the same for everybody; what the players buy comes off the stock of the shop as always ({@link ShopStock}).
 */
public final class Forno {
	/** When the bakers start kneading, when the bread comes out, when the round leaves and when the grocers have it. */
	public static final double KNEAD = 3, OUT = 5, ROUND = 7, DELIVERED = 8;
	/** What comes out of the ovens every morning. */
	public static final Set<String> BREAD = Set.of("minecraft:bread");
	public static final String MUDDICA = "trapani_mafia:muddica";
	/** The bread a bakery bakes on a weekday (the catalogue's). */
	static final int BAKERY_BREAD = 40;
	/** How much of the day's bread the town has bought by an hour: the points of the curve, hour and share. */
	private static final double[][] TOWN = {{6.5, 0}, {9, 0.33}, {13, 0.7}, {20, 0.88}};

	private Forno() {
	}

	public static boolean oven(PoiKind kind) {
		return kind == PoiKind.BAKERY;
	}

	/** The shops the round brings the bread to. */
	public static boolean grocer(PoiKind kind) {
		return kind == PoiKind.SUPERMARKET || kind == PoiKind.CONVENIENCE;
	}

	/** Whether the bread is on the counter of a kind of shop at an hour: at the bakery once it is out of the oven, at the grocers once the round has come. */
	public static boolean ready(PoiKind kind, double hour) {
		if (oven(kind)) {
			return hour >= OUT;
		}
		return !grocer(kind) || hour >= DELIVERED;
	}

	/** How much of the day's bread the town has bought by an hour, from 0 to 1: a third by nine, more than two thirds by one, nearly all by the evening. */
	public static double townBought(double hour) {
		if (hour <= TOWN[0][0]) {
			return 0;
		}
		for (int k = 1; k < TOWN.length; k++) {
			if (hour <= TOWN[k][0]) {
				double t = (hour - TOWN[k - 1][0]) / (TOWN[k][0] - TOWN[k - 1][0]);
				return TOWN[k - 1][1] + t * (TOWN[k][1] - TOWN[k - 1][1]);
			}
		}
		return TOWN[TOWN.length - 1][1];
	}

	/** What one can still buy: what the shop has left, less what the town has taken by this hour. */
	public static int left(int stockLeft, int daily, double hour) {
		return Math.max(0, stockLeft - (int) Math.round(daily * townBought(hour)));
	}

	/** Whether the ovens bake for the morning only: Sunday and the holidays. */
	public static boolean halfDay(long day) {
		return CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day);
	}

	/** The bread of a day: half on Sunday and on the holidays. */
	public static int daily(int base, long day) {
		return halfDay(day) ? (base + 1) / 2 : base;
	}

	/** The muddica of a day: the bread the town did not buy yesterday, toasted, a packet for every two loaves. */
	public static int muddica(int base, long day) {
		int yesterday = daily(base, day - 1);
		return (int) Math.round(yesterday * (1 - townBought(24)) / 2);
	}
}
