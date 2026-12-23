package it.trapanimafia.realestate.uso;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/** What a home one owns is used for when one does not live in it (phase 21): let, let by the night, for sale; or none of them. Pure. */
public record Uso(Locazione affitto, CasaVacanze vacanze, InVendita vendita) {
	public static final Uso NIENTE = new Uso(null, null, null);
	public static final Codec<Uso> CODEC = RecordCodecBuilder.create(i -> i.group(Locazione.CODEC.optionalFieldOf("affitto").forGetter(u -> Optional.ofNullable(u.affitto)), CasaVacanze.CODEC.optionalFieldOf("vacanze").forGetter(u -> Optional.ofNullable(u.vacanze)),
			InVendita.CODEC.optionalFieldOf("vendita").forGetter(u -> Optional.ofNullable(u.vendita))).apply(i, (a, v, s) -> new Uso(a.orElse(null), v.orElse(null), s.orElse(null))));

	/** Whether somebody else is in it. */
	public boolean data() {
		return affitto != null || vacanze != null;
	}

	public boolean niente() {
		return !data() && vendita == null;
	}

	Uso con(Locazione l) {
		return new Uso(l, null, vendita);
	}

	Uso con(CasaVacanze c) {
		return new Uso(null, c, vendita);
	}

	Uso con(InVendita v) {
		return new Uso(affitto, vacanze, v);
	}
}
