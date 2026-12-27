package it.trapanimafia.vehicles;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Giro;
import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxPlayable;

import java.util.Locale;

/**
 * The car radio (phase 16 [NC-89, NC3-127]). It belongs to the vehicle and not to who drives it: whoever is on board hears the same piece, whoever is in the street hears it go by, and the station is still that
 * when one gets in again. Any of those on board turns the knob: off, «Radio Tramontana», «Radio Ficodindia», one's own records. One vehicle in eight of the traffic has it on, and the vendor's three-wheeler
 * nearly always. On the days of memory there is no music in the streets.
 */
public final class Radio {
	public enum Stazione {
		SPENTA, TRAMONTANA, FICODINDIA, DISCHI;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** A piece: its sound, how long it lasts in ticks (from the files of tools/gen_musica.py). */
	public enum Brano {
		SIGLA("musica_sigla_radio", 68), TARANTELLA("musica_tarantella", 530), MARINA("musica_marina", 537), NOTTE("musica_notte", 640), INSEGUIMENTO("musica_inseguimento", 256), FICODINDIA("radio_ficodindia", 90);

		public final String suono;
		public final int dura;

		Brano(String suono, int dura) {
			this.suono = suono;
			this.dura = dura;
		}
	}

	/** What each station plays, in rounds; its jingle comes between one piece and the next. */
	private static final Brano[] TRAMONTANA = {Brano.TARANTELLA, Brano.MARINA, Brano.NOTTE, Brano.INSEGUIMENTO}, FICODINDIA = {Brano.MARINA, Brano.TARANTELLA, Brano.NOTTE};
	/** Two breaths between one piece and the other. */
	static final int PAUSA = 12;
	/** One vehicle of the traffic in how many has it on. */
	static final int IN_QUANTI = 8;

	/** Client -> server: somebody on board turns the knob. */
	public record Manopola() implements CustomPacketPayload {
		public static final Type<Manopola> TYPE = new Type<>(TrapaniIds.id("autoradio"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Manopola> CODEC = StreamCodec.unit(new Manopola());

		@Override
		public Type<Manopola> type() {
			return TYPE;
		}
	}

	private Radio() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Manopola.TYPE, Manopola.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Manopola.TYPE, (payload, context) -> gira(context.player()));
	}

	/** What is on in a vehicle: the station; {@code brano} the name of the sound, empty for a pause; since when, in ticks of the game. */
	public record Stato(Stazione stazione, String brano, long da) {
		static final Stato SPENTA = new Stato(Stazione.SPENTA, "", 0);

		String scrivi() {
			return stazione == Stazione.SPENTA ? "" : stazione.name() + "|" + brano + "|" + da;
		}

		public static Stato leggi(String written) {
			String[] parts = written.split("\\|");
			try {
				return parts.length < 3 ? SPENTA : new Stato(Stazione.valueOf(parts[0]), parts[1], Long.parseLong(parts[2]));
			} catch (IllegalArgumentException e) {
				return SPENTA;
			}
		}
	}

	private static void gira(ServerPlayer p) {
		if (!(p.getVehicle() instanceof VehicleEntity v) || v.kind().pedals()) {
			return;
		}
		Stazione next = Stazione.values()[(v.stazione().ordinal() + 1) % Stazione.values().length];
		if (next == Stazione.DISCHI && disco(v) == null) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.autoradio.niente_dischi"));
			next = Stazione.SPENTA;
		}
		v.stazione(next);
		v.radio(Stato.SPENTA);
		Component said = Component.translatable("trapani_mafia.autoradio." + next.key());
		v.getPassengers().forEach(e -> {
			if (e instanceof ServerPlayer on) {
				on.sendOverlayMessage(said);
			}
		});
	}

	/** What Radio Tramontana says between two pieces, now and then: by day, a key, or null (phase 30 [DD-29]). */
	public static final java.util.List<java.util.function.LongFunction<String>> MESSAGGI = new java.util.concurrent.CopyOnWriteArrayList<>();
	private static final int OGNI = 7;

	private static void messaggio(VehicleEntity v, long n) {
		long day = CityCalendar.day(v.level().getOverworldClockTime());
		String key = n % OGNI != OGNI - 2 ? null : MESSAGGI.stream().map(f -> f.apply(day)).filter(java.util.Objects::nonNull).findFirst().orElse(null);
		if (key != null) {
			v.getPassengers().forEach(e -> {
				if (e instanceof ServerPlayer on) {
					on.sendOverlayMessage(Component.translatable(key));
				}
			});
		}
	}

	/** Every half second, on the server: the next piece when one is over; off when nobody is there to hear it, and on again, on the same station, when somebody gets in. */
	static void tick(VehicleEntity v) {
		long now = v.level().getGameTime();
		if (v.isTraffic() && v.stazione() == Stazione.SPENTA && v.tickCount < 30 && !v.kind().emergenza() && !v.kind().pedals()) {
			int h = Math.floorMod(v.getUUID().hashCode(), 840);
			if (h % IN_QUANTI == 0 || v.isSeller() && h % 8 < 6) {
				v.stazione(h % 3 == 0 ? Stazione.FICODINDIA : Stazione.TRAMONTANA);
			}
		}
		Stazione on = v.stazione();
		boolean heard = on != Stazione.SPENTA && (v.isTraffic() || !v.getPassengers().isEmpty()) && !CityCalendar.quiet(CityCalendar.day(v.level().getOverworldClockTime()));
		Stato s = v.radio();
		if (!heard) {
			if (s != Stato.SPENTA && s.stazione != Stazione.SPENTA) {
				v.radio(Stato.SPENTA);
			}
			return;
		}
		if (s.stazione == on && now < s.da + v.dura) {
			return;
		}
		long n = v.brani++;
		String sound;
		int lasts;
		if (on == Stazione.DISCHI) {
			ItemStack disc = disco(v);
			JukeboxPlayable song = disc == null ? null : disc.get(DataComponents.JUKEBOX_PLAYABLE);
			if (song == null) {
				v.stazione(Stazione.SPENTA);
				return;
			}
			sound = song.song().value().soundEvent().value().location().toString();
			lasts = (int) (song.song().value().lengthInSeconds() * 20);
		} else {
			Brano[] all = on == Stazione.TRAMONTANA ? TRAMONTANA : FICODINDIA;
			if (on == Stazione.TRAMONTANA) {
				messaggio(v, n);
			}
			Brano b = n % 2 == 0 ? on == Stazione.TRAMONTANA ? Brano.SIGLA : Brano.FICODINDIA : all[Giro.di(v.getUUID().getLeastSignificantBits(), n / 2, all.length)];
			sound = "trapani_mafia:" + b.suono;
			lasts = b.dura;
		}
		v.dura = lasts + PAUSA;
		v.radio(new Stato(on, sound, now));
	}

	/** The first record somebody on board has with them, or null. */
	private static ItemStack disco(VehicleEntity v) {
		for (var e : v.getPassengers()) {
			if (e instanceof ServerPlayer p) {
				for (ItemStack stack : p.getInventory().getNonEquipmentItems()) {
					if (!stack.isEmpty() && stack.has(DataComponents.JUKEBOX_PLAYABLE)) {
						return stack;
					}
				}
			}
		}
		return null;
	}
}
