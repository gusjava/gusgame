package gus.game5.main.anim1;

import java.util.Locale;

import java.awt.Color;

import gus.game5.core.drawing.Drawing1;
import gus.game5.core.game.Game1;
import gus.game5.core.game.Settings;
import gus.game5.core.keyboard.Keyboard;
import gus.game5.core.util.UtilRandom;

public class AnimNeuralRegression extends Game1 {

	public static final long SLEEP = 30;
	public static final int WIDTH = 900;
	public static final int HEIGHT = 700;

	public static final int PLOT_X = 20;
	public static final int PLOT_Y = 110;
	public static final int PLOT_SIZE = 560;
	public static final double Y_RANGE = 1.6;

	public static final int PANEL_X = 605;
	public static final int PANEL_W = 275;

	public static final int CURVE_LABEL_X = 606;
	public static final int CURVE_X = 645;
	public static final int CURVE_Y = 460;
	public static final int CURVE_W = 235;
	public static final int CURVE_H = 150;

	public static final int SAMPLES = 90;
	public static final double LEARNING_RATE = 0.4;
	public static final double DECAY_STEPS = 3000;
	public static final double WEIGHT_INIT = 0.5;
	public static final int STEPS_PER_FRAME = 40;

	public static final double LOSS_TARGET = 0.02;
	public static final int HOLD_FRAMES = 70;
	public static final int MAX_STEPS = 20000;
	public static final int PAUSE_FRAMES = 110;

	public static final double A_RANGE = 0.8;
	public static final double B_RANGE = 0.4;
	public static final double NOISE_MIN = 0.06;
	public static final double NOISE_MAX = 0.20;

	public static final Color COLOR_BG = new Color(10, 14, 20);
	public static final Color COLOR_TEXT = new Color(150, 170, 195);
	public static final Color COLOR_TITLE = new Color(255, 200, 60);
	public static final Color COLOR_BORDER = new Color(90, 110, 140);
	public static final Color COLOR_POINT = new Color(90, 180, 255);
	public static final Color COLOR_BAD = new Color(255, 60, 60);
	public static final Color COLOR_LINE = new Color(255, 170, 60);
	public static final Color COLOR_TRUE_LINE = new Color(100, 110, 120);
	public static final Color COLOR_CURVE = new Color(120, 235, 180);
	public static final Color COLOR_OK = new Color(140, 235, 150);
	public static final Color COLOR_GRID = new Color(45, 55, 70);

	public static void main(String[] args) {
		AnimNeuralRegression main = new AnimNeuralRegression();
		main.displayInWindows();
		main.start();
	}

	protected void initSettings(Settings s) {
		s.setTitle("Reseau de neurones - regression lineaire par descente de gradient");
		s.setWidth(WIDTH);
		s.setHeight(HEIGHT);
		s.setSleep(SLEEP);
		s.setBackground(COLOR_BG);
	}

	/*
	 * DATA
	 */

	private double a;
	private double b;

	private double aTrue;
	private double bTrue;
	private double noise;

	private double[] sampleX;
	private double[] sampleY;
	private boolean[] sampleBad;

	private int step;
	private double loss;
	private double lossScale;
	private int hold;
	private int pause;

	private double[] history;
	private int historySize;
	private int historyEvery;
	private int historyTick;

	protected void initialize1() {
		sampleX = new double[SAMPLES];
		sampleY = new double[SAMPLES];
		sampleBad = new boolean[SAMPLES];

		history = new double[CURVE_W];

		resetRun();

		addDraw(new ScatterPlot());
		addDraw(new RegressionLine());
		addDraw(new Curve());
		addDraw(new Hud());
	}

	protected void turn() {
		Keyboard k = keyboard();
		if(k.in().F1()) { restart(); return; }
		if(k.in().F2()) { exit(); return; }

		if(done()) {
			pause++;
			if(pause<PAUSE_FRAMES) return;
			resetRun();
			return;
		}

		for(int i=0;i<STEPS_PER_FRAME;i++) learn(UtilRandom.randomInt(SAMPLES));
		step += STEPS_PER_FRAME;

		evaluate();
		pushHistory();

		if(loss<=LOSS_TARGET) hold++;
		else hold = 0;
	}

