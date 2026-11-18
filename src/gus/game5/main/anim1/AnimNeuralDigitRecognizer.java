package gus.game5.main.anim1;

import java.util.Locale;

import java.awt.Color;

import gus.game5.core.drawing.Drawing1;
import gus.game5.core.game.Game1;
import gus.game5.core.game.Settings;
import gus.game5.core.keyboard.Keyboard;
import gus.game5.core.util.UtilRandom;

public class AnimNeuralDigitRecognizer extends Game1 {

	public static final long SLEEP = 30;
	public static final int WIDTH = 900;
	public static final int HEIGHT = 700;

	public static final int GRID_W = 5;
	public static final int GRID_H = 7;
	public static final int CELL = 36;
	public static final int INPUT_X = 60;
	public static final int INPUT_Y = 170;

	public static final int BARS_X = 310;
	public static final int BARS_Y = 170;
	public static final int BAR_W = 260;
	public static final int BAR_H = 18;
	public static final int BAR_GAP = 25;

	public static final int PANEL_X = 605;
	public static final int PANEL_W = 275;

	public static final int CURVE_LABEL_X = 606;
	public static final int CURVE_X = 645;
	public static final int CURVE_Y = 460;
	public static final int CURVE_W = 235;
	public static final int CURVE_H = 150;
	public static final double CURVE_MIN = 0.0;

	public static final int DIGIT_COUNT = 10;
	public static final int DIM = GRID_W*GRID_H;
	public static final int HIDDEN = 16;
	public static final double LEARNING_RATE = 0.5;
	public static final double DECAY_STEPS = 8000;
	public static final double WEIGHT_INIT1 = 0.5/Math.sqrt(DIM);
	public static final double WEIGHT_INIT2 = 0.5/Math.sqrt(HIDDEN);
	public static final int STEPS_PER_FRAME = 40;
	public static final int NOISE_MAX_FLIPS = 2;
	public static final int DISPLAY_CYCLE_FRAMES = 60;

	public static final int EVAL_NOISY_TRIES = 6;
	public static final double ACCURACY_TARGET = 0.92;
	public static final int HOLD_FRAMES = 70;
	public static final int MAX_STEPS = 60000;
	public static final int PAUSE_FRAMES = 110;

	public static final Color COLOR_BG = new Color(10, 14, 20);
	public static final Color COLOR_TEXT = new Color(150, 170, 195);
	public static final Color COLOR_TITLE = new Color(255, 200, 60);
	public static final Color COLOR_BORDER = new Color(90, 110, 140);
	public static final Color COLOR_OK = new Color(140, 235, 150);
	public static final Color COLOR_BAD = new Color(255, 60, 60);
	public static final Color COLOR_CURVE = new Color(120, 235, 180);
	public static final Color COLOR_GRID = new Color(45, 55, 70);
	public static final Color COLOR_BAR = new Color(90, 180, 255);
	public static final Color COLOR_BAR_TRUE = new Color(140, 235, 150);

	public static final int CELL_OFF_RGB = new Color(24, 30, 40).getRGB();
	public static final int CELL_ON_RGB = new Color(255, 200, 60).getRGB();

	private static final String[][] DIGIT_ROWS = new String[][] {
			{".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."},
			{"..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."},
			{".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"},
			{".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."},
			{"...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."},
			{"#####", "#....", "####.", "....#", "....#", "#...#", ".###."},
			{"..##.", ".#...", "#....", "####.", "#...#", "#...#", ".###."},
			{"#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."},
			{".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."},
			{".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##.."}
	};

	public static void main(String[] args) {
		AnimNeuralDigitRecognizer main = new AnimNeuralDigitRecognizer();
		main.displayInWindows();
		main.start();
	}

	protected void initSettings(Settings s) {
		s.setTitle("Reseau de neurones - reconnaissance de chiffres sur grille de pixels");
		s.setWidth(WIDTH);
		s.setHeight(HEIGHT);
		s.setSleep(SLEEP);
		s.setBackground(COLOR_BG);
	}

	/*
	 * DATA
	 */

	private double[][] weight1;
	private double[] bias1;
	private double[][] weight2;
	private double[] bias2;
	private double[] hidden;
	private double[] rawOut;
	private double[] prob;

	private double[][] digit;

	private int step;
	private double accuracy;
	private int hold;
	private int pause;

