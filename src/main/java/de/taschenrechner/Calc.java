package de.taschenrechner;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Reine Rechenlogik (keine Minecraft-Klassen). Zahlen werden deutsch angezeigt:
 * Punkt als Tausendertrenner (1.000.000), Komma als Dezimaltrenner.
 */
public final class Calc {
	private static final int MAX_DIGITS = 15;
	private static final MathContext MC = new MathContext(15, RoundingMode.HALF_UP);
	private static final BigDecimal E15 = new BigDecimal("1E15");

	/** Aktuelle Eingabe, Dezimaltrenner ist ',' (z. B. "-1234,5"). */
	private String entry = "0";
	private BigDecimal acc = null;
	private char op = 0;
	private boolean startNew = true;
	private boolean error = false;
	private String expr = "";

	public void clear() {
		entry = "0";
		acc = null;
		op = 0;
		startNew = true;
		error = false;
		expr = "";
	}

	public void digit(char d) {
		if (error) clear();
		if (startNew) {
			entry = String.valueOf(d);
			startNew = false;
			return;
		}
		if (entry.equals("0")) {
			entry = String.valueOf(d);
		} else if (entry.equals("-0")) {
			entry = "-" + d;
		} else if (digitCount(entry) < MAX_DIGITS) {
			entry += d;
		}
	}

	public void decimal() {
		if (error) clear();
		if (startNew) {
			entry = "0";
			startNew = false;
		}
		if (!entry.contains(",") && digitCount(entry) < MAX_DIGITS) entry += ",";
	}

	public void backspace() {
		if (error) { clear(); return; }
		if (startNew) return;
		if (entry.length() <= 1 || (entry.length() == 2 && entry.startsWith("-"))) {
			entry = "0";
		} else {
			entry = entry.substring(0, entry.length() - 1);
		}
	}

	public void negate() {
		if (error) return;
		if (entry.equals("0")) return;
		entry = entry.startsWith("-") ? entry.substring(1) : "-" + entry;
	}

	public void percent() {
		if (error) return;
		entry = plain(current().divide(new BigDecimal(100), MC));
		startNew = true;
	}

	/** op: '+', '-', '×', '÷' */
	public void operator(char newOp) {
		if (error) return;
		if (op != 0 && startNew) {
			op = newOp; // Operator nur austauschen
			expr = format(acc) + " " + op;
			return;
		}
		BigDecimal cur = current();
		if (op != 0) {
			BigDecimal r = apply(acc, op, cur);
			if (r == null) { fail(); return; }
			acc = r;
			entry = plain(acc);
		} else {
			acc = cur;
		}
		op = newOp;
		startNew = true;
		expr = format(acc) + " " + op;
	}

	public void equals() {
		if (error || op == 0) return;
		BigDecimal cur = current();
		BigDecimal r = apply(acc, op, cur);
		if (r == null) { fail(); return; }
		expr = format(acc) + " " + op + " " + format(cur) + " =";
		entry = plain(r);
		acc = null;
		op = 0;
		startNew = true;
	}

	private void fail() {
		error = true;
		entry = "Fehler";
		acc = null;
		op = 0;
		startNew = true;
		expr = "Durch 0 geht nicht";
	}

	private static BigDecimal apply(BigDecimal a, char o, BigDecimal b) {
		switch (o) {
			case '+': return a.add(b, MC);
			case '-': return a.subtract(b, MC);
			case '×': return a.multiply(b, MC);
			case '÷':
				if (b.signum() == 0) return null;
				return a.divide(b, MC);
			default: return b;
		}
	}

	private BigDecimal current() {
		try {
			return new BigDecimal(entry.replace(',', '.'));
		} catch (NumberFormatException e) {
			return BigDecimal.ZERO;
		}
	}

	private static int digitCount(String s) {
		int n = 0;
		for (int i = 0; i < s.length(); i++) if (Character.isDigit(s.charAt(i))) n++;
		return n;
	}

	/** BigDecimal -> Eingabe-String mit ',' ohne Tausenderpunkte. */
	private static String plain(BigDecimal v) {
		v = v.round(MC);
		if (v.signum() == 0) return "0";
		v = v.stripTrailingZeros();
		String s = v.abs().compareTo(E15) >= 0 ? v.round(new MathContext(9)).toString() : v.toPlainString();
		return s.replace('.', ',');
	}

	/** Eingabe-String -> Anzeige mit Tausenderpunkten. Bleibt beim Tippen stabil (z. B. "1.000,"). */
	public static String group(String raw) {
		if (raw.indexOf('E') >= 0) return raw.replace('.', ',');
		String sign = "";
		if (raw.startsWith("-")) { sign = "-"; raw = raw.substring(1); }
		String intPart = raw;
		String dec = "";
		int c = raw.indexOf(',');
		if (c >= 0) { intPart = raw.substring(0, c); dec = raw.substring(c); }
		StringBuilder sb = new StringBuilder();
		int len = intPart.length();
		for (int i = 0; i < len; i++) {
			sb.append(intPart.charAt(i));
			int rest = len - 1 - i;
			if (rest > 0 && rest % 3 == 0) sb.append('.');
		}
		return sign + sb + dec;
	}

	private static String format(BigDecimal v) {
		return group(plain(v));
	}

	/** Haupt-Anzeige, z. B. "50.000.000". */
	public String display() {
		return error ? entry : group(entry);
	}

	/** Kleine Zeile darüber, z. B. "1.200 +". */
	public String expression() {
		return expr;
	}

	/** Der gerade wartende Operator oder 0. */
	public char pendingOp() {
		return op;
	}

	/** Lesbare Größenordnung, z. B. "50 Millionen" (leer unter 1.000). */
	public String words() {
		if (error || entry.indexOf('E') >= 0) return "";
		BigDecimal a = current().abs();
		BigDecimal div;
		String sing, plur;
		if (a.compareTo(new BigDecimal("1E15")) >= 0 || a.compareTo(new BigDecimal(1000)) < 0) return "";
		if (a.compareTo(new BigDecimal("1E12")) >= 0) { div = new BigDecimal("1E12"); sing = "Billion"; plur = "Billionen"; }
		else if (a.compareTo(new BigDecimal("1E9")) >= 0) { div = new BigDecimal("1E9"); sing = "Milliarde"; plur = "Milliarden"; }
		else if (a.compareTo(new BigDecimal("1E6")) >= 0) { div = new BigDecimal("1E6"); sing = "Million"; plur = "Millionen"; }
		else { div = new BigDecimal(1000); sing = "Tausend"; plur = "Tausend"; }
		BigDecimal q = a.divide(div, 2, RoundingMode.HALF_UP).stripTrailingZeros();
		if (q.scale() < 0) q = q.setScale(0);
		boolean exact = q.multiply(div).compareTo(a) == 0;
		String num = q.toPlainString().replace('.', ',');
		String name = q.compareTo(BigDecimal.ONE) == 0 ? sing : plur;
		return (exact ? "" : "~ ") + num + " " + name;
	}
}
