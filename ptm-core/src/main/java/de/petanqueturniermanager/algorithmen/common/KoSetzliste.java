package de.petanqueturniermanager.algorithmen.common;

import static com.google.common.base.Preconditions.checkArgument;

/**
 * Setzliste für einen K.-o.-Turnierbaum (Einzeleliminierung).
 * <p>
 * Die Setzliste gibt für jede Position im Baum die Setznummer an. Je zwei aufeinanderfolgende
 * Positionen bilden eine Partie der ersten Runde. Für 8 Teams ergibt sich
 * {@code [1, 8, 4, 5, 2, 7, 3, 6]}, also die Partien 1–8, 4–5, 2–7 und 3–6.
 * <p>
 * Garantiert: Setznummer 1 und 2 treffen frühestens im Finale aufeinander, 1 bis 4 frühestens im
 * Halbfinale usw.
 */
public final class KoSetzliste {

	private KoSetzliste() {
	}

	/**
	 * @param bracketGroesse Anzahl Positionen im Turnierbaum, eine Zweierpotenz ≥ 1
	 * @return Setznummern (1-basiert) in Baumreihenfolge
	 */
	public static int[] berechne(int bracketGroesse) {
		checkArgument(bracketGroesse >= 1 && Integer.bitCount(bracketGroesse) == 1,
				"Bracketgröße muss eine Zweierpotenz sein: %s", bracketGroesse);
		if (bracketGroesse == 1) {
			return new int[] { 1 };
		}
		int[] haelfte = berechne(bracketGroesse / 2);
		int[] setzliste = new int[bracketGroesse];
		for (int i = 0; i < haelfte.length; i++) {
			setzliste[2 * i] = haelfte[i];
			setzliste[2 * i + 1] = bracketGroesse + 1 - haelfte[i];
		}
		return setzliste;
	}
}
