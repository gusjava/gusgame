package gus.game5.main.lander;

import java.awt.Color;

public class LanderConst {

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
	 * PHYSICS
	 */

	public static final double GRAVITY = 0.040;
	public static final double THRUST = 0.105;
	public static final double ROTATION = 0.035;
	public static final double ANGLE_MAX = 1.25;

	public static final double FUEL_START = 420;
	public static final double FUEL_BURN = 1;

	public static final double START_Y = 70;
	public static final double START_SPREAD = 150;
	public static final double START_VX_MAX = 1.0;

	public static final double LANDER_W = 13;
	public static final double LANDER_H = 16;

	/*
	 * LANDING TOLERANCE
	 */

	public static final double LAND_VY_MAX = 1.35;
	public static final double LAND_VX_MAX = 0.75;
	public static final double LAND_ANGLE_MAX = 0.22;

	/*
	 * TERRAIN
	 */

	public static final int TERRAIN_STEPS = 48;
	public static final double TERRAIN_MIN = 430;
	public static final double TERRAIN_MAX = 645;
	public static final double TERRAIN_JUMP = 46;
	public static final double PAD_WIDTH = 74;

	/*
	 * BRAIN
	 */

	public static final int INPUTS = 7;
	public static final int HIDDEN = 9;
	public static final int OUTPUTS = 2;

	public static final double WEIGHT_INIT = 1.4;
	public static final double TURN_DEAD_ZONE = 0.12;

	/*
	 * EVOLUTION
	 */

	public static final int POPULATION = 40;
	public static final int ELITE = 6;
	public static final int TOURNAMENT = 4;
	public static final double MUTATION_RATE = 0.18;
	public static final double MUTATION_AMPLITUDE = 0.5;

	public static final int MAX_TICKS = 900;
	public static final int PAUSE_FRAMES = 50;
	public static final int SPEED_MAX = 8;

	public static final int HISTORY_MAX = 225;

	/*
	 * COLORS
	 */

	public static final Color COLOR_BG = new Color(10, 14, 22);
	public static final Color COLOR_SKY = new Color(16, 22, 34);
	public static final Color COLOR_GROUND = new Color(46, 56, 76);
	public static final Color COLOR_GROUND_LINE = new Color(118, 138, 170);
	public static final Color COLOR_PAD = new Color(255, 200, 60);
	public static final Color COLOR_PAD_GLOW = new Color(255, 200, 60, 34);

	public static final Color COLOR_TEXT = new Color(150, 170, 195);
	public static final Color COLOR_TITLE = new Color(255, 200, 60);
	public static final Color COLOR_BORDER = new Color(90, 110, 140);
	public static final Color COLOR_GRID = new Color(45, 55, 72);

	public static final Color COLOR_OK = new Color(140, 235, 150);
	public static final Color COLOR_BAD = new Color(255, 85, 85);
	public static final Color COLOR_WARN = new Color(255, 170, 60);

	public static final Color COLOR_LANDER = new Color(215, 228, 245);
	public static final Color COLOR_GHOST = new Color(150, 185, 235, 105);
	public static final Color COLOR_BEST = new Color(95, 205, 255);
	public static final Color COLOR_FLAME = new Color(255, 150, 50);
	public static final Color COLOR_FLAME_CORE = new Color(255, 235, 170);
	public static final Color COLOR_WRECK = new Color(225, 70, 70, 165);
	public static final Color COLOR_CURVE = new Color(120, 235, 180);
	public static final Color COLOR_STAR = new Color(90, 105, 130);
}
