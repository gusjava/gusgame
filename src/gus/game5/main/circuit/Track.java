package gus.game5.main.circuit;

import static gus.game5.main.circuit.CircuitConst.CELL;
import static gus.game5.main.circuit.CircuitConst.CENTER_X;
import static gus.game5.main.circuit.CircuitConst.CENTER_Y;
import static gus.game5.main.circuit.CircuitConst.COLOR_GRASS;
import static gus.game5.main.circuit.CircuitConst.COLOR_KERB_A;
import static gus.game5.main.circuit.CircuitConst.COLOR_KERB_B;
import static gus.game5.main.circuit.CircuitConst.COLOR_MIDLINE;
import static gus.game5.main.circuit.CircuitConst.COLOR_ROAD;
import static gus.game5.main.circuit.CircuitConst.COLOR_SHOULDER;
import static gus.game5.main.circuit.CircuitConst.COLOR_START_A;
import static gus.game5.main.circuit.CircuitConst.COLOR_START_B;
import static gus.game5.main.circuit.CircuitConst.CONTROL_MAX;
import static gus.game5.main.circuit.CircuitConst.CONTROL_MIN;
import static gus.game5.main.circuit.CircuitConst.HALF_WIDTH;
import static gus.game5.main.circuit.CircuitConst.HINT_WINDOW;
import static gus.game5.main.circuit.CircuitConst.KERB_WIDTH;
import static gus.game5.main.circuit.CircuitConst.PLAY_H;
import static gus.game5.main.circuit.CircuitConst.PLAY_W;
import static gus.game5.main.circuit.CircuitConst.RADIUS_JUMP;
import static gus.game5.main.circuit.CircuitConst.RADIUS_MAX;
import static gus.game5.main.circuit.CircuitConst.RADIUS_MIN;
import static gus.game5.main.circuit.CircuitConst.RAY_RANGE;
import static gus.game5.main.circuit.CircuitConst.RAY_STEP;
import static gus.game5.main.circuit.CircuitConst.SHOULDER;
import static gus.game5.main.circuit.CircuitConst.SUBDIVISION;

import java.awt.image.BufferedImage;

import gus.game5.core.util.UtilRandom;

public class Track {

	private final double[] cx;
	private final double[] cy;
	private final int n;

	private final boolean[] onTrack;
	private final short[] segment;
	private final BufferedImage image;

	public Track() {
		double[][] control = buildControl();
		double[][] line = buildCenterline(control);
		cx = line[0];
		cy = line[1];
		n = cx.length;

		onTrack = new boolean[PLAY_W*PLAY_H];
		segment = new short[PLAY_W*PLAY_H];
		image = new BufferedImage(PLAY_W, PLAY_H, BufferedImage.TYPE_INT_RGB);
		paint(buildHints());
	}

	/*
	 * CONTROL POINTS
	 */

	private double[][] buildControl() {
		int count = UtilRandom.randomInt(CONTROL_MIN, CONTROL_MAX);
		double[] radius = new double[count];
		radius[0] = UtilRandom.randomDouble(RADIUS_MIN, RADIUS_MAX);
		for(int i=1;i<count;i++) {
			double next = radius[i-1]+UtilRandom.randomDouble(-RADIUS_JUMP, RADIUS_JUMP);
			radius[i] = Math.min(Math.max(next, RADIUS_MIN), RADIUS_MAX);
		}
		radius[count-1] = (radius[count-1]+radius[0])/2;

		double[][] control = new double[count][2];
		for(int i=0;i<count;i++) {
			double angle = 2*Math.PI*i/count;
			control[i][0] = CENTER_X+radius[i]*Math.cos(angle);
			control[i][1] = CENTER_Y+radius[i]*Math.sin(angle);
		}
		return control;
	}

	private double[][] buildCenterline(double[][] control) {
		int count = control.length;
		int total = count*SUBDIVISION;
		double[] px = new double[total];
		double[] py = new double[total];

		int k = 0;
		for(int i=0;i<count;i++) {
			double[] p0 = control[(i-1+count)%count];
			double[] p1 = control[i];
			double[] p2 = control[(i+1)%count];
			double[] p3 = control[(i+2)%count];
			for(int s=0;s<SUBDIVISION;s++) {
				double t = s/(double)SUBDIVISION;
				px[k] = catmull(p0[0], p1[0], p2[0], p3[0], t);
				py[k] = catmull(p0[1], p1[1], p2[1], p3[1], t);
				k++;
			}
		}
		return new double[][] {px, py};
	}

