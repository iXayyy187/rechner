package de.taschenrechner;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Taschenrechner in der Bildschirmmitte. Kein abgedunkelter Hintergrund,
 * das Spiel pausiert nicht -> das Gameplay bleibt rundherum sichtbar.
 */
public class CalculatorScreen extends Screen {
	/** Zustand bleibt erhalten, auch wenn man den Rechner zu- und wieder aufmacht. */
	private static final Calc CALC = new Calc();

	private static final String[][] LABELS = {
		{"C", "<", "%", "÷"},
		{"7", "8", "9", "×"},
		{"4", "5", "6", "-"},
		{"1", "2", "3", "+"},
		{"±", "0", ",", "="}
	};

	// Layout
	private static final int PW = 148;
	private static final int PH = 222;
	private static final int PAD = 8;
	private static final int BW = 30;
	private static final int BH = 24;
	private static final int GAP = 4;
	private static final int DISPLAY_Y = 20;
	private static final int DISPLAY_H = 50;
	private static final int BUTTONS_Y = DISPLAY_Y + DISPLAY_H + 8;

	// Farben (ARGB)
	private static final int PANEL = 0xD0111526;
	private static final int DISPLAY_BG = 0xFF090C18;
	private static final int BORDER_TOP = 0xFF00E5FF;
	private static final int BORDER_BOTTOM = 0xFFB026FF;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int TEXT_DIM = 0xFF8A92B8;
	private static final int NUMBER = 0xFF7DF9FF;
	private static final int WORDS = 0xFFC9A0FF;

	private final KeyMapping toggleKey;
	private int pressedRow = -1;
	private int pressedCol = -1;
	private long pressedAt = 0;

	public CalculatorScreen(KeyMapping toggleKey) {
		super(Component.literal("Taschenrechner"));
		this.toggleKey = toggleKey;
	}

	/** Das Spiel soll im Hintergrund weiterlaufen. */
	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private int panelX() { return (this.width - PW) / 2; }
	private int panelY() { return (this.height - PH) / 2; }
	private int btnX(int col) { return panelX() + PAD + col * (BW + GAP); }
	private int btnY(int row) { return panelY() + BUTTONS_Y + row * (BH + GAP); }

	// ---------------------------------------------------------------- Zeichnen

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		// Absichtlich KEIN super-Aufruf: so wird kein dunkler Hintergrund / Blur gezeichnet.
		int px = panelX();
		int py = panelY();

		// Leichter Glow + Neon-Rahmen (Verlauf cyan -> lila)
		g.fill(px - 2, py - 2, px + PW + 2, py + PH + 2, 0x22B026FF);
		g.fillGradient(px - 1, py - 1, px + PW + 1, py + PH + 1, BORDER_TOP, BORDER_BOTTOM);
		g.fill(px, py, px + PW, py + PH, 0xFF0B0E1C); // solide Basis, damit der Rand sauber bleibt
		g.fill(px, py, px + PW, py + PH, PANEL);

		// Titelzeile
		g.text(this.font, "RECHNER", px + PAD, py + 6, BORDER_TOP, true);
		String hint = "ESC";
		g.text(this.font, hint, px + PW - PAD - this.font.width(hint), py + 6, TEXT_DIM, false);

		drawDisplay(g, px, py);

