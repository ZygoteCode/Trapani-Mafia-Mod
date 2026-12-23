package it.trapanimafia.realestate.uso;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;

/**
 * The home of an old aunt nobody had heard of for years (phase 21 [CI-46]): it comes once to each player, with its taxes, the fees of the building nobody has paid and the damp. One may say no. Pure.
 *
 * @param key     the home; {@code arretrati} what is still owed to the building, {@code imposte} the taxes of the succession, in cents
 */
public record Eredita(String key, String label, int x, int z, long base, long arretrati, long imposte, long scade) {
	public static final Codec<Eredita> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("key").forGetter(Eredita::key), Codec.STRING.fieldOf("label").forGetter(Eredita::label), Codec.INT.fieldOf("x").forGetter(Eredita::x), Codec.INT.fieldOf("z").forGetter(Eredita::z),
			Codec.LONG.fieldOf("base").forGetter(Eredita::base), Codec.LONG.fieldOf("arretrati").forGetter(Eredita::arretrati), Codec.LONG.fieldOf("imposte").forGetter(Eredita::imposte), Codec.LONG.fieldOf("scade").forGetter(Eredita::scade)).apply(i, Eredita::new));
	/** What is kept of who has had theirs. */
	public static final Eredita FATTA = new Eredita("", "", 0, 0, 0, 0, 0, 0);

	/** After how many days with a home or without the letter may come, and how often then, in thousandths a day. */
	public static final int DOPO = 14, OGNI = 45, RISPONDERE = 6;

	public static boolean arriva(String who, long known, long day) {
		return known >= DOPO && Math.floorMod(CityHash.mix(who.hashCode() * 0x9E3779B1L ^ day * 7_919L), 1000L) < OGNI;
	}

	public static Eredita di(String key, String label, int x, int z, long base, long day) {
		long h = Math.floorMod(CityHash.mix(key.hashCode() * 31L ^ day), 1000L);
		return new Eredita(key, label, x, z, base, 8_000 + h * 25, Math.max(20_000, base * 4 / 100), day + RISPONDERE);
	}

	public long costa() {
		return arretrati + imposte;
	}

	/** What the home counts for as if it had been paid for: half of what a good one costs there, for the state it is in. */
	public long pagata() {
		return base / 2;
	}

	/** The letter of the notary on the phone. */
	public static Pagina pagina(Eredita e, long day) {
		Pagina.Penna p = new Pagina.Penna();
		String k = "trapani_mafia.eredita.";
		p.titolo(Component.translatable(k + "titolo"));
		p.testo(Component.translatable(k + "lettera", e.label));
		p.piccolo(Component.translatable(k + "nota"));
		p.dato(Component.translatable(k + "imposte"), Component.literal(Money.format(e.imposte)));
		p.dato(Component.translatable(k + "arretrati"), Component.literal(Money.format(e.arretrati)));
		p.dato(Component.translatable(k + "scade"), Component.translatable("trapani_mafia.abitare.tra_giorni", Math.max(0, e.scade - day)));
		p.tasto(Component.translatable(k + "accetta", Money.format(e.costa())), "eredita:accetta");
		p.tasto(Component.translatable(k + "rinuncia"), "eredita:rinuncia");
		return p.pagina("eredita");
	}
}
