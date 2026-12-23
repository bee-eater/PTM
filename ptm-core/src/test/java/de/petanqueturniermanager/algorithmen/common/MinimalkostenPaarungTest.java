package de.petanqueturniermanager.algorithmen.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Random;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.petanqueturniermanager.algorithmen.common.MinimalkostenPaarung.Paar;

class MinimalkostenPaarungTest {

	private static final IntFunction<int[]> IN_REIHENFOLGE = team -> IntStream.range(team + 1, 64).toArray();

	/**
	 * Vergleich mit der vollständigen Suche über zufällige Kosten: viele Gleichstände (kleiner Wertebereich), weit
	 * gestreute Werte und Werte nahe der Grenze.
	 */
	@ParameterizedTest
	@ValueSource(ints = { 2, 4, 6, 8, 10 })
	void erreichtImmerDieKleinstenGesamtkosten(int anzahl) {
		Random zufall = new Random(anzahl);
		long[] bereiche = { 2, 5, 1_000, 1L << 40 };
		for (long bereich : bereiche) {
			for (int durchlauf = 0; durchlauf < 150; durchlauf++) {
				long[][] kosten = zufaelligeKosten(anzahl, bereich, zufall);

				List<Paar> paare = MinimalkostenPaarung.paareInReihenfolge(anzahl, (a, b) -> kosten[a][b],
						kandidatenBis(anzahl));

				pruefeVollstaendig(paare, anzahl);
				assertThat(summe(paare)).as("Bereich %s, Durchlauf %s", bereich, durchlauf)
						.isEqualTo(minimumPerSuche(kosten, new boolean[anzahl]));
			}
		}
	}

	/** Ohne Kosten gewinnt die Reihenfolge: 0–1, 2–3, … */
	@Test
	void ohneKostenEntscheidetDieReihenfolge() {
		List<Paar> paare = MinimalkostenPaarung.paareInReihenfolge(6, (a, b) -> 0, IN_REIHENFOLGE);

		assertThat(paare).extracting(paar -> paar.a() + "–" + paar.b()).containsExactly("0–1", "2–3", "4–5");
	}

	/** Umgekehrte Kandidaten-Reihenfolge: 0–5, 1–4, 2–3. */
	@Test
	void kandidatenReihenfolgeBestimmtDenGegner() {
		List<Paar> paare = MinimalkostenPaarung.paareInReihenfolge(6, (a, b) -> 0,
				team -> IntStream.range(team + 1, 6).map(i -> 5 + team + 1 - i).toArray());

		assertThat(paare).extracting(paar -> paar.a() + "–" + paar.b()).containsExactly("0–5", "1–4", "2–3");
	}

	/** Der erste Kandidat wird übergangen, wenn er die kleinsten Gesamtkosten unerreichbar macht. */
	@Test
	void ersterKandidatWeichtWennErDieGesamtkostenVerschlechtert() {
		// 0–1 kostet nichts, zwingt aber 2–3 mit Kosten 10; 0–2 und 1–3 kosten je 1
		MinimalkostenPaarung.Kosten kosten = (a, b) -> {
			int klein = Math.min(a, b);
			int gross = Math.max(a, b);
			if (klein == 2 && gross == 3) {
				return 10;
			}
			return klein == 0 && gross == 1 ? 0 : 1;
		};

		List<Paar> paare = MinimalkostenPaarung.paareInReihenfolge(4, kosten, IN_REIHENFOLGE);

		assertThat(paare).extracting(paar -> paar.a() + "–" + paar.b()).containsExactly("0–2", "1–3");
		assertThat(summe(paare)).isEqualTo(2);
	}

	@Test
	void keineTeamsKeinePaare() {
		assertThat(MinimalkostenPaarung.paareInReihenfolge(0, (a, b) -> 0, IN_REIHENFOLGE)).isEmpty();
	}

	@Test
	void grosseFelderSindSchnell() {
		Random zufall = new Random(7);
		long[][] kosten = zufaelligeKosten(120, 50, zufall);

		List<Paar> paare = MinimalkostenPaarung.paareInReihenfolge(120, (a, b) -> kosten[a][b], kandidatenBis(120));

		pruefeVollstaendig(paare, 120);
	}

	@Test
	void ungeradeAnzahlWirdAbgelehnt() {
		assertThatThrownBy(() -> MinimalkostenPaarung.paareInReihenfolge(3, (a, b) -> 0, IN_REIHENFOLGE))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void negativeOderUnsymmetrischeKostenWerdenAbgelehnt() {
		assertThatThrownBy(() -> MinimalkostenPaarung.paareInReihenfolge(2, (a, b) -> -1, IN_REIHENFOLGE))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> MinimalkostenPaarung.paareInReihenfolge(2, (a, b) -> a, IN_REIHENFOLGE))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void zuGrosseKostenWerdenAbgelehnt() {
		assertThatThrownBy(() -> MinimalkostenPaarung.paareInReihenfolge(4, (a, b) -> Long.MAX_VALUE / 4,
				IN_REIHENFOLGE)).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void unvollstaendigeKandidatenWerdenAbgelehnt() {
		assertThatThrownBy(() -> MinimalkostenPaarung.paareInReihenfolge(4, (a, b) -> 0, team -> new int[0]))
				.isInstanceOf(IllegalArgumentException.class);
	}

	private static IntFunction<int[]> kandidatenBis(int anzahl) {
		return team -> IntStream.range(team + 1, anzahl).toArray();
	}

	private static long[][] zufaelligeKosten(int anzahl, long bereich, Random zufall) {
		long[][] kosten = new long[anzahl][anzahl];
		for (int a = 0; a < anzahl; a++) {
			for (int b = a + 1; b < anzahl; b++) {
				kosten[a][b] = Math.floorMod(zufall.nextLong(), bereich);
				kosten[b][a] = kosten[a][b];
			}
		}
		return kosten;
	}

	private static long minimumPerSuche(long[][] kosten, boolean[] vergeben) {
		int erstes = IntStream.range(0, vergeben.length).filter(i -> !vergeben[i]).findFirst().orElse(-1);
		if (erstes < 0) {
			return 0;
		}
		vergeben[erstes] = true;
		long minimum = Long.MAX_VALUE;
		for (int gegner = erstes + 1; gegner < vergeben.length; gegner++) {
			if (!vergeben[gegner]) {
				vergeben[gegner] = true;
				minimum = Math.min(minimum, kosten[erstes][gegner] + minimumPerSuche(kosten, vergeben));
				vergeben[gegner] = false;
			}
		}
		vergeben[erstes] = false;
		return minimum;
	}

	private static void pruefeVollstaendig(List<Paar> paare, int anzahl) {
		assertThat(paare).hasSize(anzahl / 2);
		assertThat(paare.stream().flatMapToInt(paar -> IntStream.of(paar.a(), paar.b())).sorted().toArray())
				.containsExactly(IntStream.range(0, anzahl).toArray());
	}

	private static long summe(List<Paar> paare) {
		return paare.stream().mapToLong(Paar::kosten).sum();
	}
}