		char pending = CALC.pendingOp();
		for (int r = 0; r < LABELS.length; r++) {
			for (int c = 0; c < 4; c++) {
				drawButton(g, r, c, mouseX, mouseY, pending);
			}
		}
	}

	private void drawDisplay(GuiGraphicsExtractor g, int px, int py) {
		int x1 = px + PAD;
		int x2 = px + PW - PAD;
		int y1 = py + DISPLAY_Y;
		int y2 = y1 + DISPLAY_H;

		roundRect(g, x1 - 1, y1 - 1, x2 - x1 + 2, DISPLAY_H + 2, 0x6600E5FF);
		roundRect(g, x1, y1, x2 - x1, DISPLAY_H, DISPLAY_BG);

		int right = x2 - 6;

		// kleine Rechenzeile
		String expr = CALC.expression();
		if (!expr.isEmpty()) {
			g.text(this.font, expr, right - this.font.width(expr), y1 + 5, TEXT_DIM, false);
		}

		// grosse Zahl (wird automatisch kleiner, wenn sie nicht passt)
		String num = CALC.display();
		float maxW = (x2 - x1) - 12;
		float scale = 2.0f;
		int w = this.font.width(num);
		if (w * scale > maxW) scale = Math.max(0.8f, maxW / w);
		float ty = y1 + 17 + (2.0f - scale) * 4.5f;
		g.pose().pushMatrix();
		g.pose().translate(right - w * scale, ty);
		g.pose().scale(scale, scale);
		g.text(this.font, num, 0, 0, NUMBER, true);
		g.pose().popMatrix();

		// Grössenordnung in Worten, z. B. "50 Millionen"
		String words = CALC.words();
		if (!words.isEmpty()) {
			g.text(this.font, words, right - this.font.width(words), y2 - 12, WORDS, false);
		}
	}

	private void drawButton(GuiGraphicsExtractor g, int r, int c, int mx, int my, char pending) {
		String label = LABELS[r][c];
		int x = btnX(c);
		int y = btnY(r);
		boolean hover = mx >= x && mx < x + BW && my >= y && my < y + BH;
		boolean flash = r == pressedRow && c == pressedCol && System.currentTimeMillis() - pressedAt < 130;

		int base;
		int hi;
		int txt = TEXT;
		switch (label) {
			case "=" -> { base = 0xFF00B89E; hi = 0xFF2EEBCF; txt = 0xFF04201C; }
			case "C" -> { base = 0xFFC92F55; hi = 0xFFFF5C7E; }
			case "÷", "×", "-", "+" -> { base = 0xFF6636D1; hi = 0xFF8A5CF5; }
			case "<", "%", "±" -> { base = 0xFF323A66; hi = 0xFF485290; }
			default -> { base = 0xFF1D2342; hi = 0xFF2D3763; }
		}
		int color = (hover || flash) ? hi : base;

		int dy = flash ? 1 : 0;
		roundRect(g, x, y + 2, BW, BH, 0x66000000); // Schatten
		roundRect(g, x, y + dy, BW, BH, color);
		// feiner Glanz oben
		g.fill(x + 2, y + dy + 1, x + BW - 2, y + dy + 2, 0x22FFFFFF);

		// aktiver Operator bekommt einen weissen Rahmen
		if (pending != 0 && label.length() == 1 && label.charAt(0) == pending) {
			g.fill(x + 1, y + dy, x + BW - 1, y + dy + 1, 0xFFFFFFFF);
			g.fill(x + 1, y + dy + BH - 1, x + BW - 1, y + dy + BH, 0xFFFFFFFF);
			g.fill(x, y + dy + 1, x + 1, y + dy + BH - 1, 0xFFFFFFFF);
			g.fill(x + BW - 1, y + dy + 1, x + BW, y + dy + BH - 1, 0xFFFFFFFF);
		}

		int tw = this.font.width(label);
		g.text(this.font, label, x + (BW - tw) / 2, y + dy + (BH - 8) / 2, txt, false);
	}

	/** Rechteck mit leicht abgerundeten Ecken. */
	private static void roundRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		g.fill(x + 2, y, x + w - 2, y + h, color);
		g.fill(x, y + 2, x + w, y + h - 2, color);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
	}

	// ---------------------------------------------------------------- Eingabe

	private void press(String label) {
		switch (label) {
			case "C" -> CALC.clear();
			case "<" -> CALC.backspace();
			case "%" -> CALC.percent();
			case "±" -> CALC.negate();
			case "," -> CALC.decimal();
			case "=" -> CALC.equals();
			case "÷", "×", "-", "+" -> CALC.operator(label.charAt(0));
			default -> CALC.digit(label.charAt(0));
		}
	}

	private void flash(String label) {
		for (int r = 0; r < LABELS.length; r++) {
			for (int c = 0; c < 4; c++) {
				if (LABELS[r][c].equals(label)) {
					pressedRow = r;
					pressedCol = c;
					pressedAt = System.currentTimeMillis();
					return;
				}
			}
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			double mx = event.x();
			double my = event.y();
			for (int r = 0; r < LABELS.length; r++) {
				for (int c = 0; c < 4; c++) {
					int x = btnX(c);
					int y = btnY(r);
					if (mx >= x && mx < x + BW && my >= y && my < y + BH) {
						pressedRow = r;
						pressedCol = c;
						pressedAt = System.currentTimeMillis();
						press(LABELS[r][c]);
						return true;
					}
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		int cp = event.codepoint();
		if (cp >= '0' && cp <= '9') {
			String s = String.valueOf((char) cp);
			flash(s);
			press(s);
			return true;
		}
		String label = switch (cp) {
			case '+' -> "+";
			case '-' -> "-";
			case '*', 'x', 'X' -> "×";
			case '/', ':' -> "÷";
			case ',', '.' -> ",";
			case '=' -> "=";
			case '%' -> "%";
			default -> null;
		};
		if (label != null) {
			flash(label);
			press(label);
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		// Gleicher Hotkey schliesst den Rechner wieder
		if (toggleKey != null && toggleKey.matches(event)) {
			this.onClose();
			return true;
		}
		int key = event.key();
		if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
			flash("=");
			press("=");
			return true;
		}
		if (key == GLFW.GLFW_KEY_BACKSPACE) {
			flash("<");
			press("<");
			return true;
		}
		if (key == GLFW.GLFW_KEY_DELETE) {
			flash("C");
			press("C");
			return true;
		}
		return super.keyPressed(event); // ESC schliesst
	}
}
