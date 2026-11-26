package gus.game5.main.circuit;

import java.awt.Color;

public class CircuitConst {

	/*
	 * WINDOW
	 */

	public static final int WIDTH = 1000;
	public static final int HEIGHT = 700;
	public static final long SLEEP = 20;

	public static final int PLAY_W = 720;
	public static final int PLAY_H = 700;

	public static final int PANEL_X = 742;
	public static final int PANEL_W = 243;

	/*
	 * TRACK
	 */

	public static final double CENTER_X = 360;
	public static final double CENTER_Y = 350;
	public static final double RADIUS_MIN = 135;
	public static final double RADIUS_MAX = 255;
	public static final double RADIUS_JUMP = 66;

	public static final int CONTROL_MIN = 9;
	public static final int CONTROL_MAX = 13;
	public static final int SUBDIVISION = 8;

	public static final double HALF_WIDTH = 23;
	public static final double KERB_WIDTH = 4;
	public static final double SHOULDER = 26;

	public static final int CELL = 4;
	public static final int HINT_WINDOW = 3;

	/*
	 * CAR
	 */

	public static final double ACCELERATION = 0.075;
	public static final double BRAKING = 0.14;
	public static final double DRAG = 0.992;
	public static final double SPEED_MAX = 4.6;
	public static final double STEER_RATE = 0.075;
	public static final double GRIP_SPEED = 1.9;

	public static final double CAR_L = 13;
	public static final double CAR_W = 7;

	/*
	 * SENSORS
	 */

	public static final double[] RAY_ANGLE = {-1.22, -0.61, 0.0, 0.61, 1.22};
	public static final double RAY_RANGE = 170;
	public static final double RAY_STEP = 4;

	/*
	 * BRAIN
	 */

	public static final int INPUTS = RAY_ANGLE.length+1;
	public static final int HIDDEN = 8;
	public static final int OUTPUTS = 2;
	public static final double WEIGHT_INIT = 1.4;

	/*
	 * RACE
	 */

	public static final int LAPS_TO_WIN = 1;
	public static final int MAX_TICKS = 1200;
	public static final int STUCK_TICKS = 150;

	/*
	 * EVOLUTION
	 */

	public static final int POPULATION = 30;
	public static final int ELITE = 5;
	public static final int TOURNAMENT = 4;
	public static final double MUTATION_RATE = 0.18;
	public static final double MUTATION_AMPLITUDE = 0.5;

	public static final int PAUSE_FRAMES = 50;
	public static final int SPEED_MAX_FACTOR = 8;
	public static final int HISTORY_MAX = 225;

	/*
	 * COLORS
	 */

	public static final Color COLOR_BG = new Color(10, 14, 22);
	public static final Color COLOR_GRASS = new Color(22, 40, 30);
	public static final Color COLOR_SHOULDER = new Color(30, 52, 38);
	public static final Color COLOR_ROAD = new Color(52, 56, 64);
	public static final Color COLOR_KERB_A = new Color(210, 70, 60);
	public static final Color COLOR_KERB_B = new Color(228, 228, 232);
	public static final Color COLOR_MIDLINE = new Color(210, 190, 90);
	public static final Color COLOR_START_A = new Color(240, 240, 245);
	public static final Color COLOR_START_B = new Color(40, 42, 50);

	public static final Color COLOR_TEXT = new Color(150, 170, 195);
	public static final Color COLOR_TITLE = new Color(255, 200, 60);
	public static final Color COLOR_BORDER = new Color(90, 110, 140);
	public static final Color COLOR_GRID = new Color(45, 55, 72);
	public static final Color COLOR_SKY = new Color(16, 22, 34);

	public static final Color COLOR_OK = new Color(140, 235, 150);
	public static final Color COLOR_BAD = new Color(255, 85, 85);
	public static final Color COLOR_WARN = new Color(255, 170, 60);

	public static final Color COLOR_CAR = new Color(235, 240, 250);
	public static final Color COLOR_GHOST = new Color(150, 195, 245, 120);
	public static final Color COLOR_BEST = new Color(95, 205, 255);
	public static final Color COLOR_WRECK = new Color(225, 70, 70, 175);
	public static final Color COLOR_RAY = new Color(95, 205, 255, 95);
	public static final Color COLOR_CURVE = new Color(120, 235, 180);
}
