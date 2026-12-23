/*
 * Erstellung 2026
 */
package de.petanqueturniermanager.algorithmen.common;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Matching mit größtem Gesamtgewicht in einem vollständigen Graphen: Blüten-Algorithmus mit Gewichten nach Galil
 * („Efficient Algorithms for Finding Maximum Matching in Graphs“, 1986), O(n³).
 * <p>
 * Die dualen Variablen werden doppelt gespeichert ({@code schlupf = dual[i] + dual[j] − 2·gewicht}); bei ganzzahligen
 * Gewichten bleibt die Rechnung so vollständig ganzzahlig. Kanten werden über ihre Enden adressiert: Kante {@code k}
 * hat die Enden {@code 2k} ({@link #kanteVon}) und {@code 2k + 1} ({@link #kanteZu}); {@code p ^ 1} ist das andere Ende.
 * Knoten {@code 0..n-1} sind Teams, {@code n..2n-1} sind Blüten.
 */
final class GewichtetesMatching {

	private static final int FREI = 0;
	private static final int AEUSSER = 1;
	private static final int INNER = 2;
	/** Zusatzbit, mit dem {@link #sucheBluetenBasis} besuchte äußere Blüten markiert. */
	private static final int BESUCHT = 4;
	private static final int KEINE = -1;

	private final int knoten;
	private final int[] kanteVon;
	private final int[] kanteZu;
	private final long[] gewicht;
	private final int[] endpunkt;
	private final int[][] nachbarEnden;

	/** Ende der Matching-Kante beim Partner, {@link #KEINE} wenn frei. */
	private final int[] partner;
	private final int[] marke;
	private final int[] markenEnde;
	private final int[] inBluete;
	private final int[] bluetenVater;
	private final int[][] bluetenKinder;
	private final int[][] bluetenEnden;
	private final int[] bluetenBasis;
	private final int[] besteKante;
	private final int[][] bluetenBesteKanten;
	private final long[] dual;
	private final boolean[] erlaubt;
	private final Deque<Integer> freieBlueten = new ArrayDeque<>();
	private final Deque<Integer> warteschlange = new ArrayDeque<>();

	/**
	 * @param gewichte symmetrische Gewichte, positiv; nur die Einträge oberhalb der Diagonale werden gelesen
	 */
	GewichtetesMatching(long[][] gewichte) {
		knoten = gewichte.length;
		int kanten = knoten * (knoten - 1) / 2;
		kanteVon = new int[kanten];
		kanteZu = new int[kanten];
		gewicht = new long[kanten];
		endpunkt = new int[2 * kanten];
		List<List<Integer>> enden = new ArrayList<>();
		for (int v = 0; v < knoten; v++) {
			enden.add(new ArrayList<>());
		}
		int k = 0;
		long groesstesGewicht = 0;
		for (int i = 0; i < knoten; i++) {
			for (int j = i + 1; j < knoten; j++) {
				kanteVon[k] = i;
				kanteZu[k] = j;
				gewicht[k] = gewichte[i][j];
				groesstesGewicht = Math.max(groesstesGewicht, gewichte[i][j]);
				endpunkt[2 * k] = i;
				endpunkt[2 * k + 1] = j;
				enden.get(i).add(2 * k + 1);
				enden.get(j).add(2 * k);
				k++;
			}
		}
		nachbarEnden = enden.stream().map(liste -> liste.stream().mapToInt(Integer::intValue).toArray())
				.toArray(int[][]::new);

		partner = gefuellt(knoten, KEINE);
		marke = new int[2 * knoten];
		markenEnde = gefuellt(2 * knoten, KEINE);
		inBluete = new int[knoten];
		Arrays.setAll(inBluete, v -> v);
		bluetenVater = gefuellt(2 * knoten, KEINE);
		bluetenKinder = new int[2 * knoten][];
		bluetenEnden = new int[2 * knoten][];
		bluetenBasis = gefuellt(2 * knoten, KEINE);
		Arrays.setAll(bluetenBasis, b -> b < knoten ? b : KEINE);
		besteKante = gefuellt(2 * knoten, KEINE);
		bluetenBesteKanten = new int[2 * knoten][];
		dual = new long[2 * knoten];
		Arrays.fill(dual, 0, knoten, groesstesGewicht);
		erlaubt = new boolean[kanten];
		for (int b = knoten; b < 2 * knoten; b++) {
			freieBlueten.addLast(b);
		}
	}

	/**
	 * @return Partner je Knoten, {@code -1} wenn ungepaart
	 */
	int[] berechne() {
		for (int stufe = 0; stufe < knoten; stufe++) {
			Arrays.fill(marke, FREI);
			Arrays.fill(besteKante, KEINE);
			Arrays.fill(bluetenBesteKanten, knoten, 2 * knoten, null);
			Arrays.fill(erlaubt, false);
			warteschlange.clear();
			for (int v = 0; v < knoten; v++) {
				if (partner[v] == KEINE && marke[inBluete[v]] == FREI) {
					markiere(v, AEUSSER, KEINE);
				}
			}
			if (!sucheAugmentierung()) {
				break;
			}
			for (int b = knoten; b < 2 * knoten; b++) {
				if (bluetenVater[b] == KEINE && bluetenBasis[b] >= 0 && marke[b] == AEUSSER && dual[b] == 0) {
					loeseAuf(b, true);
				}
			}
		}
		int[] ergebnis = new int[knoten];
		Arrays.setAll(ergebnis, v -> partner[v] == KEINE ? KEINE : endpunkt[partner[v]]);
		return ergebnis;
	}

	/** Eine Stufe: wächst Bäume über straffe Kanten und passt die dualen Variablen an, bis augmentiert wurde. */
	private boolean sucheAugmentierung() {
		while (true) {
			if (durchsucheWarteschlange()) {
				return true;
			}
			if (!passeDualeAn()) {
				return false;
			}
		}
	}

	private boolean durchsucheWarteschlange() {
		while (!warteschlange.isEmpty()) {
			int v = warteschlange.removeLast();
			for (int p : nachbarEnden[v]) {
				if (pruefeKante(v, p)) {
					return true;
				}
			}
		}
		return false;
	}

	/** @return {@code true} wenn über die Kante augmentiert wurde */
	private boolean pruefeKante(int v, int p) {
		int k = p / 2;
		int w = endpunkt[p];
		if (inBluete[v] == inBluete[w]) {
			return false;
		}
		long kantenSchlupf = 0;
		if (!erlaubt[k]) {
			kantenSchlupf = schlupf(k);
			erlaubt[k] = kantenSchlupf <= 0;
		}
		if (erlaubt[k]) {
			return folgeStrafferKante(v, w, p, k);
		}
		if (marke[inBluete[w]] == AEUSSER) {
			merkeBesteKante(inBluete[v], k, kantenSchlupf);
		} else if (marke[w] == FREI) {
			merkeBesteKante(w, k, kantenSchlupf);
		}
		return false;
	}

	private boolean folgeStrafferKante(int v, int w, int p, int k) {
		int markeW = marke[inBluete[w]];
		if (markeW == FREI) {
			markiere(w, INNER, p ^ 1);
		} else if (markeW == AEUSSER) {
			int basis = sucheBluetenBasis(v, w);
			if (basis >= 0) {
				bildeBluete(basis, k);
			} else {
				augmentiere(k);
				return true;
			}
		} else if (marke[w] == FREI) {
			marke[w] = INNER;
			markenEnde[w] = p ^ 1;
		}
		return false;
	}

	private void merkeBesteKante(int ziel, int k, long kantenSchlupf) {
		if (besteKante[ziel] == KEINE || kantenSchlupf < schlupf(besteKante[ziel])) {
			besteKante[ziel] = k;
		}
	}

	/** @return {@code false} wenn das Matching optimal ist (ein Knoten-Dual erreicht 0) */
	private boolean passeDualeAn() {
		int typ = 1;
		long delta = Arrays.stream(dual, 0, knoten).min().orElse(0);
		int deltaKante = KEINE;
		int deltaBluete = KEINE;
		for (int v = 0; v < knoten; v++) {
			if (marke[inBluete[v]] == FREI && besteKante[v] != KEINE && schlupf(besteKante[v]) < delta) {
				delta = schlupf(besteKante[v]);
				typ = 2;
				deltaKante = besteKante[v];
			}
		}
		for (int b = 0; b < 2 * knoten; b++) {
			if (bluetenVater[b] == KEINE && marke[b] == AEUSSER && besteKante[b] != KEINE
					&& schlupf(besteKante[b]) / 2 < delta) {
				delta = schlupf(besteKante[b]) / 2;
				typ = 3;
				deltaKante = besteKante[b];
			}
		}
		for (int b = knoten; b < 2 * knoten; b++) {
			if (bluetenBasis[b] >= 0 && bluetenVater[b] == KEINE && marke[b] == INNER && dual[b] < delta) {
				delta = dual[b];
				typ = 4;
				deltaBluete = b;
			}
		}
		aendereDuale(delta);
		switch (typ) {
			case 1 -> {
				return false;
			}
			case 2 -> {
				erlaubt[deltaKante] = true;
				int i = kanteVon[deltaKante];
				warteschlange.addLast(marke[inBluete[i]] == FREI ? kanteZu[deltaKante] : i);
			}
			case 3 -> {
				erlaubt[deltaKante] = true;
				warteschlange.addLast(kanteVon[deltaKante]);
			}
			default -> loeseAuf(deltaBluete, false);
		}
		return true;
	}

	private void aendereDuale(long delta) {
		for (int v = 0; v < knoten; v++) {
			if (marke[inBluete[v]] == AEUSSER) {
				dual[v] -= delta;
			} else if (marke[inBluete[v]] == INNER) {
				dual[v] += delta;
			}
		}
		for (int b = knoten; b < 2 * knoten; b++) {
			if (bluetenBasis[b] >= 0 && bluetenVater[b] == KEINE) {
				if (marke[b] == AEUSSER) {
					dual[b] += delta;
				} else if (marke[b] == INNER) {
					dual[b] -= delta;
				}
			}
		}
	}

	private long schlupf(int k) {
		return dual[kanteVon[k]] + dual[kanteZu[k]] - 2 * gewicht[k];
	}

	/** Markiert Knoten {@code w} und seine oberste Blüte; ein innerer Knoten markiert den Partner seiner Basis äußer. */
	private void markiere(int w, int art, int ende) {
		int b = inBluete[w];
		marke[w] = art;
		marke[b] = art;
		markenEnde[w] = ende;
		markenEnde[b] = ende;
		besteKante[w] = KEINE;
		besteKante[b] = KEINE;
		if (art == AEUSSER) {
			fuerBlaetter(b, warteschlange::addLast);
		} else {
			int basis = bluetenBasis[b];
			markiere(endpunkt[partner[basis]], AEUSSER, partner[basis] ^ 1);
		}
	}

	/**
	 * Verfolgt die Bäume von {@code v} und {@code w} abwechselnd zur Wurzel.
	 *
	 * @return Basis der neuen Blüte, {@code -1} wenn die Wurzeln verschieden sind (augmentierender Pfad)
	 */
	private int sucheBluetenBasis(int v, int w) {
		List<Integer> pfad = new ArrayList<>();
		int basis = KEINE;
		int aktuell = v;
		int anderer = w;
		while (aktuell != KEINE) {
			int b = inBluete[aktuell];
			if ((marke[b] & BESUCHT) != 0) {
				basis = bluetenBasis[b];
				break;
			}
			pfad.add(b);
			marke[b] = AEUSSER | BESUCHT;
			if (markenEnde[b] == KEINE) {
				aktuell = KEINE;
			} else {
				int innerer = inBluete[endpunkt[markenEnde[b]]];
				aktuell = endpunkt[markenEnde[innerer]];
			}
			if (anderer != KEINE) {
				int tausch = aktuell;
				aktuell = anderer;
				anderer = tausch;
			}
		}
		pfad.forEach(b -> marke[b] = AEUSSER);
		return basis;
	}

	private void bildeBluete(int basis, int k) {
		int bb = inBluete[basis];
		int bv = inBluete[kanteVon[k]];
		int bw = inBluete[kanteZu[k]];
		int b = freieBlueten.removeLast();
		bluetenBasis[b] = basis;
		bluetenVater[b] = KEINE;
		bluetenVater[bb] = b;
		List<Integer> kinder = new ArrayList<>();
		List<Integer> enden = new ArrayList<>();
		while (bv != bb) {
			bluetenVater[bv] = b;
			kinder.add(bv);
			enden.add(markenEnde[bv]);
			bv = inBluete[endpunkt[markenEnde[bv]]];
		}
		kinder.add(bb);
		Collections.reverse(kinder);
		Collections.reverse(enden);
		enden.add(2 * k);
		while (bw != bb) {
			bluetenVater[bw] = b;
			kinder.add(bw);
			enden.add(markenEnde[bw] ^ 1);
			bw = inBluete[endpunkt[markenEnde[bw]]];
		}
		bluetenKinder[b] = kinder.stream().mapToInt(Integer::intValue).toArray();
		bluetenEnden[b] = enden.stream().mapToInt(Integer::intValue).toArray();
		marke[b] = AEUSSER;
		markenEnde[b] = markenEnde[bb];
		dual[b] = 0;
		fuerBlaetter(b, blatt -> {
			if (marke[inBluete[blatt]] == INNER) {
				warteschlange.addLast(blatt);
			}
			inBluete[blatt] = b;
		});
		merkeBesteKantenDerBluete(b);
	}

	private void merkeBesteKantenDerBluete(int b) {
		int[] besteKanteZu = gefuellt(2 * knoten, KEINE);
		for (int kind : bluetenKinder[b]) {
			for (int k : kantenVon(kind)) {
				int j = inBluete[kanteZu[k]] == b ? kanteVon[k] : kanteZu[k];
				int bj = inBluete[j];
				if (bj != b && marke[bj] == AEUSSER
						&& (besteKanteZu[bj] == KEINE || schlupf(k) < schlupf(besteKanteZu[bj]))) {
					besteKanteZu[bj] = k;
				}
			}
			bluetenBesteKanten[kind] = null;
			besteKante[kind] = KEINE;
		}
		bluetenBesteKanten[b] = Arrays.stream(besteKanteZu).filter(k -> k != KEINE).toArray();
		besteKante[b] = KEINE;
		for (int k : bluetenBesteKanten[b]) {
			if (besteKante[b] == KEINE || schlupf(k) < schlupf(besteKante[b])) {
				besteKante[b] = k;
			}
		}
	}

	/** Kanten, über die eine Teilblüte mit anderen äußeren Blüten verbunden sein kann. */
	private int[] kantenVon(int kind) {
		if (bluetenBesteKanten[kind] != null) {
			return bluetenBesteKanten[kind];
		}
		List<Integer> kanten = new ArrayList<>();
		fuerBlaetter(kind, blatt -> Arrays.stream(nachbarEnden[blatt]).forEach(p -> kanten.add(p / 2)));
		return kanten.stream().mapToInt(Integer::intValue).toArray();
	}

	/**
	 * Löst Blüte {@code b} in ihre Teilblüten auf. Am Ende einer Stufe werden Teilblüten mit Dual 0 mit aufgelöst;
	 * mitten in der Stufe (innere Blüte mit Dual 0) bekommen die Teilblüten auf dem Pfad durch die Blüte neue Marken.
	 */
	private void loeseAuf(int b, boolean stufenEnde) {
		for (int s : bluetenKinder[b]) {
			bluetenVater[s] = KEINE;
			if (s < knoten) {
				inBluete[s] = s;
			} else if (stufenEnde && dual[s] == 0) {
				loeseAuf(s, true);
			} else {
				fuerBlaetter(s, blatt -> inBluete[blatt] = s);
			}
		}
		if (!stufenEnde && marke[b] == INNER) {
			markiereAufgeloesteInnereBluete(b);
		}
		marke[b] = KEINE;
		markenEnde[b] = KEINE;
		bluetenKinder[b] = null;
		bluetenEnden[b] = null;
		bluetenBasis[b] = KEINE;
		bluetenBesteKanten[b] = null;
		besteKante[b] = KEINE;
		freieBlueten.addLast(b);
	}

	private void markiereAufgeloesteInnereBluete(int b) {
		int[] kinder = bluetenKinder[b];
		int[] enden = bluetenEnden[b];
		int eintrittsKind = inBluete[endpunkt[markenEnde[b] ^ 1]];
		int j = indexVon(kinder, eintrittsKind);
		int schritt;
		int versatz;
		if ((j & 1) != 0) {
			j -= kinder.length;
			schritt = 1;
			versatz = 0;
		} else {
			schritt = -1;
			versatz = 1;
		}
		int p = markenEnde[b];
		while (j != 0) {
			marke[endpunkt[p ^ 1]] = FREI;
			marke[endpunkt[enden[ring(j - versatz, enden)] ^ versatz ^ 1]] = FREI;
			markiere(endpunkt[p ^ 1], INNER, p);
			erlaubt[enden[ring(j - versatz, enden)] / 2] = true;
			j += schritt;
			p = enden[ring(j - versatz, enden)] ^ versatz;
			erlaubt[p / 2] = true;
			j += schritt;
		}
		int bv = kinder[ring(j, kinder)];
		marke[endpunkt[p ^ 1]] = INNER;
		marke[bv] = INNER;
		markenEnde[endpunkt[p ^ 1]] = p;
		markenEnde[bv] = p;
		besteKante[bv] = KEINE;
		j += schritt;
		while (kinder[ring(j, kinder)] != eintrittsKind) {
			bv = kinder[ring(j, kinder)];
			if (marke[bv] != AEUSSER) {
				int blatt = erstesMarkiertesBlatt(bv);
				if (blatt != KEINE) {
					marke[blatt] = FREI;
					marke[endpunkt[partner[bluetenBasis[bv]]]] = FREI;
					markiere(blatt, INNER, markenEnde[blatt]);
				}
			}
			j += schritt;
		}
	}

	private int erstesMarkiertesBlatt(int bluete) {
		int[] gefunden = { KEINE };
		fuerBlaetter(bluete, blatt -> {
			if (gefunden[0] == KEINE && marke[blatt] != FREI) {
				gefunden[0] = blatt;
			}
		});
		return gefunden[0];
	}

	/** Tauscht die Matching-Kanten entlang des augmentierenden Pfads über Kante {@code k}. */
	private void augmentiere(int k) {
		augmentiereBaum(kanteVon[k], 2 * k + 1);
		augmentiereBaum(kanteZu[k], 2 * k);
	}

	private void augmentiereBaum(int start, int startEnde) {
		int s = start;
		int p = startEnde;
		while (true) {
			int bs = inBluete[s];
			if (bs >= knoten) {
				augmentiereBluete(bs, s);
			}
			partner[s] = p;
			if (markenEnde[bs] == KEINE) {
				return;
			}
			int bt = inBluete[endpunkt[markenEnde[bs]]];
			s = endpunkt[markenEnde[bt]];
			int j = endpunkt[markenEnde[bt] ^ 1];
			if (bt >= knoten) {
				augmentiereBluete(bt, j);
			}
			partner[j] = markenEnde[bt];
			p = markenEnde[bt] ^ 1;
		}
	}

	/** Tauscht die Matching-Kanten in Blüte {@code b} so, dass Knoten {@code v} ihre neue Basis wird. */
	private void augmentiereBluete(int b, int v) {
		int t = v;
		while (bluetenVater[t] != b) {
			t = bluetenVater[t];
		}
		if (t >= knoten) {
			augmentiereBluete(t, v);
		}
		int[] kinder = bluetenKinder[b];
		int[] enden = bluetenEnden[b];
		int i = indexVon(kinder, t);
		int j = i;
		int schritt;
		int versatz;
		if ((i & 1) != 0) {
			j -= kinder.length;
			schritt = 1;
			versatz = 0;
		} else {
			schritt = -1;
			versatz = 1;
		}
		while (j != 0) {
			j += schritt;
			t = kinder[ring(j, kinder)];
			int p = enden[ring(j - versatz, enden)] ^ versatz;
			if (t >= knoten) {
				augmentiereBluete(t, endpunkt[p]);
			}
			j += schritt;
			t = kinder[ring(j, kinder)];
			if (t >= knoten) {
				augmentiereBluete(t, endpunkt[p ^ 1]);
			}
			partner[endpunkt[p]] = p ^ 1;
			partner[endpunkt[p ^ 1]] = p;
		}
		bluetenKinder[b] = gedreht(kinder, i);
		bluetenEnden[b] = gedreht(enden, i);
		bluetenBasis[b] = bluetenBasis[bluetenKinder[b][0]];
	}

	private void fuerBlaetter(int bluete, IntConsumer aktion) {
		if (bluete < knoten) {
			aktion.accept(bluete);
			return;
		}
		for (int kind : bluetenKinder[bluete]) {
			fuerBlaetter(kind, aktion);
		}
	}

	private static int[] gefuellt(int laenge, int wert) {
		int[] feld = new int[laenge];
		Arrays.fill(feld, wert);
		return feld;
	}

	private static int indexVon(int[] feld, int wert) {
		for (int i = 0; i < feld.length; i++) {
			if (feld[i] == wert) {
				return i;
			}
		}
		throw new IllegalStateException("Teilblüte fehlt: " + wert);
	}

	/** Index wie in einem Ring: negative Werte zählen vom Ende. */
	private static int ring(int index, int[] feld) {
		return Math.floorMod(index, feld.length);
	}

	private static int[] gedreht(int[] feld, int start) {
		int[] neu = new int[feld.length];
		for (int i = 0; i < feld.length; i++) {
			neu[i] = feld[(start + i) % feld.length];
		}
		return neu;
	}
}
