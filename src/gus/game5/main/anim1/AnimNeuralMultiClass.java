package gus.game5.main.anim1;

import java.util.Locale;

import java.awt.Color;
import java.awt.image.BufferedImage;

import gus.game5.core.drawing.Drawing1;
import gus.game5.core.game.Game1;
import gus.game5.core.game.Settings;
import gus.game5.core.keyboard.Keyboard;
import gus.game5.core.util.UtilRandom;

public class AnimNeuralMultiClass extends Game1 {

	public static final long SLEEP = 30;
	public static final int WIDTH = 900;
	public static final int HEIGHT = 700;

	public static final int PLOT_X = 20;
	public static final int PLOT_Y = 110;
	public static final int PLOT_SIZE = 560;

	public static final int PANEL_X = 605;
	public static final int PANEL_W = 275;

	public static final int CURVE_LABEL_X = 606;
	public static final int CURVE_X = 645;
	public static final int CURVE_Y = 460;
	public static final int CURVE_W = 235;
	public static final int CURVE_H = 150;
	public static final double CURVE_MIN = 0.0;

	public static final int MAP_GRID = 120;

	public static final int CLASS_COUNT = 4;
	public static final int HIDDEN = 14;
	public static final int SAMPLES = 320;
	public static final double LEARNING_RATE = 0.3;
	public static final double DECAY_STEPS = 10000;
	public static final double WEIGHT_INIT = 1.0;
	public static final int STEPS_PER_FRAME = 60;

	public static final double ACCURACY_TARGET = 0.9;
	public static final int HOLD_FRAMES = 70;
	public static final int MAX_STEPS = 100000;
	public static final int PAUSE_FRAMES = 110;

	public static final Color COLOR_BG = new Color(10, 14, 20);
	public static final Color COLOR_TEXT = new Color(150, 170, 195);
	public static final Color COLOR_TITLE = new Color(255, 200, 60);
	public static final Color COLOR_BORDER = new Color(90, 110, 140);
	public static final Color COLOR_WRONG = new Color(255, 60, 60);
	public static final Color COLOR_OK = new Color(140, 235, 150);
	public static final Color COLOR_CURVE = new Color(120, 235, 180);
	public static final Color COLOR_GRID = new Color(45, 55, 70);
	public static final Color COLOR_BOUNDARY = new Color(228, 232, 238);
	public static final Color COLOR_EDGE = new Color(12, 16, 22, 210);

	public static final Color[] CLASS_COLOR = new Color[] {
			new Color(90, 180, 255),
			new Color(255, 170, 60),
			new Color(140, 235, 150),
			new Color(225, 120, 200)
	};

	public static void main(String[] args) {
		AnimNeuralMultiClass main = new AnimNeuralMultiClass();
		main.displayInWindows();
		main.start();
	}