	private int displayDigit;
	private int displayTick;
	private double[] displayInput;
	private double[] displayProb;
	private boolean displayOk;

	private double[] history;
	private int historySize;
	private int historyEvery;
	private int historyTick;

	protected void initialize1() {
		weight1 = new double[HIDDEN][DIM];
		bias1 = new double[HIDDEN];
		weight2 = new double[DIGIT_COUNT][HIDDEN];
		bias2 = new double[DIGIT_COUNT];
		hidden = new double[HIDDEN];
		rawOut = new double[DIGIT_COUNT];
		prob = new double[DIGIT_COUNT];

		digit = new double[DIGIT_COUNT][DIM];
		for(int d=0;d<DIGIT_COUNT;d++) buildDigit(d);

		displayInput = new double[DIM];
		displayProb = new double[DIGIT_COUNT];
		history = new double[CURVE_W];

		resetRun();

		addDraw(new InputGrid());
		addDraw(new Bars());
		addDraw(new Curve());
		addDraw(new Hud());
	}

	protected void turn() {
		Keyboard k = keyboard();
		if(k.in().F1()) { restart(); return; }
		if(k.in().F2()) { exit(); return; }

		displayTick++;
		if(displayTick>=DISPLAY_CYCLE_FRAMES) {
			displayTick = 0;
			displayDigit = (displayDigit+1)%DIGIT_COUNT;
			buildNoisy(displayDigit, displayInput);
		}
		forward(displayInput);
		displayOk = argmax()==displayDigit;
		System.arraycopy(prob, 0, displayProb, 0, DIGIT_COUNT);

		if(done()) {
			pause++;
			if(pause<PAUSE_FRAMES) return;
			resetRun();
			return;
		}

		for(int i=0;i<STEPS_PER_FRAME;i++) learn();
		step += STEPS_PER_FRAME;

		evaluate();
		pushHistory();

		if(accuracy>=ACCURACY_TARGET) hold++;
		else hold = 0;
	}

	/*
	 * RUN
	 */

	private void resetRun() {
		for(int j=0;j<HIDDEN;j++) {
			for(int i=0;i<DIM;i++) weight1[j][i] = UtilRandom.randomDouble(-WEIGHT_INIT1, WEIGHT_INIT1);
			bias1[j] = 0;
		}
		for(int c=0;c<DIGIT_COUNT;c++) {
			for(int j=0;j<HIDDEN;j++) weight2[c][j] = UtilRandom.randomDouble(-WEIGHT_INIT2, WEIGHT_INIT2);
			bias2[c] = 0;
		}

		step = 0;
		hold = 0;
		pause = 0;
		displayDigit = 0;
		displayTick = 0;
		buildNoisy(displayDigit, displayInput);

		historySize = 0;
		historyEvery = 1;
		historyTick = 0;

		evaluate();
		pushHistory();
	}

	private boolean done() {
		return hold>=HOLD_FRAMES || step>=MAX_STEPS;
	}

	/*
	 * DIGITS
	 */

	private void buildDigit(int d) {
		String[] rows = DIGIT_ROWS[d];
		for(int j=0;j<GRID_H;j++) {
			String row = rows[j];
			for(int i=0;i<GRID_W;i++) {
				digit[d][j*GRID_W+i] = row.charAt(i)=='#' ? 1.0 : 0.0;
			}
		}
	}

	private void buildNoisy(int d, double[] out) {
		System.arraycopy(digit[d], 0, out, 0, DIM);
		int flips = UtilRandom.randomInt(NOISE_MAX_FLIPS+1);
		for(int f=0;f<flips;f++) {
			int index = UtilRandom.randomInt(DIM);
			out[index] = 1.0-out[index];
		}
	}

	/*
	 * NETWORK
	 */

	private void forward(double[] x) {
		for(int j=0;j<HIDDEN;j++) {
			double sum = bias1[j];
			for(int i=0;i<DIM;i++) sum += weight1[j][i]*x[i];
			hidden[j] = Math.tanh(sum);
		}
		double max = -Double.MAX_VALUE;
		for(int c=0;c<DIGIT_COUNT;c++) {
			double sum = bias2[c];
			for(int j=0;j<HIDDEN;j++) sum += weight2[c][j]*hidden[j];
			rawOut[c] = sum;
			if(sum>max) max = sum;
		}
		double total = 0;
		for(int c=0;c<DIGIT_COUNT;c++) {
			prob[c] = Math.exp(rawOut[c]-max);
			total += prob[c];
		}
		for(int c=0;c<DIGIT_COUNT;c++) prob[c] /= total;
	}

