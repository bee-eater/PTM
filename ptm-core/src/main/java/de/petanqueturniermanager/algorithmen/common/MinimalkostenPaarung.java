/*
 * Erstellung 2026
 */
package de.petanqueturniermanager.algorithmen.common;

import static com.google.common.base.Preconditions.checkArgument;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

/**
 * Paart Teams in einer vorgegebenen Reihenfolge mit den kleinstmöglichen Gesamtkosten.
 * <p>
 * Die Teams werden der Reihe nach gepaart: Jedes noch freie Team bekommt den ersten seiner Kandidaten, mit dem die
 * kleinstmöglichen Gesamtkosten der Runde erreichbar bleiben. Ob das so ist, prüft ein Matching mit Gewichten
 * ({@link GewichtetesMatching}) über die noch freien Teams exakt. Unter gleich guten Paarungen gewinnt so die
 * Reihenfolge der Kandidaten, ohne dass sie die Kosten verschlechtern kann.
 * <p>
 * Mehrere Ziele nacheinander (erst Gegnerwiederholungen, dann Abstand der Sieggruppen) werden als ein Kostenwert
 * übergeben: Das wichtigere Ziel bekommt einen Faktor, der größer ist als alle Kosten der weniger wichtigen zusammen.
 */
public final class MinimalkostenPaarung {

	/** Grenze für den größten Kantenwert, damit die doppelt gespeicherten dualen Variablen nicht überlaufen. */
	private static final long GROESSTES_GEWICHT = Long.MAX_VALUE / 8;

	/**
	 * Eine Paarung als Index in die Reihenfolge.
	 *
	 * @param a      Index des Teams, das gewählt hat
	 * @param b      Index des Gegners
	 * @param kosten Kosten dieser Paarung
	 */
	public record Paar(int a, int b, long kosten) {
	}

	/** Kosten einer Paarung zweier Teams, als Index in die Reihenfolge. */
	@FunctionalInterface
	public interface Kosten {

		/**
		 * @return Kosten der Paarung, nicht negativ und symmetrisch
		 */
		long von(int a, int b);
	}

	private MinimalkostenPaarung() {
	}

	/**
	 * @param anzahl     gerade Anzahl Teams, als Index 0..anzahl-1 in der Reihenfolge, in der sie wählen
	 * @param kosten     Kosten einer Paarung, symmetrisch und nicht negativ
	 * @param kandidaten mögliche Gegner eines Teams in der gewünschten Reihenfolge; muss alle Indizes nach dem Team
	 *                   enthalten
	 * @return die Paare in der Reihenfolge, in der sie gebildet wurden
	 */
	public static List<Paar> paareInReihenfolge(int anzahl, Kosten kosten,
			IntFunction<int[]> kandidaten) {
		checkArgument(IsEvenOrOdd.isEven(anzahl), "Keine gerade Anzahl Teams: %s", anzahl);
		long[][] matrix = kostenMatrix(anzahl, kosten);
		boolean[] frei = new boolean[anzahl];
		Arrays.fill(frei, true);
		long ziel = minimaleKosten(matrix, frei);

		List<Paar> paare = new ArrayList<>(anzahl / 2);
		for (int team = 0; team < anzahl; team++) {
			if (!frei[team]) {
				continue;
			}
			frei[team] = false;
			Paar paar = waehleGegner(team, kandidaten.apply(team), matrix, frei, ziel);
			paare.add(paar);
			ziel -= paar.kosten();
		}
		return paare;
	}

	private static Paar waehleGegner(int team, int[] kandidaten, long[][] matrix, boolean[] frei, long ziel) {
		for (int gegner : kandidaten) {
			if (!frei[gegner]) {
				continue;
			}
			frei[gegner] = false;
			if (matrix[team][gegner] + minimaleKosten(matrix, frei) == ziel) {
				return new Paar(team, gegner, matrix[team][gegner]);
			}
			frei[gegner] = true;
		}
		throw new IllegalArgumentException("Die Kandidaten von Team " + team + " enthalten nicht alle freien Teams");
	}

	private static long[][] kostenMatrix(int anzahl, Kosten kosten) {
		long[][] matrix = new long[anzahl][anzahl];
		for (int a = 0; a < anzahl; a++) {
			for (int b = a + 1; b < anzahl; b++) {
				long wert = kosten.von(a, b);
				checkArgument(wert >= 0 && wert == kosten.von(b, a),
						"Kosten müssen symmetrisch und nicht negativ sein: %s–%s", a, b);
				matrix[a][b] = wert;
				matrix[b][a] = wert;
			}
		}
		return matrix;
	}

	/**
	 * Kleinste Gesamtkosten einer vollständigen Paarung der freien Teams. Das Matching sucht das größte Gewicht; mit
	 * Gewicht {@code grundwert − kosten} und einem Grundwert über den Kosten aller Paare zusammen ist jede vollständige
	 * Paarung schwerer als jede unvollständige.
	 */
	private static long minimaleKosten(long[][] matrix, boolean[] frei) {
		int[] teams = IntStream.range(0, frei.length).filter(i -> frei[i]).toArray();
		long groessteKosten = 0;
		for (int a : teams) {
			for (int b : teams) {
				groessteKosten = Math.max(groessteKosten, matrix[a][b]);
			}
		}
		long grundwert = Math.addExact(Math.multiplyExact(groessteKosten, teams.length / 2L), 1);
		checkArgument(grundwert <= GROESSTES_GEWICHT, "Kosten zu groß für die Paarung: %s", groessteKosten);

		long[][] gewichte = new long[teams.length][teams.length];
		for (int i = 0; i < teams.length; i++) {
			for (int j = 0; j < teams.length; j++) {
				gewichte[i][j] = grundwert - matrix[teams[i]][teams[j]];
			}
		}
		int[] partner = new GewichtetesMatching(gewichte).berechne();
		long summe = 0;
		for (int i = 0; i < teams.length; i++) {
			if (partner[i] < 0) {
				throw new IllegalStateException("Matching nicht vollständig");
			}
			if (i < partner[i]) {
				summe += matrix[teams[i]][teams[partner[i]]];
			}
		}
		return summe;
	}
}
