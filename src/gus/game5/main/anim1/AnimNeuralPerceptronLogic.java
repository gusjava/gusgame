package gus.game5.main.anim1;

import java.awt.Color;
import java.util.Locale;

import gus.game5.core.drawing.Drawing1;
import gus.game5.core.game.Game1;
import gus.game5.core.game.Settings;
import gus.game5.core.keyboard.Keyboard;
import gus.game5.core.util.UtilRandom;

public class AnimNeuralPerceptronLogic extends Game1 {

	public static final long SLEEP = 30;
	public static final int WIDTH = 800;
	public static final int HEIGHT = 600;

	public static final int PLOT_X = 50;
	public static final int PLOT_Y = 110;
	public static final int PLOT_SIZE = 440;

	public static final int PANEL_X = 540;

	public static final double WORLD_MIN = -0.55;
	public static final double WORLD_MAX = 1.55;
	public static final double WORLD_RANGE = WORLD_MAX-WORLD_MIN;

	public static final double LEARNING_RATE = 0.5;
	public static final double WEIGHT_INIT = 1.0;
	public static final int UPDATES_PER_FRAME = 8;
	public static final int MAX_STEPS = 1600;
	public static final int HOLD_FRAMES = 60;
	public static final int PAUSE_FRAMES = 90;

	public static final double ARROW_LEN = 80;

	public static final int GATE_AND = 0;
	public static final int GATE_OR = 1;
	public static final int GATE_NAND = 2;
	public static final int GATE_NOR = 3;
	public static final int GATE_XOR = 4;
	public static final int GATE_COUNT = 5;

	public static final double[] POINT_X = {0,0,1,1};
	public static final double[] POINT_Y = {0,1,0,1};

	public static final Color COLOR_BG = new Color(10, 14, 20);
	public static final Color COLOR_TEXT = new Color(150, 170, 195);
	public static final Color COLOR_TITLE = new Color(255, 200, 60);
	public static final Color COLOR_BORDER = new Color(90, 110, 140);
	public static final Color COLOR_CLASS_0 = new Color(90, 180, 255);
	public static final Color COLOR_CLASS_1 = new Color(255, 170, 60);
	public static final Color COLOR_EDGE = new Color(12, 16, 22, 210);
	public static final Color COLOR_WRONG = new Color(255, 60, 60);
	public static final Color COLOR_OK = new Color(140, 235, 150);
	public static final Color COLOR_GRID = new Color(45, 55, 70);
	public static final Color COLOR_PLOT_BG = new Color(16, 20, 28);
	public static final Color COLOR_LINE = new Color(228, 232, 238);
	public static final Color COLOR_VECTOR = new Color(255, 120, 210);

	public static void main(String[] args) {
		AnimNeuralPerceptronLogic main = new AnimNeuralPerceptronLogic();
		main.displayInWindows();
		main.start();
	}

	protected void initSettings(Settings s) {
		s.setTitle("Perceptron simple - apprentissage d'une porte logique");
		s.setWidth(WIDTH);
		s.setHeight(HEIGHT);
		s.setSleep(SLEEP);
		s.setBackground(COLOR_BG);
	}

	/*
	 * DATA
	 */

	private double w1;
	private double w2;
	private double bias;

	private int gate;
	private int[] target = new int[4];
	private boolean[] wrong = new boolean[4];
	private double accuracy;

	private int step;
	private int hold;
	private int pause;

	private boolean lineValid;
	private double lineX0;
	private double lineY0;
	private double lineX1;
	private double lineY1;

	protected void initialize1() {
		resetRun(UtilRandom.randomInt(GATE_COUNT));

		addDraw(new PlotBox());
		addDraw(new SeparatingLine());
		addDraw(new WeightVector());
		addDraw(new Points());
		addDraw(new Hud());
	}

	protected void turn() {
		Keyboard k = keyboard();
		if(k.in().F1()) { restart(); return; }
		if(k.in().F2()) { exit(); return; }

		if(done()) {
			pause++;
			if(pause<PAUSE_FRAMES) return;
			resetRun(nextGate());
			return;
		}

		for(int i=0;i<UPDATES_PER_FRAME;i++) learnOne(UtilRandom.randomInt(4));
		step += UPDATES_PER_FRAME;

		evaluate();
		if(accuracy>=1.0) hold++;
		else hold = 0;
	}

	/*
	 * RUN
	 */

