package gus.game5.main.neuro;

import gus.game5.core.util.UtilRandom;

public class NeuralNet {

	private final int inputs;
	private final int hidden;
	private final int outputs;

	private final double[] w;
	private final double[] buffer;

	private NeuralNet(int inputs, int hidden, int outputs, double[] w) {
		this.inputs = inputs;
		this.hidden = hidden;
		this.outputs = outputs;
		this.w = w;
		this.buffer = new double[hidden];
	}

	/*
	 * BUILD
	 */

	public static int weightCount(int inputs, int hidden, int outputs) {
		return hidden*(inputs+1)+outputs*(hidden+1);
	}

	public static NeuralNet random(int inputs, int hidden, int outputs, double amplitude) {
		int size = weightCount(inputs, hidden, outputs);
		double[] w = new double[size];
		for(int i=0;i<size;i++) w[i] = UtilRandom.randomDouble(-amplitude, amplitude);
		return new NeuralNet(inputs, hidden, outputs, w);
	}

	public NeuralNet copy() {
		return new NeuralNet(inputs, hidden, outputs, w.clone());
	}

	public static NeuralNet cross(NeuralNet a, NeuralNet b) {
		double[] w = new double[a.w.length];
		int cut = UtilRandom.randomInt(w.length);
		for(int i=0;i<w.length;i++) w[i] = i<cut ? a.w[i] : b.w[i];
		return new NeuralNet(a.inputs, a.hidden, a.outputs, w);
	}

	public NeuralNet mutate(double rate, double amplitude) {
		for(int i=0;i<w.length;i++) {
			if(UtilRandom.randomDouble(0.0, 1.0)<rate) w[i] += amplitude*gauss();
		}
		return this;
	}

	/*
	 * COMPUTE
	 */

	public void compute(double[] in, double[] out) {
		int split = hidden*(inputs+1);
		for(int h=0;h<hidden;h++) {
			int base = h*(inputs+1);
			double sum = w[base+inputs];
			for(int i=0;i<inputs;i++) sum += w[base+i]*in[i];
			buffer[h] = Math.tanh(sum);
		}
		for(int o=0;o<outputs;o++) {
			int base = split+o*(hidden+1);
			double sum = w[base+hidden];
			for(int h=0;h<hidden;h++) sum += w[base+h]*buffer[h];
			out[o] = Math.tanh(sum);
		}
	}

	/*
	 * GAUSS
	 */

	private static double gauss() {
		double u = UtilRandom.randomDouble(0.0001, 0.9999);
		double v = UtilRandom.randomDouble(0.0, 1.0);
		return Math.sqrt(-2*Math.log(u))*Math.cos(2*Math.PI*v);
	}
}
