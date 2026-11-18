package gus.game5.main.anim1;

import java.util.Locale;

import java.awt.Color;

import gus.game5.core.drawing.Drawing1;
import gus.game5.core.game.Game1;
import gus.game5.core.game.Settings;
import gus.game5.core.keyboard.Keyboard;
import gus.game5.core.util.UtilRandom;

public class AnimNeuralAutoencoder extends Game1 {

	public static final long SLEEP = 30;
	public static final int WIDTH = 900;
	public static final int HEIGHT = 700;

	public static final int GRID = 8;
	public static final int CELL = 30;
	public static final int INPUT_X = 40;
	public static final int INPUT_Y = 160;
	public static final int RECON_X = 360;
	public static final int RECON_Y = 160;

	public static final int PANEL_X = 605;
	public static final int PANEL_W = 275;

	public static final int CURVE_LABEL_X = 606;
	public static final int CURVE_X = 645;
	public static final int CURVE_Y = 460;
	public static final int CURVE_W = 235;
	public static final int CURVE_H = 150;

	public static final int SHAPE_COUNT = 5;
	public static final int BOTTLENECK = 10;
	public static final double LEARNING_RATE = 1.2;
	public static final double DECAY_STEPS = 6000;
	public static final double WEIGHT_INIT1 = 0.5/Math.sqrt(GRID*GRID);
	public static final double WEIGHT_INIT2 = 0.5/Math.sqrt(BOTTLENECK);
	public static final int STEPS_PER_FRAME = 40;
	public static final int DISPLAY_CYCLE_FRAMES = 70;

	public static final double LOSS_TARGET = 0.035;
	public static final int HOLD_FRAMES = 70;
	public static final int MAX_STEPS = 30000;
	public static final int PAUSE_FRAMES = 110;

	public static final Color COLOR_BG = new Color(10, 14, 20);
	public static final Color COLOR_TEXT = new Color(150, 170, 195);
	public static final Color COLOR_TITLE = new Color(255, 200, 60);
	public static final Color COLOR_BORDER = new Color(90, 110, 140);
	public static final Color COLOR_OK = new Color(140, 235, 150);
	public static final Color COLOR_CURVE = new Color(120, 235, 180);
	public static final Color COLOR_GRID = new Color(45, 55, 70);

	public static final int CELL_OFF_RGB = new Color(24, 30, 40).getRGB();
	public static final int CELL_ON_RGB = new Color(255, 200, 60).getRGB();

	public static void main(String[] args) {
		AnimNeuralAutoencoder main = new AnimNeuralAutoencoder();
		main.displayInWindows();
		main.start();
	}

	protected void initSettings(Settings s) {
		s.setTitle("Reseau de neurones - auto-encodeur (compression / reconstruction)");
		s.setWidth(WIDTH);
		s.setHeight(HEIGHT);
		s.setSleep(SLEEP);
		s.setBackground(COLOR_BG);
	}

	/*
	 * DATA
	 */

	public static final int DIM = GRID*GRID;

	private double[][] weight1;
	private double[] bias1;
	private double[][] weight2;
	private double[] bias2;
	private double[] hidden;
	private double[] output;

	private double[][] trainX;

	private int step;
	private double loss;
	private double lossScale;
	private int hold;
	private int pause;

	private int displayShape;
	private int displayTick;

	private double[] history;
	private int historySize;
	private int historyEvery;
	private int historyTick;

	protected void initialize1() {
		weight1 = new double[BOTTLENECK][DIM];
		bias1 = new double[BOTTLENECK];
		weight2 = new double[DIM][BOTTLENECK];
		bias2 = new double[DIM];
		hidden = new double[BOTTLENECK];
		output = new double[DIM];

		trainX = new double[SHAPE_COUNT][DIM];
		for(int s=0;s<SHAPE_COUNT;s++) buildShape(s, trainX[s]);

		history = new double[CURVE_W];

		resetRun();

		addDraw(new InputGrid());
		addDraw(new ReconGrid());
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
			displayShape = (displayShape+1)%SHAPE_COUNT;
		}

		if(done()) {
			pause++;
			if(pause<PAUSE_FRAMES) return;
			resetRun();
			return;
		}

