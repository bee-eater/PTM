package de.petanqueturniermanager.algorithmen.poule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToIntFunction;

import de.petanqueturniermanager.helper.random.RandomSource;

/**
 * Verteilt Teams wie der {@code PouleSeedingService} der Extension auf Poules: Größen aus {@link PouleGruppenRechner}
 * (Vierer vor Dreiern), Reihenfolge per Snake-Seeding (T1→P1, T2→P2, …, dann rückwärts), damit die Gesetzten in
 * verschiedene Poules kommen. Gesetzt wird nach Setzposition, dann nach Nummer oder gelost.
 */
public final class PouleAufteilung {

	private PouleAufteilung() {
		// nur Hilfsmethoden
	}

	/** Ob sich so viele Teams auf Poules zu 3 und 4 aufteilen lassen (ab 3, bei Rest 1 ab 9). */
	public static boolean moeglich(int anzahl) {
		return anzahl >= 3 && (anzahl % 4 != 1 || anzahl >= 9);
	}

	/** Größen der Poules, Vierer vor Dreiern. */
	public static List<Integer> groessen(int anzahl) {
		return PouleGruppenRechner.berechneGruppenGroessen(anzahl);
	}

	/**
	 * Die Setzreihenfolge: höhere Setzposition zuerst („besser gesetzt“), bei
	 * gleicher nach Nummer oder, mit {@code gelost}, in gelöster Reihenfolge. Ohne Setzpositionen also nach Nummer
	 * bzw. ganz gelost wie bisher.
	 *
	 * @param nachNummer die Teams nach Nummer
	 */
	public static <T> List<T> setzreihenfolge(List<T> nachNummer, ToIntFunction<T> setzposition, boolean gelost) {
		var reihe = new ArrayList<>(nachNummer);
		if (gelost) {
			Collections.shuffle(reihe, RandomSource.asJavaRandom());
		}
		reihe.sort(Comparator.comparingInt(setzposition).reversed());
		return reihe;
	}

	/** Die Teams in Setzreihenfolge auf die Poules; jede Poule in Setzreihenfolge, Bester zuerst. */
	public static <T> List<List<T>> verteile(List<T> gesetzt) {
		var groessen = groessen(gesetzt.size());
		int anzahlPoules = groessen.size();
		var poules = new ArrayList<List<T>>();
		for (int i = 0; i < anzahlPoules; i++) {
			poules.add(new ArrayList<>());
		}
		for (int i = 0; i < gesetzt.size(); i++) {
			int durchgang = i / anzahlPoules;
			int stelle = i % anzahlPoules;
			int poule = durchgang % 2 == 0 ? stelle : anzahlPoules - 1 - stelle;
			poules.get(poule).add(gesetzt.get(i));
		}
		return poules.stream().map(List::copyOf).toList();
	}
}
