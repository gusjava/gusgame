package gus.game5.main.circuit;

import static gus.game5.main.circuit.CircuitConst.ACCELERATION;
import static gus.game5.main.circuit.CircuitConst.BRAKING;
import static gus.game5.main.circuit.CircuitConst.DRAG;
import static gus.game5.main.circuit.CircuitConst.GRIP_SPEED;
import static gus.game5.main.circuit.CircuitConst.INPUTS;
import static gus.game5.main.circuit.CircuitConst.LAPS_TO_WIN;
import static gus.game5.main.circuit.CircuitConst.MAX_TICKS;
import static gus.game5.main.circuit.CircuitConst.OUTPUTS;
import static gus.game5.main.circuit.CircuitConst.RAY_ANGLE;
import static gus.game5.main.circuit.CircuitConst.RAY_RANGE;
import static gus.game5.main.circuit.CircuitConst.SPEED_MAX;
import static gus.game5.main.circuit.CircuitConst.STEER_RATE;
import static gus.game5.main.circuit.CircuitConst.STUCK_TICKS;

import gus.game5.main.neuro.NeuralNet;

public class Car {

	public static final int RUNNING = 0;
	public static final int FINISHED = 1;
	public static final int CRASHED = 2;
	public static final int STUCK = 3;

	private final NeuralNet brain;
	private final double[] in;
	private final double[] out;
	private final double[] sensor;

	private double x;
	private double y;
	private double heading;
	private double speed;

	private int state;
	private int ticks;
	private int idle;
	private int nextCheckpoint;
	private int progress;
	private double fitness;

	public Car(NeuralNet brain, Track track) {
		this.brain = brain;
		this.in = new double[INPUTS];
		this.out = new double[OUTPUTS];
		this.sensor = new double[RAY_ANGLE.length];
		this.x = track.startX();
		this.y = track.startY();
		this.heading = track.startAngle();
		this.speed = 0;
		this.state = RUNNING;
		this.nextCheckpoint = 1;
	}

	/*
	 * STEP
	 */

	public void step(Track track) {
		if(state!=RUNNING) return;
		readSensors(track);
		brain.compute(in, out);
		step(track, out[0], out[1]);
	}

	public void step(Track track, double steer, double throttle) {
		if(state!=RUNNING) return;

		if(throttle>0) speed += ACCELERATION*throttle;
		else speed += BRAKING*throttle;
		speed *= DRAG;
		if(speed<0) speed = 0;
		if(speed>SPEED_MAX) speed = SPEED_MAX;

		double grip = speed<=0.1 ? 0 : Math.min(1.0, GRIP_SPEED/speed);
		heading += STEER_RATE*steer*grip;

		x += Math.cos(heading)*speed;
		y += Math.sin(heading)*speed;

		ticks++;

		if(!track.onTrack(x, y)) {
			state = CRASHED;
			return;
		}
		advance(track);

		if(progress>=track.count()*LAPS_TO_WIN) {
			state = FINISHED;
			return;
		}
		if(idle>=STUCK_TICKS) state = STUCK;
		else if(ticks>=MAX_TICKS) state = STUCK;
	}

	private void advance(Track track) {
		int seg = track.segmentAt(x, y);
		int n = track.count();
		int delta = (seg-nextCheckpoint+n)%n;
		if(seg>=0 && delta<=4) {
			progress += delta+1;
			nextCheckpoint = (seg+1)%n;
			idle = 0;
			return;
		}
		idle++;
	}

	/*
	 * SENSORS
	 */

	private void readSensors(Track track) {
		for(int i=0;i<RAY_ANGLE.length;i++) {
			sensor[i] = track.rayDistance(x, y, heading+RAY_ANGLE[i]);
			in[i] = sensor[i]/RAY_RANGE;
		}
		in[RAY_ANGLE.length] = speed/SPEED_MAX;
	}

	/*
	 * FITNESS
	 */

	public void computeFitness() {
		double score = progress*12;
		if(state==FINISHED) score += 3000+(MAX_TICKS-ticks)*1.5;
		if(state==CRASHED) score -= 40;
		fitness = Math.max(score, 0);
	}

	/*
	 * ACCESSORS
	 */

	public double x() {return x;}
	public double y() {return y;}
	public double heading() {return heading;}
	public double speed() {return speed;}
	public double[] sensors() {return sensor;}

	public int state() {return state;}
	public int ticks() {return ticks;}
	public int progress() {return progress;}
	public double fitness() {return fitness;}
	public NeuralNet brain() {return brain;}

	public boolean running() {return state==RUNNING;}
	public boolean finished() {return state==FINISHED;}

	public double lapRatio(Track track) {
		return Math.min(progress/(double)track.count(), 1.0);
	}
}
