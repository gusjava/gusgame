package gus.game5.main.lander;

import static gus.game5.main.lander.LanderConst.COLOR_BAD;
import static gus.game5.main.lander.LanderConst.COLOR_BEST;
import static gus.game5.main.lander.LanderConst.COLOR_BG;
import static gus.game5.main.lander.LanderConst.COLOR_BORDER;
import static gus.game5.main.lander.LanderConst.COLOR_CURVE;
import static gus.game5.main.lander.LanderConst.COLOR_FLAME;
import static gus.game5.main.lander.LanderConst.COLOR_FLAME_CORE;
import static gus.game5.main.lander.LanderConst.COLOR_GHOST;
import static gus.game5.main.lander.LanderConst.COLOR_GRID;
import static gus.game5.main.lander.LanderConst.COLOR_GROUND;
import static gus.game5.main.lander.LanderConst.COLOR_GROUND_LINE;
import static gus.game5.main.lander.LanderConst.COLOR_LANDER;
import static gus.game5.main.lander.LanderConst.COLOR_OK;
import static gus.game5.main.lander.LanderConst.COLOR_PAD;
import static gus.game5.main.lander.LanderConst.COLOR_PAD_GLOW;
import static gus.game5.main.lander.LanderConst.COLOR_SKY;
import static gus.game5.main.lander.LanderConst.COLOR_STAR;
import static gus.game5.main.lander.LanderConst.COLOR_TEXT;
import static gus.game5.main.lander.LanderConst.COLOR_TITLE;
import static gus.game5.main.lander.LanderConst.COLOR_WARN;
import static gus.game5.main.lander.LanderConst.COLOR_WRECK;
import static gus.game5.main.lander.LanderConst.ELITE;
import static gus.game5.main.lander.LanderConst.FUEL_START;
import static gus.game5.main.lander.LanderConst.HEIGHT;
import static gus.game5.main.lander.LanderConst.HIDDEN;
import static gus.game5.main.lander.LanderConst.HISTORY_MAX;
import static gus.game5.main.lander.LanderConst.INPUTS;
import static gus.game5.main.lander.LanderConst.LANDER_H;
import static gus.game5.main.lander.LanderConst.LANDER_W;
import static gus.game5.main.lander.LanderConst.LAND_ANGLE_MAX;
import static gus.game5.main.lander.LanderConst.LAND_VX_MAX;
import static gus.game5.main.lander.LanderConst.LAND_VY_MAX;
import static gus.game5.main.lander.LanderConst.MUTATION_AMPLITUDE;
import static gus.game5.main.lander.LanderConst.MUTATION_RATE;
import static gus.game5.main.lander.LanderConst.OUTPUTS;
import static gus.game5.main.lander.LanderConst.PANEL_W;
import static gus.game5.main.lander.LanderConst.PANEL_X;
import static gus.game5.main.lander.LanderConst.PAUSE_FRAMES;
import static gus.game5.main.lander.LanderConst.PLAY_H;
import static gus.game5.main.lander.LanderConst.PLAY_W;
import static gus.game5.main.lander.LanderConst.POPULATION;
import static gus.game5.main.lander.LanderConst.SLEEP;
import static gus.game5.main.lander.LanderConst.SPEED_MAX;
import static gus.game5.main.lander.LanderConst.START_SPREAD;
import static gus.game5.main.lander.LanderConst.START_VX_MAX;
import static gus.game5.main.lander.LanderConst.START_Y;
import static gus.game5.main.lander.LanderConst.TOURNAMENT;
import static gus.game5.main.lander.LanderConst.WEIGHT_INIT;
import static gus.game5.main.lander.LanderConst.WIDTH;

import java.awt.Color;
import java.util.Arrays;
import java.util.Locale;

import gus.game5.core.drawing.Drawing1;
import gus.game5.core.game.Game1;
import gus.game5.core.game.Settings;
import gus.game5.core.keyboard.Keyboard;
import gus.game5.core.point.point1.Point1;
import gus.game5.core.util.UtilRandom;
import gus.game5.main.neuro.NeuralNet;

public class GameNeuralLander extends Game1 {

	public static void main(String[] args) {
		GameNeuralLander main = new GameNeuralLander();
		main.displayInWindows();
		main.start();
	}

	protected void initSettings(Settings s) {
		s.setTitle("Atterrissage lunaire - un réseau de neurones apprend à se poser");
		s.setWidth(WIDTH);
		s.setHeight(HEIGHT);
		s.setSleep(SLEEP);
		s.setBackground(COLOR_BG);
	}