	private void resetRun(int newGate) {
		gate = newGate;

		w1 = UtilRandom.randomDouble(-WEIGHT_INIT, WEIGHT_INIT);
		w2 = UtilRandom.randomDouble(-WEIGHT_INIT, WEIGHT_INIT);
		bias = UtilRandom.randomDouble(-WEIGHT_INIT, WEIGHT_INIT);

		for(int i=0;i<4;i++) target[i] = label(POINT_X[i], POINT_Y[i]);

		step = 0;
		hold = 0;
		pause = 0;

		evaluate();
	}

	private boolean done() {
		return hold>=HOLD_FRAMES || step>=MAX_STEPS;
	}

	private int nextGate() {
		return (gate+1+UtilRandom.randomInt(GATE_COUNT-1))%GATE_COUNT;
	}

	/*
	 * GATE
	 */

	private int label(double x, double y) {
		boolean a = x>0.5;
		boolean b = y>0.5;
		if(gate==GATE_AND) return a && b ? 1 : 0;
		if(gate==GATE_OR) return a || b ? 1 : 0;
		if(gate==GATE_NAND) return a && b ? 0 : 1;
		if(gate==GATE_NOR) return a || b ? 0 : 1;
		return a^b ? 1 : 0;
	}

	private String gateName() {
		if(gate==GATE_AND) return "ET (AND)";
		if(gate==GATE_OR) return "OU (OR)";
		if(gate==GATE_NAND) return "NON-ET (NAND)";
		if(gate==GATE_NOR) return "NON-OU (NOR)";
		return "OU EXCLUSIF (XOR)";
	}

	/*
	 * PERCEPTRON
	 */

	private int predict(double x, double y) {
		return w1*x+w2*y+bias>0 ? 1 : 0;
	}

	private void learnOne(int index) {
		double x = POINT_X[index];
		double y = POINT_Y[index];
		int error = target[index]-predict(x, y);
		if(error==0) return;

		w1 += LEARNING_RATE*error*x;
		w2 += LEARNING_RATE*error*y;
		bias += LEARNING_RATE*error;
	}

	private void evaluate() {
		int good = 0;
		for(int i=0;i<4;i++) {
			wrong[i] = predict(POINT_X[i], POINT_Y[i])!=target[i];
			if(!wrong[i]) good++;
		}
		accuracy = good/4.0;
	}

	/*
	 * SEPARATING LINE
	 */

	private void computeLine() {
		double[] xs = new double[4];
		double[] ys = new double[4];
		int count = 0;

		if(Math.abs(w2)>1e-9) {
			double y0 = -(w1*WORLD_MIN+bias)/w2;
			if(y0>=WORLD_MIN && y0<=WORLD_MAX) { xs[count]=WORLD_MIN; ys[count]=y0; count++; }
			double y1 = -(w1*WORLD_MAX+bias)/w2;
			if(y1>=WORLD_MIN && y1<=WORLD_MAX && count<4) { xs[count]=WORLD_MAX; ys[count]=y1; count++; }
		}
		if(Math.abs(w1)>1e-9) {
			double x0 = -(w2*WORLD_MIN+bias)/w1;
			if(x0>=WORLD_MIN && x0<=WORLD_MAX && count<4) { xs[count]=x0; ys[count]=WORLD_MIN; count++; }
			double x1 = -(w2*WORLD_MAX+bias)/w1;
			if(x1>=WORLD_MIN && x1<=WORLD_MAX && count<4) { xs[count]=x1; ys[count]=WORLD_MAX; count++; }
		}

		lineValid = count>=2;
		if(lineValid) {
			lineX0 = xs[0]; lineY0 = ys[0];
			lineX1 = xs[1]; lineY1 = ys[1];
		}
	}

	/*
	 * GEOMETRY
	 */

	private static double screenX(double worldX) {
		return PLOT_X+(worldX-WORLD_MIN)/WORLD_RANGE*PLOT_SIZE;
	}

	private static double screenY(double worldY) {
		return PLOT_Y+(1-(worldY-WORLD_MIN)/WORLD_RANGE)*PLOT_SIZE;
	}

	private static String percent(double value) {
		return String.format(Locale.US, "%.0f", 100*value)+" %";
	}

	private static String weightValue(double value) {
		return String.format(Locale.US, "%.2f", value);
	}

	private int wrongCount() {
		int count = 0;
		for(int i=0;i<4;i++) if(wrong[i]) count++;
		return count;
	}

	/*
	 * PLOT BOX DRAWING
	 */

	private class PlotBox extends Drawing1 {