	private int argmax() {
		int best = 0;
		for(int c=1;c<DIGIT_COUNT;c++) if(rawOut[c]>rawOut[best]) best = c;
		return best;
	}

	private double rate() {
		return LEARNING_RATE/(1+step/DECAY_STEPS);
	}

	private double[] trainInput = new double[DIM];

	private void learn() {
		int label = UtilRandom.randomInt(DIGIT_COUNT);
		buildNoisy(label, trainInput);
		double rate = rate();
		forward(trainInput);

		double[] dRaw = new double[DIGIT_COUNT];
		for(int c=0;c<DIGIT_COUNT;c++) dRaw[c] = prob[c]-(c==label ? 1 : 0);

		double[] dHidden = new double[HIDDEN];
		for(int j=0;j<HIDDEN;j++) {
			double sum = 0;
			for(int c=0;c<DIGIT_COUNT;c++) sum += dRaw[c]*weight2[c][j];
			dHidden[j] = sum*(1-hidden[j]*hidden[j]);
		}

		for(int c=0;c<DIGIT_COUNT;c++) {
			for(int j=0;j<HIDDEN;j++) weight2[c][j] -= rate*dRaw[c]*hidden[j];
			bias2[c] -= rate*dRaw[c];
		}
		for(int j=0;j<HIDDEN;j++) {
			for(int i=0;i<DIM;i++) weight1[j][i] -= rate*dHidden[j]*trainInput[i];
			bias1[j] -= rate*dHidden[j];
		}
	}

	private double[] evalInput = new double[DIM];

	private void evaluate() {
		int good = 0;
		int total = 0;
		for(int d=0;d<DIGIT_COUNT;d++) {
			forward(digit[d]);
			if(argmax()==d) good++;
			total++;
			for(int t=0;t<EVAL_NOISY_TRIES;t++) {
				buildNoisy(d, evalInput);
				forward(evalInput);
				if(argmax()==d) good++;
				total++;
			}
		}
		accuracy = (double)good/total;
	}

	/*
	 * HISTORY
	 */

	private void pushHistory() {
		historyTick++;
		if(historyTick<historyEvery) return;
		historyTick = 0;

		if(historySize>=CURVE_W) {
			for(int i=0;i<CURVE_W/2;i++) history[i] = history[2*i];
			historySize = CURVE_W/2;
			historyEvery *= 2;
		}

		history[historySize] = accuracy;
		historySize++;
	}

	/*
	 * COLOR
	 */

	private static Color blend(double t) {
		int r0 = (CELL_OFF_RGB>>16)&0xFF, g0 = (CELL_OFF_RGB>>8)&0xFF, b0 = CELL_OFF_RGB&0xFF;
		int r1 = (CELL_ON_RGB>>16)&0xFF, g1 = (CELL_ON_RGB>>8)&0xFF, b1 = CELL_ON_RGB&0xFF;
		int r = (int)(r0*(1-t)+r1*t);
		int g = (int)(g0*(1-t)+g1*t);
		int b = (int)(b0*(1-t)+b1*t);
		return new Color(r, g, b);
	}

	private static double curveY(double value) {
		double ratio = (value-CURVE_MIN)/(1-CURVE_MIN);
		if(ratio<0) ratio = 0;
		if(ratio>1) ratio = 1;
		return CURVE_Y+CURVE_H*(1-ratio);
	}

	private static String percent(double value) {
		return String.format(Locale.US, "%.1f", 100*value)+" %";
	}

	/*
	 * INPUT GRID DRAWING
	 */

	private class InputGrid extends Drawing1 {

		protected void draw() {
			drawString(COLOR_TEXT, fontPlain(12), p(INPUT_X, INPUT_Y-16), "grille presentee au reseau");
			for(int j=0;j<GRID_H;j++) {
				for(int i=0;i<GRID_W;i++) {
					fillRect(blend(displayInput[j*GRID_W+i]), p(INPUT_X+i*CELL, INPUT_Y+j*CELL), CELL-2, CELL-2);
				}
			}
			drawRect(COLOR_BORDER, p(INPUT_X-2, INPUT_Y-2), GRID_W*CELL, GRID_H*CELL);

			Color stateColor = displayOk ? COLOR_OK : COLOR_BAD;
			String stateText = displayOk ? "reconnu correctement" : "mal reconnu";
			drawString(stateColor, fontBold(13), p(INPUT_X, INPUT_Y+GRID_H*CELL+22), stateText);
		}
	}