	/*
	 * DATA
	 */

	private Terrain terrain;

	private boolean human;
	private Lander pilot;
	private int attempts;
	private int successes;

	private Lander[] population;
	private Lander[] ranked;
	private int generation;
	private int pause;
	private int speed;
	private boolean closed;

	private double startX;
	private double startVx;

	private int landedCount;
	private double bestFitness;
	private double averageFitness;
	private int bestLanded;
	private int bestLandedGen;

	private int[] history;
	private int historySize;

	private double[] starX;
	private double[] starY;
	private double[] starSize;

	protected void initialize1() {
		terrain = new Terrain();

		history = new int[HISTORY_MAX];
		historySize = 0;

		speed = 2;
		generation = 1;
		bestLanded = 0;
		bestLandedGen = 0;

		initStars();
		startGeneration(randomBrains());

		human = true;
		newFlight();

		addDraw(new Sky());
		addDraw(new Ground());
		addDraw(new Flight());
		addDraw(new Panel());
	}

	private void initStars() {
		int count = 90;
		starX = new double[count];
		starY = new double[count];
		starSize = new double[count];
		for(int i=0;i<count;i++) {
			starX[i] = UtilRandom.randomDouble(2.0, PLAY_W-2.0);
			starY[i] = UtilRandom.randomDouble(2.0, 400.0);
			starSize[i] = UtilRandom.randomDouble(0.6, 1.8);
		}
	}

	/*
	 * TURN
	 */

	protected void turn() {
		Keyboard k = keyboard();
		if(k.in().F1()) { restart(); return; }
		if(k.in().F2()) { exit(); return; }

		if(k.in().space()) { switchMode(); return; }
		if(k.in().r()) { retry(); return; }
		if(k.in().n()) { resetAll(); return; }

		if(human) { turnHuman(k); return; }

		if(k.in().up() && speed<SPEED_MAX) speed++;
		if(k.in().down() && speed>1) speed--;
		turnEvolution();
	}

	private void turnHuman(Keyboard k) {
		if(!pilot.flying()) return;

		boolean thrust = k.up();
		double turn = 0;
		if(k.left()) turn -= 1;
		if(k.right()) turn += 1;

		pilot.step(terrain, thrust, turn);

		if(!pilot.flying()) {
			attempts++;
			if(pilot.landed()) successes++;
		}
	}

	private void turnEvolution() {
		if(pause>0) {
			pause--;
			if(pause==0) breed();
			return;
		}
		for(int s=0;s<speed;s++) {
			if(generationDone()) break;
			for(Lander lander : population) lander.step(terrain);
		}
		if(!closed && generationDone()) endGeneration();
	}

	/*
	 * MODE
	 */

	private void switchMode() {
		human = !human;
		if(human) newFlight();
	}

	private void retry() {
		if(human) { newFlight(); return; }
		terrain = new Terrain();
		pause = 0;
		startGeneration(brainsOf(ranked!=null ? ranked : population));
	}

	private void resetAll() {
		terrain = new Terrain();
		generation = 1;
		historySize = 0;
		bestLanded = 0;
		bestLandedGen = 0;
		landedCount = 0;
		bestFitness = 0;
		averageFitness = 0;
		pause = 0;
		ranked = null;
		startGeneration(randomBrains());
		attempts = 0;
		successes = 0;
		newFlight();
	}

	private void newFlight() {
		pilot = new Lander(NeuralNet.random(INPUTS, HIDDEN, OUTPUTS, WEIGHT_INIT), PLAY_W/2.0, START_Y, UtilRandom.randomDouble(-0.5, 0.5));
	}

	/*
	 * GENERATION
	 */

	private NeuralNet[] randomBrains() {
		NeuralNet[] brains = new NeuralNet[POPULATION];
		for(int i=0;i<POPULATION;i++) brains[i] = NeuralNet.random(INPUTS, HIDDEN, OUTPUTS, WEIGHT_INIT);
		return brains;
	}

	private NeuralNet[] brainsOf(Lander[] landers) {
		NeuralNet[] brains = new NeuralNet[POPULATION];
		for(int i=0;i<POPULATION;i++) brains[i] = landers[i].brain().copy();
		return brains;
	}

	private void startGeneration(NeuralNet[] brains) {
		startX = PLAY_W/2.0+UtilRandom.randomDouble(-START_SPREAD, START_SPREAD);
		startVx = UtilRandom.randomDouble(-START_VX_MAX, START_VX_MAX);

		population = new Lander[POPULATION];
		for(int i=0;i<POPULATION;i++) population[i] = new Lander(brains[i], startX, START_Y, startVx);
		closed = false;
	}