		protected void draw() {
			fillRect(COLOR_PLOT_BG, p(PLOT_X, PLOT_Y), PLOT_SIZE, PLOT_SIZE);
			drawRect(COLOR_BORDER, p(PLOT_X, PLOT_Y), PLOT_SIZE, PLOT_SIZE);
			drawLine(COLOR_GRID, p(screenX(WORLD_MIN), screenY(0)), p(screenX(WORLD_MAX), screenY(0)));
			drawLine(COLOR_GRID, p(screenX(0), screenY(WORLD_MIN)), p(screenX(0), screenY(WORLD_MAX)));
		}
	}

	/*
	 * SEPARATING LINE DRAWING
	 */

	private class SeparatingLine extends Drawing1 {

		protected void draw() {
			computeLine();
			if(!lineValid) return;
			drawLine(COLOR_LINE, p(screenX(lineX0), screenY(lineY0)), p(screenX(lineX1), screenY(lineY1)));
		}
	}

	/*
	 * WEIGHT VECTOR DRAWING
	 */

	private class WeightVector extends Drawing1 {

		protected void draw() {
			double length = Math.sqrt(w1*w1+w2*w2);
			if(length<1e-9) return;

			double ox = screenX(0);
			double oy = screenY(0);
			double dx = w1/length*ARROW_LEN;
			double dy = -w2/length*ARROW_LEN;
			drawArrow(COLOR_VECTOR, p(ox, oy), p(ox+dx, oy+dy));
		}
	}

	/*
	 * POINTS DRAWING
	 */

	private class Points extends Drawing1 {

		protected void draw() {
			for(int i=0;i<4;i++) {
				double sx = screenX(POINT_X[i]);
				double sy = screenY(POINT_Y[i]);
				Color color = target[i]==1 ? COLOR_CLASS_1 : COLOR_CLASS_0;
				fillRoundC(color, p(sx, sy), 10);
				if(wrong[i]) {
					drawRoundC(COLOR_WRONG, p(sx, sy), 13);
					drawRoundC(COLOR_WRONG, p(sx, sy), 14);
				} else {
					drawRoundC(COLOR_EDGE, p(sx, sy), 10);
				}
				drawString(COLOR_TEXT, fontPlain(11), p(sx+14, sy+4), "("+(int)POINT_X[i]+","+(int)POINT_Y[i]+")");
			}
		}
	}

	/*
	 * HUD
	 */

	private class Hud extends Drawing1 {

		protected void draw() {
			drawString(COLOR_TITLE, fontBold(15), p(16, 28), "PERCEPTRON SIMPLE - APPRENTISSAGE D'UNE PORTE LOGIQUE");
			drawString(COLOR_TEXT, fontPlain(13), p(16, 50), "un seul neurone, pas de couche cachee - separation possible uniquement par une droite");
			drawString(COLOR_TEXT, fontPlain(13), p(16, 70), "porte a apprendre : "+gateName());

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 140), "ETAT");
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 168), "iterations   "+Math.min(step, MAX_STEPS)+" / "+MAX_STEPS);
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 190), "precision    "+percent(accuracy));
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 212), "mal classes  "+wrongCount()+" / 4");
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 234), "palier       "+Math.min(hold, HOLD_FRAMES)+" / "+HOLD_FRAMES);
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 256), "poids w1     "+weightValue(w1));
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 278), "poids w2     "+weightValue(w2));
			drawString(COLOR_TEXT, fontPlain(13), p(PANEL_X, 300), "biais        "+weightValue(bias));

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 344), "LEGENDE");
			fillRoundC(COLOR_CLASS_0, p(PANEL_X+8, 366), 4);
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X+24, 370), "sortie attendue 0");
			fillRoundC(COLOR_CLASS_1, p(PANEL_X+8, 388), 4);
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X+24, 392), "sortie attendue 1");
			drawRoundC(COLOR_WRONG, p(PANEL_X+8, 410), 6);
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X+24, 414), "point mal classe actuellement");
			drawLine(COLOR_LINE, p(PANEL_X+2, 432), p(PANEL_X+14, 432));
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X+24, 436), "droite separatrice (w1x+w2y+b=0)");
			drawArrow(COLOR_VECTOR, p(PANEL_X+8, 462), p(PANEL_X+8, 450));
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X+24, 458), "vecteur de poids (w1,w2)");

			if(hold>=HOLD_FRAMES) {
				drawString(COLOR_OK, fontBold(13), p(16, 92), "porte apprise et stabilisee - nouvelle porte dans un instant");
			} else if(step>=MAX_STEPS) {
				drawString(COLOR_WRONG, fontBold(13), p(16, 92), "non lineairement separable : le perceptron simple ne peut pas apprendre cette porte - nouvelle porte dans un instant");
			}

			drawString(COLOR_TEXT, fontPlain(11), p(16, HEIGHT-16), "F1 relancer   F2 quitter");
		}
	}
}
