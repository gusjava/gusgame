package gus.game5.main.lander;

import static gus.game5.main.lander.LanderConst.ANGLE_MAX;
import static gus.game5.main.lander.LanderConst.FUEL_BURN;
import static gus.game5.main.lander.LanderConst.FUEL_START;
import static gus.game5.main.lander.LanderConst.GRAVITY;
import static gus.game5.main.lander.LanderConst.INPUTS;
import static gus.game5.main.lander.LanderConst.LANDER_H;
import static gus.game5.main.lander.LanderConst.LAND_ANGLE_MAX;
import static gus.game5.main.lander.LanderConst.LAND_VX_MAX;
import static gus.game5.main.lander.LanderConst.LAND_VY_MAX;
import static gus.game5.main.lander.LanderConst.MAX_TICKS;
import static gus.game5.main.lander.LanderConst.OUTPUTS;
import static gus.game5.main.lander.LanderConst.PLAY_W;
import static gus.game5.main.lander.LanderConst.ROTATION;
import static gus.game5.main.lander.LanderConst.THRUST;
import static gus.game5.main.lander.LanderConst.TURN_DEAD_ZONE;

import gus.game5.main.neuro.NeuralNet;

public class Lander {

	public static final int FLYING = 0;
	public static final int LANDED = 1;
	public static final int CRASHED = 2;
	public static final int STRANDED = 3;

	private final NeuralNet brain;
	private final double[] in;
	private final double[] out;

	private double x;
	private double y;
	private double vx;
	private double vy;
	private double angle;
	private double fuel;

	private boolean thrusting;
	private int state;
	private int ticks;
	private double fitness;
	private String message;

	public Lander(NeuralNet brain, double startX, double startY, double startVx) {
		this.brain = brain;
		this.in = new double[INPUTS];
		this.out = new double[OUTPUTS];
		this.x = startX;
		this.y = startY;
		this.vx = startVx;
		this.vy = 0;
		this.angle = 0;
		this.fuel = FUEL_START;
		this.state = FLYING;
		this.message = "";
	}

	/*
	 * STEP
	 */

	public void step(Terrain terrain) {
		if(state!=FLYING) return;
		readSensors(terrain);
		brain.compute(in, out);
		boolean thrust = out[0]>0;
		double turn = Math.abs(out[1])<TURN_DEAD_ZONE ? 0 : out[1];
		step(terrain, thrust, turn);
	}

	public void step(Terrain terrain, boolean thrust, double turn) {
		if(state!=FLYING) return;

		angle += ROTATION*turn;
		if(angle>ANGLE_MAX) angle = ANGLE_MAX;
		if(angle<-ANGLE_MAX) angle = -ANGLE_MAX;

		thrusting = thrust && fuel>0;
		if(thrusting) {
			vx += THRUST*Math.sin(angle);
			vy -= THRUST*Math.cos(angle);
			fuel -= FUEL_BURN;
			if(fuel<0) fuel = 0;
		}
		vy += GRAVITY;

		x += vx;
		y += vy;

		if(y<0) {
			y = 0;
			if(vy<0) vy = 0;
		}

		ticks++;
		checkEnd(terrain);
	}

	/*
	 * SENSORS
	 */

	private void readSensors(Terrain terrain) {
		in[0] = (x-terrain.padCenterX())/300.0;
		in[1] = (terrain.padY()-y)/400.0;
		in[2] = vx/3.0;
		in[3] = vy/3.0;
		in[4] = angle/ANGLE_MAX;
		in[5] = (terrain.heightAt(x)-y)/400.0;
		in[6] = fuel/FUEL_START;
	}

	/*
	 * END OF FLIGHT
	 */

	private void checkEnd(Terrain terrain) {
		if(x<0 || x>PLAY_W) {
			finish(CRASHED, "sortie de zone");
			return;
		}
		if(ticks>=MAX_TICKS) {
			finish(STRANDED, "panne de temps");
			return;
		}
		double ground = terrain.heightAt(x);
		if(y+LANDER_H/2<ground) return;

		y = ground-LANDER_H/2;
		if(!terrain.onPad(x)) {
			finish(CRASHED, "hors de la plateforme");
			return;
		}
		if(Math.abs(vy)>LAND_VY_MAX) {
			finish(CRASHED, "descente trop rapide");
			return;
		}
		if(Math.abs(vx)>LAND_VX_MAX) {
			finish(CRASHED, "dérive latérale trop forte");
			return;
		}
		if(Math.abs(angle)>LAND_ANGLE_MAX) {
			finish(CRASHED, "atterrisseur trop incliné");
			return;
		}
		finish(LANDED, "posé en douceur");
	}

	private void finish(int state, String message) {
		this.state = state;
		this.message = message;
		this.thrusting = false;
	}

	/*
	 * FITNESS
	 */

	public void computeFitness(Terrain terrain) {
		double dx = Math.abs(x-terrain.padCenterX());
		double dy = Math.abs(y-terrain.padY());
		double score = 1600-Math.hypot(dx, dy);

		score -= Math.abs(vx)*45;
		score -= Math.abs(vy)*45;
		score -= Math.abs(angle)*140;

		if(state==LANDED) score += 1500+fuel*1.2+(MAX_TICKS-ticks)*0.25;
		if(state==CRASHED) score -= 160;

		fitness = Math.max(score, 0);
	}

	/*
	 * ACCESSORS
	 */

	public double x() {return x;}
	public double y() {return y;}
	public double vx() {return vx;}
	public double vy() {return vy;}
	public double angle() {return angle;}
	public double fuel() {return fuel;}
	public boolean thrusting() {return thrusting;}
	public int state() {return state;}
	public int ticks() {return ticks;}
	public double fitness() {return fitness;}
	public String message() {return message;}
	public NeuralNet brain() {return brain;}

	public boolean flying() {return state==FLYING;}
	public boolean landed() {return state==LANDED;}
}