	private boolean generationDone() {
		for(Lander lander : population) if(lander.flying()) return false;
		return true;
	}

	private void endGeneration() {
		for(Lander lander : population) lander.computeFitness(terrain);

		ranked = population.clone();
		Arrays.sort(ranked, (a, b) -> Double.compare(b.fitness(), a.fitness()));

		landedCount = 0;
		double sum = 0;
		for(Lander lander : population) {
			if(lander.landed()) landedCount++;
			sum += lander.fitness();
		}
		bestFitness = ranked[0].fitness();
		averageFitness = sum/POPULATION;

		if(landedCount>bestLanded) {
			bestLanded = landedCount;
			bestLandedGen = generation;
		}
		pushHistory(landedCount);

		closed = true;
		pause = PAUSE_FRAMES;
	}

	private void breed() {
		NeuralNet[] next = new NeuralNet[POPULATION];
		for(int i=0;i<ELITE;i++) next[i] = ranked[i].brain().copy();
		for(int i=ELITE;i<POPULATION;i++) {
			next[i] = NeuralNet.cross(tournament().brain(), tournament().brain()).mutate(MUTATION_RATE, MUTATION_AMPLITUDE);
		}
		generation++;
		startGeneration(next);
	}

	private Lander tournament() {
		int best = UtilRandom.randomInt(POPULATION);
		for(int i=1;i<TOURNAMENT;i++) {
			int challenger = UtilRandom.randomInt(POPULATION);
			if(challenger<best) best = challenger;
		}
		return ranked[best];
	}

	private void pushHistory(int value) {
		if(historySize<HISTORY_MAX) {
			history[historySize++] = value;
			return;
		}
		System.arraycopy(history, 1, history, 0, HISTORY_MAX-1);
		history[HISTORY_MAX-1] = value;
	}

	/*
	 * FORMAT
	 */

	private static String fixed(double value) {
		return String.format(Locale.US, "%.2f", value);
	}

	private static String degrees(double radians) {
		return String.format(Locale.US, "%.0f", Math.toDegrees(radians))+"°";
	}

	private int flyingCount() {
		int count = 0;
		for(Lander lander : population) if(lander.flying()) count++;
		return count;
	}

	/*
	 * SKY DRAWING
	 */

	private class Sky extends Drawing1 {

		protected void draw() {
			fillRect(COLOR_SKY, p(0, 0), PLAY_W, PLAY_H);
			for(int i=0;i<starX.length;i++) {
				fillRoundC(COLOR_STAR, p(starX[i], starY[i]), starSize[i]);
			}
		}
	}

	/*
	 * GROUND DRAWING
	 */

	private class Ground extends Drawing1 {

		protected void draw() {
			int count = terrain.pointCount();
			Point1[] shape = new Point1[count+2];
			for(int i=0;i<count;i++) shape[i] = p(terrain.pointX(i), terrain.pointY(i));
			shape[count] = p(PLAY_W, PLAY_H);
			shape[count+1] = p(0, PLAY_H);
			fillPoly(COLOR_GROUND, shape);

			for(int i=1;i<count;i++) {
				drawLine(COLOR_GROUND_LINE,
						p(terrain.pointX(i-1), terrain.pointY(i-1)),
						p(terrain.pointX(i), terrain.pointY(i)));
			}

			double x0 = terrain.padFromX();
			double x1 = terrain.padToX();
			double y = terrain.padY();

			fillRect(COLOR_PAD_GLOW, p(x0, y-18), x1-x0, 18);
			fillRect(COLOR_PAD, p(x0, y-1), x1-x0, 4);
			for(int i=0;i<=4;i++) {
				double x = x0+(x1-x0)*i/4.0;
				drawLine(COLOR_PAD, p(x, y+3), p(x, y+9));
			}
		}
	}

	/*
	 * FLIGHT DRAWING
	 */

	private class Flight extends Drawing1 {

		protected void draw() {
			if(human) {
				paintLander(pilot, COLOR_LANDER, true);
				paintHumanBanner();
				return;
			}
			for(Lander lander : population) {
				if(lander.state()==Lander.CRASHED) paintWreck(lander);
			}
			for(Lander lander : population) {
				if(lander.landed()) paintLander(lander, COLOR_OK, false);
			}
			for(Lander lander : population) {
				if(lander.flying()) paintLander(lander, COLOR_GHOST, true);
			}
			if(ranked!=null && closed) paintLander(ranked[0], COLOR_BEST, false);
			paintEvolutionBanner();
		}