	/*
	 * BARS DRAWING
	 */

	private class Bars extends Drawing1 {

		protected void draw() {
			drawString(COLOR_TEXT, fontPlain(12), p(BARS_X, BARS_Y-16), "probabilite de sortie par chiffre");
			for(int c=0;c<DIGIT_COUNT;c++) {
				double y = BARS_Y+c*BAR_GAP;
				Color color = c==displayDigit ? COLOR_BAR_TRUE : COLOR_BAR;
				drawString(COLOR_TEXT, fontPlain(12), p(BARS_X-20, y+BAR_H-4), String.valueOf(c));
				fillRect(COLOR_GRID, p(BARS_X, y), BAR_W, BAR_H);
				fillRect(color, p(BARS_X, y), BAR_W*displayProb[c], BAR_H);
				drawRect(COLOR_BORDER, p(BARS_X, y), BAR_W, BAR_H);
			}
		}
	}

	/*
	 * CURVE DRAWING
	 */

	private class Curve extends Drawing1 {

		protected void draw() {
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, CURVE_Y-12), "precision au fil des iterations");
			fillRect(COLOR_BG, p(CURVE_X, CURVE_Y), CURVE_W, CURVE_H);
			drawRect(COLOR_BORDER, p(CURVE_X, CURVE_Y), CURVE_W, CURVE_H);

			for(int i=1;i<5;i++) {
				double y = CURVE_Y+CURVE_H*i/5.0;
				drawLine(COLOR_GRID, p(CURVE_X+1, y), p(CURVE_X+CURVE_W-1, y));
			}

			double targetY = curveY(ACCURACY_TARGET);
			drawLine(COLOR_OK, p(CURVE_X+1, targetY), p(CURVE_X+CURVE_W-1, targetY));

			for(int i=1;i<historySize;i++) {
				drawLine(COLOR_CURVE,
						p(CURVE_X+i-1, curveY(history[i-1])),
						p(CURVE_X+i, curveY(history[i])));
			}

			drawString(COLOR_TEXT, fontPlain(11), p(CURVE_LABEL_X, CURVE_Y+5), "100 %");
			drawString(COLOR_OK, fontPlain(11), p(CURVE_LABEL_X, targetY+4), percent(ACCURACY_TARGET));
			drawString(COLOR_TEXT, fontPlain(11), p(CURVE_LABEL_X, CURVE_Y+CURVE_H+4), "0 %");
		}
	}

	/*
	 * HUD
	 */

	private class Hud extends Drawing1 {

		protected void draw() {
			drawString(COLOR_TITLE, fontBold(15), p(16, 28), "RESEAU DE NEURONES - RECONNAISSANCE DE CHIFFRES");
			drawString(COLOR_TEXT, fontPlain(13), p(16, 50),
					"grille "+GRID_W+"x"+GRID_H+" ("+DIM+" entrees) - "+HIDDEN+" (tanh) - "+DIGIT_COUNT+" (softmax), entrainement sur versions bruitees");
			drawString(COLOR_TEXT, fontPlain(13), p(16, 70),
					"pas d'apprentissage "+String.format(Locale.US, "%.4f", rate())+"   jusqu'a "+NOISE_MAX_FLIPS+" pixels inverses par exemple");

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 140), "ETAT");
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 168), "iterations   "+Math.min(step, MAX_STEPS)+" / "+MAX_STEPS);
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 190), "chiffres     "+DIGIT_COUNT);
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 212), "precision    "+percent(accuracy)+" (propre + bruitee)");
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 234), "palier       "+Math.min(hold, HOLD_FRAMES)+" / "+HOLD_FRAMES);

			if(hold>=HOLD_FRAMES) {
				drawString(COLOR_OK, fontBold(13), p(16, 92), "reconnaissance apprise et stabilisee - nouvel apprentissage dans un instant");
			} else if(step>=MAX_STEPS) {
				drawString(COLOR_TITLE, fontBold(13), p(16, 92), "limite d'iterations atteinte - nouvel apprentissage dans un instant");
			}

			drawString(COLOR_TEXT, fontPlain(11), p(16, HEIGHT-16), "F1 relancer   F2 quitter");
		}
	}
}
