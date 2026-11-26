package gus.game5.main.circuit;

import static gus.game5.main.circuit.CircuitConst.COLOR_BAD;
import static gus.game5.main.circuit.CircuitConst.COLOR_BEST;
import static gus.game5.main.circuit.CircuitConst.COLOR_BG;
import static gus.game5.main.circuit.CircuitConst.COLOR_BORDER;
import static gus.game5.main.circuit.CircuitConst.COLOR_CAR;
import static gus.game5.main.circuit.CircuitConst.COLOR_CURVE;
import static gus.game5.main.circuit.CircuitConst.COLOR_GHOST;
import static gus.game5.main.circuit.CircuitConst.COLOR_GRID;
import static gus.game5.main.circuit.CircuitConst.COLOR_OK;
import static gus.game5.main.circuit.CircuitConst.COLOR_RAY;
import static gus.game5.main.circuit.CircuitConst.COLOR_SKY;
import static gus.game5.main.circuit.CircuitConst.COLOR_TEXT;
import static gus.game5.main.circuit.CircuitConst.COLOR_TITLE;
import static gus.game5.main.circuit.CircuitConst.COLOR_WARN;
import static gus.game5.main.circuit.CircuitConst.COLOR_WRECK;
import static gus.game5.main.circuit.CircuitConst.CAR_L;
import static gus.game5.main.circuit.CircuitConst.CAR_W;
import static gus.game5.main.circuit.CircuitConst.ELITE;
import static gus.game5.main.circuit.CircuitConst.HEIGHT;
import static gus.game5.main.circuit.CircuitConst.HIDDEN;
import static gus.game5.main.circuit.CircuitConst.HISTORY_MAX;
import static gus.game5.main.circuit.CircuitConst.INPUTS;
import static gus.game5.main.circuit.CircuitConst.MAX_TICKS;
import static gus.game5.main.circuit.CircuitConst.MUTATION_AMPLITUDE;
import static gus.game5.main.circuit.CircuitConst.MUTATION_RATE;
import static gus.game5.main.circuit.CircuitConst.OUTPUTS;
import static gus.game5.main.circuit.CircuitConst.PANEL_W;
import static gus.game5.main.circuit.CircuitConst.PANEL_X;
import static gus.game5.main.circuit.CircuitConst.PAUSE_FRAMES;
import static gus.game5.main.circuit.CircuitConst.PLAY_W;
import static gus.game5.main.circuit.CircuitConst.POPULATION;
import static gus.game5.main.circuit.CircuitConst.RAY_ANGLE;
import static gus.game5.main.circuit.CircuitConst.SLEEP;
import static gus.game5.main.circuit.CircuitConst.SPEED_MAX;
import static gus.game5.main.circuit.CircuitConst.SPEED_MAX_FACTOR;
import static gus.game5.main.circuit.CircuitConst.TOURNAMENT;
import static gus.game5.main.circuit.CircuitConst.WEIGHT_INIT;
import static gus.game5.main.circuit.CircuitConst.WIDTH;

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

public class GameNeuralCircuit extends Game1 {

	public static void main(String[] args) {
		GameNeuralCircuit main = new GameNeuralCircuit();
		main.displayInWindows();
		main.start();
	}

	protected void initSettings(Settings s) {
		s.setTitle("Circuit automobile - un réseau de neurones apprend à piloter");
		s.setWidth(WIDTH);
		s.setHeight(HEIGHT);
		s.setSleep(SLEEP);
		s.setBackground(COLOR_BG);
	}

	/*
	 * DATA
	 */

	private Track track;

	private boolean human;
	private Car driver;
	private int attempts;
	private int successes;

	private Car[] population;
	private Car[] ranked;
	private int generation;
	private int pause;
	private int speed;
	private boolean closed;

	private int finishedCount;
	private double bestFitness;
	private double bestRatio;
	private int bestTime;
	private int bestTimeEver;
	private int bestFinished;
	private int bestFinishedGen;