		for(int i=0;i<STEPS_PER_FRAME;i++) learnBatch();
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
		for(int k=0;k<BOTTLENECK;k++) {
			for(int i=0;i<DIM;i++) weight1[k][i] = UtilRandom.randomDouble(-WEIGHT_INIT1, WEIGHT_INIT1);
			bias1[k] = 0;
		}
		for(int i=0;i<DIM;i++) {
			for(int k=0;k<BOTTLENECK;k++) weight2[i][k] = UtilRandom.randomDouble(-WEIGHT_INIT2, WEIGHT_INIT2);
			bias2[i] = 0;
		}

		step = 0;
		hold = 0;
		pause = 0;
		displayShape = 0;
		displayTick = 0;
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
	 * SHAPES
	 */

	private void buildShape(int shape, double[] x) {
		double c = (GRID-1)/2.0;
		for(int j=0;j<GRID;j++) {
			for(int i=0;i<GRID;i++) {
				boolean filled = shapePixel(shape, i, j, c);
				x[j*GRID+i] = filled ? 1.0 : 0.0;
			}
		}
	}

	private boolean shapePixel(int shape, int i, int j, double c) {
		if(shape==0) {
			double dx = i-c;
			double dy = j-c;
			return Math.sqrt(dx*dx+dy*dy)<=GRID*0.35;
		}
		if(shape==1) {
			return i==1 || i==GRID-2 || j==1 || j==GRID-2;
		}
		if(shape==2) {
			return Math.abs(i-c)<=0.9 || Math.abs(j-c)<=0.9;
		}
		if(shape==3) {
			return Math.abs(i-j)<=0.9 || Math.abs(i-(GRID-1-j))<=0.9;
		}
		return j>=i;
	}

	private String shapeName(int shape) {
		if(shape==0) return "cercle";
		if(shape==1) return "carre (cadre)";
		if(shape==2) return "croix (plus)";
		if(shape==3) return "croix (X)";
		return "triangle";
	}

	/*
	 * NETWORK
	 */

	private void forward(double[] x) {
		for(int k=0;k<BOTTLENECK;k++) {
			double sum = bias1[k];
			for(int i=0;i<DIM;i++) sum += weight1[k][i]*x[i];
			hidden[k] = Math.tanh(sum);
		}
		for(int i=0;i<DIM;i++) {
			double sum = bias2[i];
			for(int k=0;k<BOTTLENECK;k++) sum += weight2[i][k]*hidden[k];
			output[i] = 1/(1+Math.exp(-sum));
		}
	}

	private double rate() {
		return LEARNING_RATE/(1+step/DECAY_STEPS);
	}

	private void learnBatch() {
		double rate = rate();

		double[][] gradW1 = new double[BOTTLENECK][DIM];
		double[] gradB1 = new double[BOTTLENECK];
		double[][] gradW2 = new double[DIM][BOTTLENECK];
		double[] gradB2 = new double[DIM];

		for(int s=0;s<SHAPE_COUNT;s++) {
			double[] x = trainX[s];
			forward(x);

			double[] deltaOut = new double[DIM];
			for(int i=0;i<DIM;i++) {
				double error = output[i]-x[i];
				deltaOut[i] = error*output[i]*(1-output[i]);
			}

			double[] deltaHidden = new double[BOTTLENECK];
			for(int k=0;k<BOTTLENECK;k++) {
				double sum = 0;
				for(int i=0;i<DIM;i++) sum += deltaOut[i]*weight2[i][k];
				deltaHidden[k] = sum*(1-hidden[k]*hidden[k]);
			}

			for(int i=0;i<DIM;i++) {
				for(int k=0;k<BOTTLENECK;k++) gradW2[i][k] += deltaOut[i]*hidden[k];
				gradB2[i] += deltaOut[i];
			}
			for(int k=0;k<BOTTLENECK;k++) {
				for(int i=0;i<DIM;i++) gradW1[k][i] += deltaHidden[k]*x[i];
				gradB1[k] += deltaHidden[k];
			}
		}

		for(int i=0;i<DIM;i++) {
			for(int k=0;k<BOTTLENECK;k++) weight2[i][k] -= rate*gradW2[i][k]/SHAPE_COUNT;
			bias2[i] -= rate*gradB2[i]/SHAPE_COUNT;
		}
		for(int k=0;k<BOTTLENECK;k++) {
			for(int i=0;i<DIM;i++) weight1[k][i] -= rate*gradW1[k][i]/SHAPE_COUNT;
			bias1[k] -= rate*gradB1[k]/SHAPE_COUNT;
		}
	}