	protected void initSettings(Settings s) {
		s.setTitle("Reseau de neurones - classification multi-classes");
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

	private double[] sampleX;
	private double[] sampleY;
	private int[] sampleLabel;
	private boolean[] sampleWrong;

	private double patternPhase;
	private double patternWarp;

	private int step;
	private double accuracy;
	private int hold;
	private int pause;

	private BufferedImage image;
	private int[] pixels;
	private int[] mapClass;

	private double[] history;
	private int historySize;
	private int historyEvery;
	private int historyTick;

	protected void initialize1() {
		weight1 = new double[HIDDEN][2];
		bias1 = new double[HIDDEN];
		weight2 = new double[CLASS_COUNT][HIDDEN];
		bias2 = new double[CLASS_COUNT];
		hidden = new double[HIDDEN];
		rawOut = new double[CLASS_COUNT];
		prob = new double[CLASS_COUNT];

		sampleX = new double[SAMPLES];
		sampleY = new double[SAMPLES];
		sampleLabel = new int[SAMPLES];
		sampleWrong = new boolean[SAMPLES];

		image = new BufferedImage(MAP_GRID, MAP_GRID, BufferedImage.TYPE_INT_RGB);
		pixels = new int[MAP_GRID*MAP_GRID];
		mapClass = new int[MAP_GRID*MAP_GRID];

		history = new double[CURVE_W];

		resetRun();

		addDraw(new DecisionMap());
		addDraw(new Samples());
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
		buildMap();

		if(accuracy>=ACCURACY_TARGET) hold++;
		else hold = 0;
	}

	/*
	 * RUN
	 */

	private void resetRun() {
		patternPhase = UtilRandom.randomDouble(0.0, 2*Math.PI);
		patternWarp = UtilRandom.randomDouble(2.5, 4.5);

		for(int j=0;j<HIDDEN;j++) {
			weight1[j][0] = UtilRandom.randomDouble(-WEIGHT_INIT, WEIGHT_INIT);
			weight1[j][1] = UtilRandom.randomDouble(-WEIGHT_INIT, WEIGHT_INIT);
			bias1[j] = UtilRandom.randomDouble(-WEIGHT_INIT, WEIGHT_INIT);
			for(int c=0;c<CLASS_COUNT;c++) weight2[c][j] = UtilRandom.randomDouble(-WEIGHT_INIT, WEIGHT_INIT);
		}
		for(int c=0;c<CLASS_COUNT;c++) bias2[c] = UtilRandom.randomDouble(-WEIGHT_INIT, WEIGHT_INIT);

		for(int i=0;i<SAMPLES;i++) {
			sampleX[i] = UtilRandom.randomDouble(-1.0, 1.0);
			sampleY[i] = UtilRandom.randomDouble(-1.0, 1.0);
			sampleLabel[i] = label(sampleX[i], sampleY[i]);
			sampleWrong[i] = false;
		}

		step = 0;
		hold = 0;
		pause = 0;
		historySize = 0;
		historyEvery = 1;
		historyTick = 0;

		evaluate();
		pushHistory();
		buildMap();
	}

	private boolean done() {
		return hold>=HOLD_FRAMES || step>=MAX_STEPS;
	}

	/*
	 * PATTERN
	 */

	private int label(double x, double y) {
		double r = Math.sqrt(x*x+y*y);
		double theta = Math.atan2(y, x);
		double angle01 = (theta+patternPhase)/(2*Math.PI)+0.5;
		double warped = angle01+0.18*Math.sin(r*patternWarp+patternPhase);
		int slice = (int) Math.floor(warped*CLASS_COUNT);
		slice %= CLASS_COUNT;
		if(slice<0) slice += CLASS_COUNT;
		return slice;
	}

	/*
	 * NETWORK
	 */

	private void forward(double x, double y) {
		for(int j=0;j<HIDDEN;j++) {
			hidden[j] = Math.tanh(weight1[j][0]*x+weight1[j][1]*y+bias1[j]);
		}
		double max = -Double.MAX_VALUE;
		for(int c=0;c<CLASS_COUNT;c++) {
			double sum = bias2[c];
			for(int j=0;j<HIDDEN;j++) sum += weight2[c][j]*hidden[j];
			rawOut[c] = sum;
			if(sum>max) max = sum;
		}
		double total = 0;
		for(int c=0;c<CLASS_COUNT;c++) {
			prob[c] = Math.exp(rawOut[c]-max);
			total += prob[c];
		}
		for(int c=0;c<CLASS_COUNT;c++) prob[c] /= total;
	}

	private int argmax() {
		int best = 0;
		for(int c=1;c<CLASS_COUNT;c++) if(rawOut[c]>rawOut[best]) best = c;
		return best;
	}

	private double rate() {
		return LEARNING_RATE/(1+step/DECAY_STEPS);
	}

	private void learn(int index) {
		double x = sampleX[index];
		double y = sampleY[index];
		double rate = rate();
		forward(x, y);

		double[] dRaw = new double[CLASS_COUNT];
		for(int c=0;c<CLASS_COUNT;c++) dRaw[c] = prob[c]-(c==sampleLabel[index] ? 1 : 0);

		double[] dHidden = new double[HIDDEN];
		for(int j=0;j<HIDDEN;j++) {
			double sum = 0;
			for(int c=0;c<CLASS_COUNT;c++) sum += dRaw[c]*weight2[c][j];
			dHidden[j] = sum*(1-hidden[j]*hidden[j]);
		}

		for(int c=0;c<CLASS_COUNT;c++) {
			for(int j=0;j<HIDDEN;j++) weight2[c][j] -= rate*dRaw[c]*hidden[j];
			bias2[c] -= rate*dRaw[c];
		}
		for(int j=0;j<HIDDEN;j++) {
			weight1[j][0] -= rate*dHidden[j]*x;
			weight1[j][1] -= rate*dHidden[j]*y;
			bias1[j] -= rate*dHidden[j];
		}
	}

	private void evaluate() {
		int good = 0;
		for(int i=0;i<SAMPLES;i++) {
			forward(sampleX[i], sampleY[i]);
			int predicted = argmax();
			sampleWrong[i] = predicted!=sampleLabel[i];
			if(!sampleWrong[i]) good++;
		}
		accuracy = (double)good/SAMPLES;
	}

	/*
	 * MAP
	 */

	private void buildMap() {
		for(int j=0;j<MAP_GRID;j++) {
			double wy = 1-(j+0.5)*2.0/MAP_GRID;
			for(int i=0;i<MAP_GRID;i++) {
				double wx = -1+(i+0.5)*2.0/MAP_GRID;
				forward(wx, wy);
				mapClass[j*MAP_GRID+i] = argmax();
			}
		}

		for(int j=0;j<MAP_GRID;j++) {
			for(int i=0;i<MAP_GRID;i++) {
				int index = j*MAP_GRID+i;
				pixels[index] = boundary(i, j) ? COLOR_BOUNDARY.getRGB() : shade(CLASS_COLOR[mapClass[index]].getRGB());
			}
		}

		image.setRGB(0, 0, MAP_GRID, MAP_GRID, pixels, 0, MAP_GRID);
	}

	private boolean boundary(int i, int j) {
		int side = mapClass[j*MAP_GRID+i];
		if(i+1<MAP_GRID && mapClass[j*MAP_GRID+i+1]!=side) return true;
		if(j+1<MAP_GRID && mapClass[(j+1)*MAP_GRID+i]!=side) return true;
		return false;
	}

	private static int shade(int rgb) {
		int r = (int)(((rgb>>16)&0xFF)*0.55);
		int g = (int)(((rgb>>8)&0xFF)*0.55);
		int b = (int)((rgb&0xFF)*0.55);
		return (r<<16)|(g<<8)|b;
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
	 * GEOMETRY
	 */

	private static double screenX(double worldX) {
		return PLOT_X+(worldX+1)*0.5*PLOT_SIZE;
	}

	private static double screenY(double worldY) {
		return PLOT_Y+(1-worldY)*0.5*PLOT_SIZE;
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
	 * DECISION MAP DRAWING
	 */

	private class DecisionMap extends Drawing1 {

		protected void draw() {
			paintImage(p(PLOT_X, PLOT_Y), PLOT_SIZE, PLOT_SIZE, image);
			drawRect(COLOR_BORDER, p(PLOT_X, PLOT_Y), PLOT_SIZE, PLOT_SIZE);
		}
	}

	/*
	 * SAMPLES DRAWING
	 */

	private class Samples extends Drawing1 {

		protected void draw() {
			for(int i=0;i<SAMPLES;i++) {
				double sx = screenX(sampleX[i]);
				double sy = screenY(sampleY[i]);
				fillRoundC(CLASS_COLOR[sampleLabel[i]], p(sx, sy), 4);
				if(sampleWrong[i]) {
					drawRoundC(COLOR_WRONG, p(sx, sy), 6);
					drawRoundC(COLOR_WRONG, p(sx, sy), 7);
				} else {
					drawRoundC(COLOR_EDGE, p(sx, sy), 4);
				}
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
			drawString(COLOR_TITLE, fontBold(15), p(16, 28), "RESEAU DE NEURONES - CLASSIFICATION MULTI-CLASSES");
			drawString(COLOR_TEXT, fontPlain(13), p(16, 50),
					"perceptron multicouche 2 - "+HIDDEN+" (tanh) - "+CLASS_COUNT+" (softmax), retropropagation, pas d'apprentissage "+String.format(Locale.US, "%.4f", rate()));
			drawString(COLOR_TEXT, fontPlain(13), p(16, 70),
					CLASS_COUNT+" regions en quartiers non lineairement separables (frontieres courbes, pas de simples droites)");

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 140), "ETAT");
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 168), "iterations   "+Math.min(step, MAX_STEPS)+" / "+MAX_STEPS);
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 190), "exemples     "+SAMPLES);
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 212), "precision    "+percent(accuracy));
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 234), "mal classes  "+wrongCount()+" / "+SAMPLES);
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 256), "palier       "+Math.min(hold, HOLD_FRAMES)+" / "+HOLD_FRAMES);

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 300), "LEGENDE");
			for(int c=0;c<CLASS_COUNT;c++) {
				fillRoundC(CLASS_COLOR[c], p(PANEL_X+8, 322+c*20), 4);
				drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X+24, 326+c*20), "classe "+c);
			}
			int legendY = 322+CLASS_COUNT*20+4;
			drawRoundC(COLOR_WRONG, p(PANEL_X+8, legendY), 6);
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X+24, legendY+4), "point mal classe actuellement");
			drawLine(COLOR_BOUNDARY, p(PANEL_X+2, legendY+22), p(PANEL_X+14, legendY+22));
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X+24, legendY+26), "frontiere entre regions");

			if(hold>=HOLD_FRAMES) {
				drawString(COLOR_OK, fontBold(13), p(16, 92), "regions apprises et stabilisees - nouveau motif dans un instant");
			} else if(step>=MAX_STEPS) {
				drawString(COLOR_TITLE, fontBold(13), p(16, 92), "limite d'iterations atteinte - nouveau motif dans un instant");
			}

			drawString(COLOR_TEXT, fontPlain(11), p(16, HEIGHT-16), "F1 relancer   F2 quitter");
		}
	}

	private int wrongCount() {
		int count = 0;
		for(int i=0;i<SAMPLES;i++) if(sampleWrong[i]) count++;
		return count;
	}
}