	private int[] history;
	private int historySize;

	protected void initialize1() {
		track = new Track();

		history = new int[HISTORY_MAX];
		historySize = 0;

		speed = 2;
		generation = 1;
		bestTime = -1;
		bestTimeEver = -1;
		bestFinished = 0;
		bestFinishedGen = 0;

		startGeneration(randomBrains());

		human = true;
		newRun();

		addDraw(new Circuit());
		addDraw(new Race());
		addDraw(new Panel());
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

		if(k.in().up() && speed<SPEED_MAX_FACTOR) speed++;
		if(k.in().down() && speed>1) speed--;
		turnEvolution();
	}

	private void turnHuman(Keyboard k) {
		if(!driver.running()) return;

		double steer = 0;
		if(k.left()) steer -= 1;
		if(k.right()) steer += 1;

		double throttle = 0;
		if(k.up()) throttle += 1;
		if(k.down()) throttle -= 1;

		driver.step(track, steer, throttle);

		if(!driver.running()) {
			attempts++;
			if(driver.finished()) successes++;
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
			for(Car car : population) car.step(track);
		}
		if(!closed && generationDone()) endGeneration();
	}

	/*
	 * MODE
	 */

	private void switchMode() {
		human = !human;
		if(human) newRun();
	}

	private void retry() {
		if(human) { newRun(); return; }
		track = new Track();
		pause = 0;
		startGeneration(brainsOf(ranked!=null ? ranked : population));
	}

	private void resetAll() {
		track = new Track();
		generation = 1;
		historySize = 0;
		bestTime = -1;
		bestTimeEver = -1;
		bestFinished = 0;
		bestFinishedGen = 0;
		finishedCount = 0;
		bestFitness = 0;
		bestRatio = 0;
		pause = 0;
		ranked = null;
		startGeneration(randomBrains());
		attempts = 0;
		successes = 0;
		newRun();
	}

	private void newRun() {
		driver = new Car(NeuralNet.random(INPUTS, HIDDEN, OUTPUTS, WEIGHT_INIT), track);
	}

	/*
	 * GENERATION
	 */

	private NeuralNet[] randomBrains() {
		NeuralNet[] brains = new NeuralNet[POPULATION];
		for(int i=0;i<POPULATION;i++) brains[i] = NeuralNet.random(INPUTS, HIDDEN, OUTPUTS, WEIGHT_INIT);
		return brains;
	}

	private NeuralNet[] brainsOf(Car[] cars) {
		NeuralNet[] brains = new NeuralNet[POPULATION];
		for(int i=0;i<POPULATION;i++) brains[i] = cars[i].brain().copy();
		return brains;
	}

	private void startGeneration(NeuralNet[] brains) {
		population = new Car[POPULATION];
		for(int i=0;i<POPULATION;i++) population[i] = new Car(brains[i], track);
		closed = false;
	}

	private boolean generationDone() {
		for(Car car : population) if(car.running()) return false;
		return true;
	}

	private void endGeneration() {
		for(Car car : population) car.computeFitness();

		ranked = population.clone();
		Arrays.sort(ranked, (a, b) -> Double.compare(b.fitness(), a.fitness()));

		finishedCount = 0;
		bestRatio = 0;
		bestTime = -1;
		for(Car car : population) {
			if(car.finished()) {
				finishedCount++;
				if(bestTime<0 || car.ticks()<bestTime) bestTime = car.ticks();
			}
			bestRatio = Math.max(bestRatio, car.lapRatio(track));
		}
		bestFitness = ranked[0].fitness();

		if(bestTime>=0 && (bestTimeEver<0 || bestTime<bestTimeEver)) bestTimeEver = bestTime;
		if(finishedCount>bestFinished) {
			bestFinished = finishedCount;
			bestFinishedGen = generation;
		}
		pushHistory(finishedCount);

		closed = true;
		pause = PAUSE_FRAMES;
	}

