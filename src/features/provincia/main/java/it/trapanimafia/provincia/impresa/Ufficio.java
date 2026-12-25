package it.trapanimafia.provincia.impresa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.bottega.Contratto;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.guide.Facciate.Colonna;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The office of an enterprise (phase 25 [IT-38]): a ground floor let in a street of the town, with its lease, its desks and the plate by the door. A clerk for each desk, and no more clients than there are
 * hands to look after them. Saved as its fields. Pure.
 */
public final class Ufficio {
	/** The most desks there can be, however large it is. */
	public static final int SCRIVANIE = 4;

	/** The house it is in, as "building/lot"; its street. */
	public String fronte = "", via = "";
	/** The building and the lot on the map; the door, the first cell of its shutter; the level of the floor, the way the front looks. */
	public int edificio, lotto, x, z, sx, sz, livello, verso;
	/** Where the plate can hang, column by column, the best first: x, z. */
	public List<int[]> muri = new ArrayList<>();
	public int metri;
	/** The rent of a day and what was left as a deposit, in cents. */
	public long canone, deposito;
	public int scrivanie = 1;
	/** Since when; the day it is given back once one has said so, or -1. */
	public long dal, disdetta = -1;

	/** The office behind a front, let from a day. */
	public static Ufficio di(Fronte f, int metres, long rent, long day) {
		Ufficio u = new Ufficio();
		u.fronte = f.id();
		u.via = f.via();
		u.edificio = f.edificio();
		u.lotto = f.lotto();
		u.x = f.ingresso().x();
		u.z = f.ingresso().z();
		u.sx = f.saracinesche().getFirst()[0];
		u.sz = f.saracinesche().getFirst()[1];
		u.livello = f.livello();
		u.verso = f.verso();
		u.metri = metres;
		u.canone = rent;
		u.deposito = rent * Contratto.TRE_MESI;
		u.dal = day;
		for (Colonna c : f.vicine(1)) {
			if (u.muri.size() < 5) {
				u.muri.add(new int[] {c.x(), c.z()});
			}
		}
		return u;
	}

	String nome() {
		return SetUps.FAR + "ufficio/" + fronte;
	}

	/** What one sees of it from the street on a day: the window in the place of the shutter in the hours of work, the plate always. */
	public List<SetUps.SetUp> cose(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		if (CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day)) {
			for (double[] h : new double[][] {MATTINA, SERA}) {
				out.add(new SetUps.SetUp(nome() + "/" + (int) h[0], sx, sz, h[0], h[1], () -> new Pieces().add("bottega_aperta_ufficio", sx, livello + 1, sz, verso).blocks()));
			}
		}
		List<Supplier<Map<BlockPos, BlockState>>> walls = new ArrayList<>();
		for (int[] c : muri) {
			walls.add(() -> new Pieces().add("targa_ottone", c[0], CityTerrain.streetY(c[0], c[1]) + 2, c[1], verso).blocks());
		}
		if (!walls.isEmpty()) {
			out.add(new SetUps.SetUp(nome() + "/targa", muri.getFirst()[0], muri.getFirst()[1], 0, 24, walls.getFirst(), List.copyOf(walls.subList(1, walls.size()))));
		}
		return out;
	}

	/** Whether there is somebody there: on the days of work, in the morning and in the afternoon. */
	public static boolean aperto(long day, double hour) {
		return CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day) && (hour >= MATTINA[0] && hour < MATTINA[1] || hour >= SERA[0] && hour < SERA[1]);
	}

	public static final double[] MATTINA = {9, 13}, SERA = {15.5, 18.5};

	/** How many desks find room. */
	public int posto() {
		return Math.clamp((int) (metri / Forma.numero("ufficio_mq_a_persona")), 1, SCRIVANIE);
	}

	/** How many orders and unpaid invoices one can look after: one alone, two more for each clerk who is there. */
	public static int clienti(int clerks) {
		return 1 + 2 * clerks;
	}
}