		private void paintLander(Lander lander, Color color, boolean flame) {
			double cx = lander.x();
			double cy = lander.y();
			double a = lander.angle();

			Point1 nose = rot(cx, cy, 0, -LANDER_H*0.65, a);
			Point1 left = rot(cx, cy, -LANDER_W/2, -LANDER_H*0.1, a);
			Point1 right = rot(cx, cy, LANDER_W/2, -LANDER_H*0.1, a);
			Point1 baseLeft = rot(cx, cy, -LANDER_W/2, LANDER_H/2, a);
			Point1 baseRight = rot(cx, cy, LANDER_W/2, LANDER_H/2, a);

			if(flame && lander.thrusting()) {
				double len = LANDER_H*0.9+UtilRandom.randomDouble(0.0, LANDER_H*0.7);
				Point1 fl = rot(cx, cy, -LANDER_W*0.3, LANDER_H/2, a);
				Point1 fr = rot(cx, cy, LANDER_W*0.3, LANDER_H/2, a);
				Point1 ft = rot(cx, cy, 0, LANDER_H/2+len, a);
				fillPoly(COLOR_FLAME, fl, fr, ft);
				Point1 ct = rot(cx, cy, 0, LANDER_H/2+len*0.45, a);
				fillPoly(COLOR_FLAME_CORE, fl, fr, ct);
			}

			fillPoly(color, nose, right, baseRight, baseLeft, left);
			drawLine(color, baseLeft, rot(cx, cy, -LANDER_W*0.9, LANDER_H*0.85, a));
			drawLine(color, baseRight, rot(cx, cy, LANDER_W*0.9, LANDER_H*0.85, a));
		}

		private void paintWreck(Lander lander) {
			double x = Math.min(Math.max(lander.x(), 7), PLAY_W-7);
			double y = lander.y();
			drawLine(COLOR_WRECK, p(x-5, y-5), p(x+5, y+5));
			drawLine(COLOR_WRECK, p(x-5, y+5), p(x+5, y-5));
		}

		private void paintHumanBanner() {
			drawString(COLOR_TITLE, fontBold(16), p(18, 30), "PILOTAGE MANUEL");
			drawString(COLOR_TEXT, fontPlain(13), p(18, 52), "↑ poussée    ← → rotation    R réessayer");

			if(pilot.flying()) return;

			boolean ok = pilot.landed();
			boolean stranded = pilot.state()==Lander.STRANDED;
			Color color = ok ? COLOR_OK : stranded ? COLOR_WARN : COLOR_BAD;
			String title = ok ? "POSÉ EN DOUCEUR" : stranded ? "TEMPS ÉCOULÉ" : "CRASH";
			drawString(color, fontBold(34), p(190, 250), title);
			drawString(COLOR_TEXT, fontPlain(15), p(190, 282), reason());
			drawString(COLOR_TEXT, fontPlain(14), p(190, 312), "R : réessayer     ESPACE : laisser le réseau essayer");
		}

		private String reason() {
			if(pilot.landed()) return "vitesse, dérive et inclinaison dans les clous";
			return pilot.message();
		}

		private void paintEvolutionBanner() {
			drawString(COLOR_TITLE, fontBold(16), p(18, 30), "GÉNÉRATION "+generation);
			drawString(COLOR_TEXT, fontPlain(13), p(18, 52),
					POPULATION+" atterrisseurs, un réseau de neurones chacun, sélection des meilleurs à chaque génération");

			if(!closed) return;
			Color color = landedCount>0 ? COLOR_OK : COLOR_BAD;
			drawString(color, fontBold(28), p(230, 250), landedCount+" / "+POPULATION+" posés");
			drawString(COLOR_TEXT, fontPlain(14), p(230, 280), "génération suivante...");
		}

		private Point1 rot(double cx, double cy, double lx, double ly, double a) {
			double c = Math.cos(a);
			double s = Math.sin(a);
			return p(cx+lx*c-ly*s, cy+lx*s+ly*c);
		}
	}

	/*
	 * PANEL DRAWING
	 */

	private class Panel extends Drawing1 {