	private void evaluate() {
		double sum = 0;
		for(int s=0;s<SHAPE_COUNT;s++) {
			forward(trainX[s]);
			for(int i=0;i<DIM;i++) {
				double error = output[i]-trainX[s][i];
				sum += error*error;
			}
		}
		loss = sum/(SHAPE_COUNT*DIM);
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

	private double curveY(double value) {
		double ratio = Math.max(0, Math.min(1, value/lossScale));
		return CURVE_Y+CURVE_H*ratio;
	}

	private static String format3(double value) {
		return String.format(Locale.US, "%.3f", value);
	}

	/*
	 * INPUT GRID DRAWING
	 */

	private class InputGrid extends Drawing1 {

		protected void draw() {
			drawString(COLOR_TEXT, fontPlain(12), p(INPUT_X, INPUT_Y-10), "entree (forme de reference)");
			double[] x = trainX[displayShape];
			for(int j=0;j<GRID;j++) {
				for(int i=0;i<GRID;i++) {
					fillRect(blend(x[j*GRID+i]), p(INPUT_X+i*CELL, INPUT_Y+j*CELL), CELL-2, CELL-2);
				}
			}
			drawRect(COLOR_BORDER, p(INPUT_X-2, INPUT_Y-2), GRID*CELL, GRID*CELL);
		}
	}

	/*
	 * RECON GRID DRAWING
	 */

	private class ReconGrid extends Drawing1 {

		protected void draw() {
			drawString(COLOR_TEXT, fontPlain(12), p(RECON_X, RECON_Y-10), "reconstruction par le reseau");
			forward(trainX[displayShape]);
			for(int j=0;j<GRID;j++) {
				for(int i=0;i<GRID;i++) {
					fillRect(blend(output[j*GRID+i]), p(RECON_X+i*CELL, RECON_Y+j*CELL), CELL-2, CELL-2);
				}
			}
			drawRect(COLOR_BORDER, p(RECON_X-2, RECON_Y-2), GRID*CELL, GRID*CELL);
		}
	}

	/*
	 * CURVE DRAWING
	 */

	private class Curve extends Drawing1 {

		protected void draw() {
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, CURVE_Y-12), "erreur de reconstruction au fil des iterations");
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
			drawString(COLOR_TITLE, fontBold(15), p(16, 28), "RESEAU DE NEURONES - AUTO-ENCODEUR");
			drawString(COLOR_TEXT, fontPlain(13), p(16, 50),
					"grille "+GRID+"x"+GRID+" ("+DIM+" entrees) -> "+BOTTLENECK+" (goulot, tanh) -> "+DIM+" (sigmoide), retropropagation non supervisee");
			drawString(COLOR_TEXT, fontPlain(13), p(16, 70),
					"forme affichee : "+shapeName(displayShape)+"   pas d'apprentissage "+format3(rate()));

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 140), "ETAT");
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 168), "iterations   "+Math.min(step, MAX_STEPS)+" / "+MAX_STEPS);
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 190), "formes       "+SHAPE_COUNT);
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 212), "erreur (MSE) "+format3(loss));
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 234), "palier       "+Math.min(hold, HOLD_FRAMES)+" / "+HOLD_FRAMES);

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 280), "LEGENDE");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 302), "pixel sombre : valeur 0");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 322), "pixel clair  : valeur 1");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 342), "la reconstruction doit se");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 360), "rapprocher visiblement de");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 378), "l'entree au fil de l'apprentissage");

			if(hold>=HOLD_FRAMES) {
				drawString(COLOR_OK, fontBold(13), p(16, 92), "reconstruction apprise et stabilisee - nouvel apprentissage dans un instant");
			} else if(step>=MAX_STEPS) {
				drawString(COLOR_TITLE, fontBold(13), p(16, 92), "limite d'iterations atteinte - nouvel apprentissage dans un instant");
			}

			drawString(COLOR_TEXT, fontPlain(11), p(16, HEIGHT-16), "F1 relancer   F2 quitter");
		}
	}
}
