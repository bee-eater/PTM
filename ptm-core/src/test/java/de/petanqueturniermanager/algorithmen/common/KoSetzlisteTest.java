package de.petanqueturniermanager.algorithmen.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class KoSetzlisteTest {

	@Test
	void einTeam_liefertNurSetznummerEins() {
		assertThat(KoSetzliste.berechne(1)).containsExactly(1);
	}

	@Test
	void achtTeams_ergibtVerschachteltesSchema() {
		assertThat(KoSetzliste.berechne(8)).containsExactly(1, 8, 4, 5, 2, 7, 3, 6);
	}

	@Test
	void sechzehnTeams_ergibtVerschachteltesSchema() {
		assertThat(KoSetzliste.berechne(16))
				.containsExactly(1, 16, 8, 9, 4, 13, 5, 12, 2, 15, 7, 10, 3, 14, 6, 11);
	}

	@ParameterizedTest
	@ValueSource(ints = { 2, 4, 8, 16, 32, 64 })
	void jedeSetznummerKommtGenauEinmalVor(int bracketGroesse) {
		int[] setzliste = KoSetzliste.berechne(bracketGroesse);
		assertThat(setzliste).containsExactlyInAnyOrder(IntStream.rangeClosed(1, bracketGroesse).toArray());
	}

	@ParameterizedTest
	@ValueSource(ints = { 2, 4, 8, 16, 32, 64 })
	void partnerInRundeEinsErgaenzenSichZuBracketGroessePlusEins(int bracketGroesse) {
		int[] setzliste = KoSetzliste.berechne(bracketGroesse);
		for (int partie = 0; partie < bracketGroesse / 2; partie++) {
			assertThat(setzliste[2 * partie] + setzliste[2 * partie + 1]).isEqualTo(bracketGroesse + 1);
		}
	}

	@ParameterizedTest
	@ValueSource(ints = { 4, 8, 16, 32 })
	void setznummerEinsUndZweiLiegenInVerschiedenenHaelften(int bracketGroesse) {
		int[] setzliste = KoSetzliste.berechne(bracketGroesse);
		int haelfte = bracketGroesse / 2;
		int positionEins = indexVon(setzliste, 1);
		int positionZwei = indexVon(setzliste, 2);
		assertThat(positionEins < haelfte).isNotEqualTo(positionZwei < haelfte);
	}

	@ParameterizedTest
	@ValueSource(ints = { 0, -1, 3, 6, 12 })
	void keineZweierpotenz_wirftIllegalArgumentException(int bracketGroesse) {
		assertThatThrownBy(() -> KoSetzliste.berechne(bracketGroesse))
				.isInstanceOf(IllegalArgumentException.class);
	}

	private static int indexVon(int[] werte, int gesucht) {
		return IntStream.range(0, werte.length).filter(i -> werte[i] == gesucht).findFirst().orElseThrow();
	}
}