		protected void draw() {
			fillRect(COLOR_BG, p(PLAY_W, 0), WIDTH-PLAY_W, HEIGHT);
			drawLine(COLOR_BORDER, p(PLAY_W, 0), p(PLAY_W, HEIGHT));

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 32), "LE DÉFI");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 54), "se poser sur la plateforme jaune");
			line(74, "vitesse verticale", "< "+fixed(LAND_VY_MAX));
			line(94, "dérive latérale", "< "+fixed(LAND_VX_MAX));
			line(114, "inclinaison", "< "+degrees(LAND_ANGLE_MAX));

			if(human) drawHuman();
			else drawEvolution();

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 612), "COMMANDES");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 632), human ? "ESPACE   lancer le réseau" : "ESPACE   piloter moi-même");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 650), human ? "R        réessayer" : "R        nouveau terrain");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 668), "N        tout remettre à zéro");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 686), "F1 redémarrer    F2 quitter");
		}

		/*
		 * HUMAN PANEL
		 */

		private void drawHuman() {
			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 160), "VOL EN COURS");
			gauge(182, "vitesse vert.", Math.abs(pilot.vy()), LAND_VY_MAX);
			gauge(204, "dérive horiz.", Math.abs(pilot.vx()), LAND_VX_MAX);
			gaugeAngle(226, "inclinaison", Math.abs(pilot.angle()), LAND_ANGLE_MAX);

			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 260), "carburant");
			double ratio = pilot.fuel()/FUEL_START;
			fillRect(COLOR_GRID, p(PANEL_X, 268), PANEL_W-10, 10);
			fillRect(ratio>0.25 ? COLOR_OK : COLOR_BAD, p(PANEL_X, 268), (PANEL_W-10)*ratio, 10);

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 320), "TON TABLEAU DE CHASSE");
			line(342, "essais", ""+attempts);
			line(362, "réussis", ""+successes);
		}

		private void gauge(double y, String label, double value, double max) {
			Color color = value>max ? COLOR_BAD : value>max*0.75 ? COLOR_WARN : COLOR_OK;
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, y), label);
			drawString(color, fontBold(12), p(PANEL_X+150, y), fixed(value));
		}

		private void gaugeAngle(double y, String label, double value, double max) {
			Color color = value>max ? COLOR_BAD : value>max*0.75 ? COLOR_WARN : COLOR_OK;
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, y), label);
			drawString(color, fontBold(12), p(PANEL_X+150, y), degrees(value));
		}

		/*
		 * EVOLUTION PANEL
		 */

		private void drawEvolution() {
			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 160), "ÉVOLUTION");
			line(182, "génération", ""+generation);
			line(202, "en vol", flyingCount()+" / "+POPULATION);
			line(222, "posés", landedCount+" / "+POPULATION);
			line(242, "meilleur score", ""+(int)bestFitness);
			line(262, "score moyen", ""+(int)averageFitness);
			line(282, "record", bestLanded+" posés (g"+bestLandedGen+")");
			line(302, "vitesse", "x"+speed+"   (↑ ↓)");

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 346), "POSÉS PAR GÉNÉRATION");
			drawCurve();

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 530), "LÉGENDE");
			legend(552, COLOR_GHOST, "en vol");
			legend(572, COLOR_OK, "posé");
			legend(592, COLOR_WRECK, "crashé");
		}

		private void drawCurve() {
			double x = PANEL_X;
			double y = 358;
			double w = PANEL_W-10;
			double h = 150;

			fillRect(COLOR_SKY, p(x, y), w, h);
			drawRect(COLOR_BORDER, p(x, y), w, h);
			for(int i=1;i<4;i++) {
				double gy = y+h*i/4.0;
				drawLine(COLOR_GRID, p(x+1, gy), p(x+w-1, gy));
			}

			if(historySize==0) return;
			double step = w/(double)HISTORY_MAX;
			for(int i=0;i<historySize;i++) {
				double value = history[i]/(double)POPULATION;
				double bh = h*value;
				if(bh<1 && history[i]>0) bh = 1;
				fillRect(COLOR_CURVE, p(x+i*step, y+h-bh), Math.max(step-0.5, 1), bh);
			}
			drawString(COLOR_TEXT, fontPlain(11), p(x+2, y+12), POPULATION+"");
			drawString(COLOR_TEXT, fontPlain(11), p(x+2, y+h-4), "0");
		}

		private void legend(double y, Color color, String label) {
			fillRect(color, p(PANEL_X, y-9), 12, 10);
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X+20, y), label);
		}

		/*
		 * LINE
		 */

		private void line(double y, String label, String value) {
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, y), label);
			drawString(COLOR_TEXT, fontBold(12), p(PANEL_X+150, y), value);
		}
	}
}