	/*
	 * RUN
	 */

	private void resetRun() {
		aTrue = UtilRandom.randomDouble(-A_RANGE, A_RANGE);
		bTrue = UtilRandom.randomDouble(-B_RANGE, B_RANGE);
		noise = UtilRandom.randomDouble(NOISE_MIN, NOISE_MAX);

		a = UtilRandom.randomDouble(-WEIGHT_INIT, WEIGHT_INIT);
		b = UtilRandom.randomDouble(-WEIGHT_INIT, WEIGHT_INIT);

		for(int i=0;i<SAMPLES;i++) {
			sampleX[i] = UtilRandom.randomDouble(-1.0, 1.0);
			sampleY[i] = aTrue*sampleX[i]+bTrue+noise*UtilRandom.randomDouble(-1.0, 1.0);
		}

		step = 0;
		hold = 0;
		pause = 0;
		historySize = 0;
		historyEvery = 1;
		historyTick = 0;

		evaluate();
		lossScale = Math.max(loss, LOSS_TARGET*2);
		pushHistory();
	}

	private boolean done() {
		return hold>=HOLD_FRAMES || step>=MAX_STEPS;
	}

	/*
	 * MODEL
	 */

	private double rate() {
		return LEARNING_RATE/(1+step/DECAY_STEPS);
	}

	private void learn(int index) {
		double x = sampleX[index];
		double y = sampleY[index];
		double rate = rate();
		double error = (a*x+b)-y;
		a -= rate*error*x;
		b -= rate*error;
	}

	private void evaluate() {
		double sum = 0;
		for(int i=0;i<SAMPLES;i++) {
			double residual = (a*sampleX[i]+b)-sampleY[i];
			sum += residual*residual;
			sampleBad[i] = Math.abs(residual)>2.5*noise;
		}
		loss = sum/SAMPLES;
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

		history[historySize] = loss;
		historySize++;
	}

	/*
	 * GEOMETRY
	 */

	private static double screenX(double worldX) {
		return PLOT_X+(worldX+1)*0.5*PLOT_SIZE;
	}

	private static double screenY(double worldY) {
		double clamped = Math.max(-Y_RANGE, Math.min(Y_RANGE, worldY));
		return PLOT_Y+(Y_RANGE-clamped)*0.5*PLOT_SIZE/Y_RANGE;
	}

	private double curveY(double value) {
		double ratio = Math.max(0, Math.min(1, value/lossScale));
		return CURVE_Y+CURVE_H*ratio;
	}

	private static String format3(double value) {
		return String.format(Locale.US, "%.3f", value);
	}

	/*
	 * SCATTER PLOT DRAWING
	 */

	private class ScatterPlot extends Drawing1 {

		protected void draw() {
			fillRect(COLOR_BG, p(PLOT_X, PLOT_Y), PLOT_SIZE, PLOT_SIZE);
			drawRect(COLOR_BORDER, p(PLOT_X, PLOT_Y), PLOT_SIZE, PLOT_SIZE);

			for(int i=0;i<SAMPLES;i++) {
				double sx = screenX(sampleX[i]);
				double sy = screenY(sampleY[i]);
				fillRoundC(COLOR_POINT, p(sx, sy), 4);
				if(sampleBad[i]) {
					drawRoundC(COLOR_BAD, p(sx, sy), 6);
					drawRoundC(COLOR_BAD, p(sx, sy), 7);
				}
			}
		}
	}

	/*
	 * REGRESSION LINE DRAWING
	 */

	private class RegressionLine extends Drawing1 {

		protected void draw() {
			double yTrueLeft = aTrue*-1+bTrue;
			double yTrueRight = aTrue*1+bTrue;
			drawLine(COLOR_TRUE_LINE,
					p(screenX(-1), screenY(yTrueLeft)),
					p(screenX(1), screenY(yTrueRight)));

			double yLeft = a*-1+b;
			double yRight = a*1+b;
			drawLine(COLOR_LINE,
					p(screenX(-1), screenY(yLeft)),
					p(screenX(1), screenY(yRight)));
		}
	}