	private void breed() {
		NeuralNet[] next = new NeuralNet[POPULATION];
		for(int i=0;i<ELITE;i++) next[i] = ranked[i].brain().copy();
		for(int i=ELITE;i<POPULATION;i++) {
			next[i] = NeuralNet.cross(tournament(), tournament()).mutate(MUTATION_RATE, MUTATION_AMPLITUDE);
		}
		generation++;
		startGeneration(next);
	}

	private NeuralNet tournament() {
		int best = UtilRandom.randomInt(POPULATION);
		for(int i=1;i<TOURNAMENT;i++) {
			int challenger = UtilRandom.randomInt(POPULATION);
			if(challenger<best) best = challenger;
		}
		return ranked[best].brain();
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
	 * STATE
	 */

	private Car leader() {
		Car best = null;
		for(Car car : population) {
			if(!car.running()) continue;
			if(best==null || car.progress()>best.progress()) best = car;
		}
		return best;
	}

	private int runningCount() {
		int count = 0;
		for(Car car : population) if(car.running()) count++;
		return count;
	}

	private static String percent(double ratio) {
		return String.format(Locale.US, "%.0f", ratio*100)+" %";
	}

	private static String fixed(double value) {
		return String.format(Locale.US, "%.2f", value);
	}

	/*
	 * CIRCUIT DRAWING
	 */

	private class Circuit extends Drawing1 {

		protected void draw() {
			paintImage(p(0, 0), PLAY_W, CircuitConst.PLAY_H, track.image());
		}
	}

	/*
	 * RACE DRAWING
	 */

	private class Race extends Drawing1 {

		protected void draw() {
			if(human) {
				paintCar(driver, COLOR_CAR);
				paintHumanBanner();
				return;
			}
			for(Car car : population) {
				if(car.state()==Car.CRASHED) paintWreck(car);
			}
			for(Car car : population) {
				if(car.running()) paintCar(car, COLOR_GHOST);
				else if(car.finished()) paintCar(car, COLOR_OK);
			}
			Car leader = leader();
			if(leader!=null) {
				paintRays(leader);
				paintCar(leader, COLOR_BEST);
			}
			paintRaceBanner();
		}

		private void paintCar(Car car, Color color) {
			double cx = car.x();
			double cy = car.y();
			double a = car.heading();

			Point1 nose = rot(cx, cy, CAR_L*0.6, 0, a);
			Point1 rearLeft = rot(cx, cy, -CAR_L*0.4, -CAR_W/2, a);
			Point1 rearRight = rot(cx, cy, -CAR_L*0.4, CAR_W/2, a);
			Point1 frontLeft = rot(cx, cy, CAR_L*0.3, -CAR_W/2, a);
			Point1 frontRight = rot(cx, cy, CAR_L*0.3, CAR_W/2, a);

			fillPoly(color, nose, frontRight, rearRight, rearLeft, frontLeft);
		}

		private void paintRays(Car car) {
			double[] sensors = car.sensors();
			for(int i=0;i<RAY_ANGLE.length;i++) {
				double a = car.heading()+RAY_ANGLE[i];
				drawLine(COLOR_RAY, p(car.x(), car.y()),
						p(car.x()+Math.cos(a)*sensors[i], car.y()+Math.sin(a)*sensors[i]));
			}
		}

		private void paintWreck(Car car) {
			double x = Math.min(Math.max(car.x(), 7), PLAY_W-7);
			double y = car.y();
			drawLine(COLOR_WRECK, p(x-5, y-5), p(x+5, y+5));
			drawLine(COLOR_WRECK, p(x-5, y+5), p(x+5, y-5));
		}

		private void paintHumanBanner() {
			drawString(COLOR_TITLE, fontBold(16), p(18, 30), "PILOTAGE MANUEL");
			drawString(COLOR_TEXT, fontPlain(13), p(18, 52), "↑ accélérer   ↓ freiner   ← → tourner   R recommencer");

			if(driver.running()) return;

			boolean ok = driver.finished();
			Color color = ok ? COLOR_OK : driver.state()==Car.STUCK ? COLOR_WARN : COLOR_BAD;
			String title = ok ? "TOUR BOUCLÉ" : driver.state()==Car.STUCK ? "TROP LENT" : "DANS LE DÉCOR";
			drawString(color, fontBold(32), p(190, 320), title);
			drawString(COLOR_TEXT, fontPlain(15), p(190, 350), "tour parcouru : "+percent(driver.lapRatio(track)));
			drawString(COLOR_TEXT, fontPlain(14), p(190, 378), "R : recommencer     ESPACE : laisser le réseau piloter");
		}

		private void paintRaceBanner() {
			drawString(COLOR_TITLE, fontBold(16), p(18, 30), "GÉNÉRATION "+generation);
			drawString(COLOR_TEXT, fontPlain(13), p(18, 52),
					POPULATION+" voitures, un réseau de neurones chacune, 5 capteurs de distance pour seuls yeux");

			if(!closed) return;
			Color color = finishedCount>0 ? COLOR_OK : COLOR_WARN;
			drawString(color, fontBold(26), p(230, 320), "meilleur tour : "+percent(bestRatio));
			drawString(COLOR_TEXT, fontPlain(14), p(230, 348), "génération suivante...");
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
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 54), "boucler un tour complet");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 72), "sans partir dans le décor");
			line(96, "vitesse max", fixed(SPEED_MAX));
			line(116, "temps max", MAX_TICKS+" pas");

			if(human) drawHuman();
			else drawEvolution();

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 612), "COMMANDES");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 632), human ? "ESPACE   lancer le réseau" : "ESPACE   piloter moi-même");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 650), human ? "R        recommencer" : "R        nouveau circuit");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 668), "N        tout remettre à zéro");
			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 686), "F1 redémarrer    F2 quitter");
		}

		/*
		 * HUMAN PANEL
		 */

		private void drawHuman() {
			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 162), "TOUR EN COURS");
			line(184, "vitesse", fixed(driver.speed()));
			line(204, "parcouru", percent(driver.lapRatio(track)));
			line(224, "temps", driver.ticks()+" pas");

			drawString(COLOR_TEXT, fontPlain(12), p(PANEL_X, 254), "progression du tour");
			fillRect(COLOR_GRID, p(PANEL_X, 262), PANEL_W-10, 12);
			fillRect(COLOR_OK, p(PANEL_X, 262), (PANEL_W-10)*driver.lapRatio(track), 12);

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 320), "TON TABLEAU DE CHASSE");
			line(342, "essais", ""+attempts);
			line(362, "tours bouclés", ""+successes);
		}

		/*
		 * EVOLUTION PANEL
		 */

		private void drawEvolution() {
			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 162), "ÉVOLUTION");
			line(184, "génération", ""+generation);
			line(204, "en course", runningCount()+" / "+POPULATION);
			line(224, "tours bouclés", finishedCount+" / "+POPULATION);
			line(244, "meilleur tour", percent(bestRatio));
			line(264, "meilleur temps", bestTime<0 ? "-" : bestTime+" pas");
			line(284, "record temps", bestTimeEver<0 ? "-" : bestTimeEver+" pas");
			line(304, "record bouclés", bestFinished+" (g"+bestFinishedGen+")");
			line(324, "vitesse", "x"+speed+"   (↑ ↓)");

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 348), "TOURS BOUCLÉS PAR GÉN.");
			drawCurve();

			drawString(COLOR_TITLE, fontBold(14), p(PANEL_X, 534), "LÉGENDE");
			legend(556, COLOR_BEST, "en tête (capteurs visibles)");
			legend(576, COLOR_GHOST, "en course");
			legend(596, COLOR_WRECK, "sortie de piste");
		}

		private void drawCurve() {
			double x = PANEL_X;
			double y = 360;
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
				double bh = h*history[i]/(double)POPULATION;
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
