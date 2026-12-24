package de.petanqueturniermanager.algorithmen.poule;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import de.petanqueturniermanager.helper.random.RandomSource;

/**
 * Verteilung auf Poules wie im {@code PouleSeedingService} der Extension.
 */
class PouleAufteilungTest {

	private static List<Integer> teams(int anzahl) {
		return IntStream.rangeClosed(1, anzahl).boxed().toList();
	}

	/** Ein Team mit Nummer und Setzposition. */
	private record Gemeldet(int nr, int setzposition) {
	}

	/** Höhere Setzposition zuerst, dann nach Nummer, dann die Schlange. */
	@Test
	void setzreihenfolge_hoehereSetzpositionZuerst_dannNachNummer() {
		var teams = IntStream.rangeClosed(1, 8)
				.mapToObj(nr -> new Gemeldet(nr, switch (nr) {
					case 7 -> 2;
					case 3, 8 -> 1;
					default -> 0;
				})).toList();

		var reihe = PouleAufteilung.setzreihenfolge(teams, Gemeldet::setzposition, false);

		assertThat(reihe).extracting(Gemeldet::nr).containsExactly(7, 3, 8, 1, 2, 4, 5, 6);
		assertThat(PouleAufteilung.verteile(reihe.stream().map(Gemeldet::nr).toList()))
				.containsExactly(List.of(7, 1, 2, 6), List.of(3, 8, 4, 5));
	}

	@Test
	void setzreihenfolge_gelost_gesetzteBleibenVorn() {
		RandomSource.setSeed(7L);
		try {
			var teams = IntStream.rangeClosed(1, 12).mapToObj(nr -> new Gemeldet(nr, nr <= 3 ? 1 : 0)).toList();

			var reihe = PouleAufteilung.setzreihenfolge(teams, Gemeldet::setzposition, true);

			assertThat(reihe.subList(0, 3)).extracting(Gemeldet::nr).containsExactlyInAnyOrder(1, 2, 3);
			assertThat(reihe).containsExactlyInAnyOrderElementsOf(teams);
			assertThat(PouleAufteilung.verteile(reihe)).allSatisfy(
					poule -> assertThat(poule.stream().filter(team -> team.setzposition() > 0)).hasSizeLessThan(2));
		} finally {
			RandomSource.reset();
		}
	}

	@Test
	void snakeSeeding_sechzehnTeams() {
		var poules = PouleAufteilung.verteile(teams(16));

		assertThat(poules).containsExactly(List.of(1, 8, 9, 16), List.of(2, 7, 10, 15), List.of(3, 6, 11, 14),
				List.of(4, 5, 12, 13));
	}

	@Test
	void ungeradeZahlen_mitDreierPoules() {
		assertThat(PouleAufteilung.groessen(14)).containsExactly(4, 4, 3, 3);
		// Die Schlange füllt die hinteren Poules zuerst auf; die Dreier stehen dann vorn
		assertThat(PouleAufteilung.verteile(teams(14))).extracting(List::size).containsExactly(3, 3, 4, 4);
		assertThat(PouleAufteilung.verteile(teams(6))).containsExactly(List.of(1, 4, 5), List.of(2, 3, 6));
	}

	@Test
	void moeglich_wiePtm() {
		assertThat(PouleAufteilung.moeglich(4)).isTrue();
		assertThat(PouleAufteilung.moeglich(5)).isFalse();
		assertThat(PouleAufteilung.moeglich(6)).isTrue();
		assertThat(PouleAufteilung.moeglich(9)).isTrue();
	}
}