	/*
	 * CURVE DRAWING
	 */

	private class Curve extends Drawing1 {

		protected void draw() {
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, CURVE_Y-12), "erreur quadratique au fil des iterations");
			fillRect(COLOR_BG, p(CURVE_X, CURVE_Y), CURVE_W, CURVE_H);
			drawRect(COLOR_BORDER, p(CURVE_X, CURVE_Y), CURVE_W, CURVE_H);

			for(int i=1;i<5;i++) {
				double y = CURVE_Y+CURVE_H*i/5.0;
				drawLine(COLOR_GRID, p(CURVE_X+1, y), p(CURVE_X+CURVE_W-1, y));
			}

			double targetY = curveY(LOSS_TARGET);
			drawLine(COLOR_OK, p(CURVE_X+1, targetY), p(CURVE_X+CURVE_W-1, targetY));

			for(int i=1;i<historySize;i++) {
				drawLine(COLOR_CURVE,
						p(CURVE_X+i-1, curveY(history[i-1])),
						p(CURVE_X+i, curveY(history[i])));
			}

			drawString(COLOR_TEXT, fontPlain(11), p(CURVE_LABEL_X, CURVE_Y+CURVE_H+4), "0");
			drawString(COLOR_TEXT, fontPlain(11), p(CURVE_LABEL_X, CURVE_Y+5), format3(lossScale));
			drawString(COLOR_OK, fontPlain(11), p(CURVE_LABEL_X, targetY+4), format3(LOSS_TARGET));
		}
	}

	/*
	 * HUD
	 */

	private class Hud extends Drawing1 {

		protected void draw() {
			drawString(COLOR_TITLE, fontBold(15), p(16, 28), "RESEAU DE NEURONES - REGRESSION LINEAIRE PAR DESCENTE DE GRADIENT");
			drawString(COLOR_TEXT, fontPlain(13), p(16, 50),
					"un seul neurone lineaire (y = a.x + b), ajuste par descente de gradient sur l'erreur quadratique");
			drawString(COLOR_TEXT, fontPlain(13), p(16, 70),
					"pas d'apprentissage "+format3(rate())+"   bruit du nuage "+format3(noise));

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 140), "ETAT");
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 168), "iterations   "+Math.min(step, MAX_STEPS)+" / "+MAX_STEPS);
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 190), "points       "+SAMPLES);
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 212), "erreur (MSE) "+format3(loss));
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 234), "a appris     "+format3(a)+"  (cible "+format3(aTrue)+")");
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 256), "b appris     "+format3(b)+"  (cible "+format3(bTrue)+")");
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 278), "palier       "+Math.min(hold, HOLD_FRAMES)+" / "+HOLD_FRAMES);

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 320), "LEGENDE");
			fillRoundC(COLOR_POINT, p(PANEL_X+8, 342), 4);
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X+24, 346), "point d'entrainement");
			drawRoundC(COLOR_BAD, p(PANEL_X+8, 364), 6);
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X+24, 368), "residu important");
			drawLine(COLOR_LINE, p(PANEL_X+2, 386), p(PANEL_X+14, 386));
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X+24, 390), "droite apprise");
			drawLine(COLOR_TRUE_LINE, p(PANEL_X+2, 408), p(PANEL_X+14, 408));
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X+24, 412), "droite cachee (verite)");

			if(hold>=HOLD_FRAMES) {
				drawString(COLOR_OK, fontBold(13), p(16, 92), "droite apprise et stabilisee - nouveau nuage dans un instant");
			} else if(step>=MAX_STEPS) {
				drawString(COLOR_TITLE, fontBold(13), p(16, 92), "limite d'iterations atteinte - nouveau nuage dans un instant");
			}

			drawString(COLOR_TEXT, fontPlain(11), p(16, HEIGHT-16), "F1 relancer   F2 quitter");
		}
	}
}
