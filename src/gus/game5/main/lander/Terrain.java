package gus.game5.main.lander;

import static gus.game5.main.lander.LanderConst.PAD_WIDTH;
import static gus.game5.main.lander.LanderConst.PLAY_W;
import static gus.game5.main.lander.LanderConst.TERRAIN_JUMP;
import static gus.game5.main.lander.LanderConst.TERRAIN_MAX;
import static gus.game5.main.lander.LanderConst.TERRAIN_MIN;
import static gus.game5.main.lander.LanderConst.TERRAIN_STEPS;

import gus.game5.core.util.UtilRandom;

public class Terrain {

	private final double[] height;
	private final double stepW;

	private final int padFrom;
	private final int padTo;
	private final double padY;

	public Terrain() {
		height = new double[TERRAIN_STEPS+1];
		stepW = PLAY_W/(double)TERRAIN_STEPS;

		int span = (int)Math.ceil(PAD_WIDTH/stepW);
		padFrom = UtilRandom.randomInt(5, TERRAIN_STEPS-5-span);
		padTo = padFrom+span;
		padY = UtilRandom.randomDouble(TERRAIN_MIN+40, TERRAIN_MAX-20);

		height[0] = UtilRandom.randomDouble(TERRAIN_MIN, TERRAIN_MAX);
		for(int i=1;i<height.length;i++) {
			double next = height[i-1]+UtilRandom.randomDouble(-TERRAIN_JUMP, TERRAIN_JUMP);
			height[i] = clamp(next);
		}
		for(int i=padFrom;i<=padTo;i++) height[i] = padY;
	}

	/*
	 * SHAPE
	 */

	public int pointCount() {
		return height.length;
	}

	public double pointX(int i) {
		return i*stepW;
	}

	public double pointY(int i) {
		return height[i];
	}

	public double heightAt(double x) {
		if(x<=0) return height[0];
		if(x>=PLAY_W) return height[height.length-1];
		double t = x/stepW;
		int i = (int)Math.floor(t);
		if(i>=height.length-1) return height[height.length-1];
		double f = t-i;
		return height[i]*(1-f)+height[i+1]*f;
	}

	/*
	 * PAD
	 */

	public double padFromX() {
		return padFrom*stepW;
	}

	public double padToX() {
		return padTo*stepW;
	}

	public double padCenterX() {
		return (padFromX()+padToX())/2;
	}

	public double padY() {
		return padY;
	}

	public boolean onPad(double x) {
		return x>=padFromX() && x<=padToX();
	}

	/*
	 * CLAMP
	 */

	private double clamp(double value) {
		if(value<TERRAIN_MIN) return TERRAIN_MIN;
		if(value>TERRAIN_MAX) return TERRAIN_MAX;
		return value;
	}
}