	private static double catmull(double a, double b, double c, double d, double t) {
		double t2 = t*t;
		double t3 = t2*t;
		return 0.5*((2*b)+(-a+c)*t+(2*a-5*b+4*c-d)*t2+(-a+3*b-3*c+d)*t3);
	}

	/*
	 * MASK AND IMAGE
	 */

	private short[] buildHints() {
		int cols = PLAY_W/CELL+1;
		int rows = PLAY_H/CELL+1;
		short[] hints = new short[cols*rows];
		for(int r=0;r<rows;r++) {
			for(int c=0;c<cols;c++) {
				double x = c*CELL;
				double y = r*CELL;
				int best = 0;
				double bestDist = Double.MAX_VALUE;
				for(int i=0;i<n;i++) {
					double d = distanceToSegment(x, y, i);
					if(d<bestDist) { bestDist = d; best = i; }
				}
				hints[r*cols+c] = (short)best;
			}
		}
		return hints;
	}

	private void paint(short[] hints) {
		int cols = PLAY_W/CELL+1;
		for(int y=0;y<PLAY_H;y++) {
			for(int x=0;x<PLAY_W;x++) {
				int hint = hints[(y/CELL)*cols+(x/CELL)];
				int best = hint;
				double bestDist = Double.MAX_VALUE;
				for(int o=-HINT_WINDOW;o<=HINT_WINDOW;o++) {
					int i = (hint+o+n)%n;
					double d = distanceToSegment(x, y, i);
					if(d<bestDist) { bestDist = d; best = i; }
				}
				int idx = y*PLAY_W+x;
				onTrack[idx] = bestDist<=HALF_WIDTH;
				segment[idx] = (short)best;
				image.setRGB(x, y, color(x, y, bestDist, best));
			}
		}
	}

	private int color(int x, int y, double dist, int seg) {
		if(dist>HALF_WIDTH+SHOULDER) return COLOR_GRASS.getRGB();
		if(dist>HALF_WIDTH) return COLOR_SHOULDER.getRGB();
		if(dist>HALF_WIDTH-KERB_WIDTH) return (seg/2)%2==0 ? COLOR_KERB_A.getRGB() : COLOR_KERB_B.getRGB();
		if(seg==0) return ((x/7)+(y/7))%2==0 ? COLOR_START_A.getRGB() : COLOR_START_B.getRGB();
		if(dist<1.6 && (seg/3)%2==0) return COLOR_MIDLINE.getRGB();
		return COLOR_ROAD.getRGB();
	}

	private double distanceToSegment(double px, double py, int i) {
		double ax = cx[i];
		double ay = cy[i];
		double bx = cx[(i+1)%n];
		double by = cy[(i+1)%n];
		double dx = bx-ax;
		double dy = by-ay;
		double len = dx*dx+dy*dy;
		double t = len==0 ? 0 : ((px-ax)*dx+(py-ay)*dy)/len;
		if(t<0) t = 0;
		if(t>1) t = 1;
		double qx = ax+t*dx;
		double qy = ay+t*dy;
		return Math.hypot(px-qx, py-qy);
	}

	/*
	 * QUERIES
	 */

	public boolean onTrack(double x, double y) {
		int ix = (int)x;
		int iy = (int)y;
		if(ix<0 || iy<0 || ix>=PLAY_W || iy>=PLAY_H) return false;
		return onTrack[iy*PLAY_W+ix];
	}

	public int segmentAt(double x, double y) {
		int ix = (int)x;
		int iy = (int)y;
		if(ix<0 || iy<0 || ix>=PLAY_W || iy>=PLAY_H) return -1;
		return segment[iy*PLAY_W+ix];
	}

	public double rayDistance(double x, double y, double angle) {
		double dx = Math.cos(angle)*RAY_STEP;
		double dy = Math.sin(angle)*RAY_STEP;
		double px = x;
		double py = y;
		for(double d=0;d<RAY_RANGE;d+=RAY_STEP) {
			px += dx;
			py += dy;
			if(!onTrack(px, py)) return d;
		}
		return RAY_RANGE;
	}

	/*
	 * ACCESSORS
	 */

	public int count() {return n;}
	public double pointX(int i) {return cx[i];}
	public double pointY(int i) {return cy[i];}
	public BufferedImage image() {return image;}

	public double startX() {return cx[0];}
	public double startY() {return cy[0];}

	public double startAngle() {
		return Math.atan2(cy[1]-cy[0], cx[1]-cx[0]);
	}
}
