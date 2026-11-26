package gus.game5.main.creature;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;

import gus.game5.core.features.g.G;

public class CreatureInspectorFrame extends JFrame {
	private static final long serialVersionUID = 1L;

	private static final int HISTORY_MAX = 300;
	private static final int REFRESH_MS = 200;

	private final G<List<Creature>> creaturesSupplier;
	private final CreatureTableModel tableModel = new CreatureTableModel();
	private final JTable table = new JTable(tableModel);
	private final DetailPanel detailPanel = new DetailPanel();
	private final HistoryChartPanel chartPanel = new HistoryChartPanel();
	private final NetworkPanel networkPanel = new NetworkPanel();
	private final Deque<double[]> history = new ArrayDeque<>();

	private Creature selected;

	public CreatureInspectorFrame(G<List<Creature>> creaturesSupplier) {
		super("Inspecteur des creatures");
		this.creaturesSupplier = creaturesSupplier;

		table.setDefaultRenderer(Object.class, new ColorAwareCellRenderer());
		table.setRowHeight(22);
		table.getSelectionModel().addListSelectionListener(e -> onRowSelected());

		JPanel viewTab = new JPanel(new BorderLayout());
		viewTab.add(detailPanel, BorderLayout.NORTH);
		viewTab.add(chartPanel, BorderLayout.CENTER);

		JTabbedPane tabs = new JTabbedPane();
		tabs.addTab("Vue", viewTab);
		tabs.addTab("Reseau de neurones", networkPanel);

		JPanel content = new JPanel(new BorderLayout());
		content.add(new JScrollPane(table), BorderLayout.WEST);
		content.add(tabs, BorderLayout.CENTER);
		setContentPane(content);

		setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
		setSize(980, 560);
		setLocationByPlatform(true);

		Timer timer = new Timer(REFRESH_MS, e -> refresh());
		addWindowListener(new WindowAdapter() {
			public void windowClosed(WindowEvent e) {
				timer.stop();
			}
		});
		timer.start();

		refresh();
	}

	private void onRowSelected() {
		int row = table.getSelectedRow();
		if(row<0) return;

		Creature creature = tableModel.creatureAt(row);
		if(creature!=selected) {
			selected = creature;
			history.clear();
		}
	}

	private void refresh() {
		List<Creature> creatures = creaturesSupplier.g();
		tableModel.setCreatures(creatures);

		if(selected==null) {
			detailPanel.clear();
			networkPanel.update(null, false);
			chartPanel.setHistory(history);
			return;
		}

		boolean alive = creatures.contains(selected);
		if(alive) {
			int row = creatures.indexOf(selected);
			table.getSelectionModel().setSelectionInterval(row, row);

			double avgAffinity = averageAffinity(selected, creatures);
			history.addLast(new double[] {selected.getEnergy(), selected.getHealth(), avgAffinity});
			if(history.size()>HISTORY_MAX) history.removeFirst();
		}

		detailPanel.update(selected, creatures, alive);
		networkPanel.update(selected, alive);
		chartPanel.setHistory(history);
	}

	private double averageAffinity(Creature creature, List<Creature> creatures) {
		double sum = 0;
		int count = 0;
		for(Creature other : creatures) {
			if(other==creature) continue;
			sum += creature.getAffinity(other);
			count++;
		}
		return count>0 ? sum/count : 0;
	}

	/*
	 * TABLE MODEL
	 */

	private static class CreatureTableModel extends AbstractTableModel {
		private static final long serialVersionUID = 1L;
		private static final String[] COLUMNS = {"Id", "Couleur", "Action", "Energie", "Sante", "Repro CD", "Attaque CD"};

		private List<Creature> creatures = List.of();

		void setCreatures(List<Creature> creatures) {
			this.creatures = creatures;
			fireTableDataChanged();
		}

		Creature creatureAt(int row) {
			return creatures.get(row);
		}

		public int getRowCount() {
			return creatures.size();
		}

		public int getColumnCount() {
			return COLUMNS.length;
		}

		public String getColumnName(int col) {
			return COLUMNS[col];
		}

		public Object getValueAt(int row, int col) {
			Creature c = creatures.get(row);
			switch(col) {
				case 0: return c.getId();
				case 1: return c.getColor();
				case 2: return c.getCurrentAction();
				case 3: return Math.round(c.getEnergy());
				case 4: return Math.round(c.getHealth());
				case 5: return c.getReproCooldown();
				case 6: return c.getAttackCooldown();
				default: return null;
			}
		}
	}

	private static class ColorAwareCellRenderer extends JLabel implements TableCellRenderer {
		private static final long serialVersionUID = 1L;

		ColorAwareCellRenderer() {
			setOpaque(true);
		}

		public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
			if(value instanceof Color) {
				setText("");
				setBackground((Color) value);
			}
			else {
				setText(value!=null ? value.toString() : "");
				setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
				setForeground(isSelected ? table.getSelectionForeground() : table.getForeground());
			}
			return this;
		}
	}

	/*
	 * DETAIL PANEL
	 */

	private static class DetailPanel extends JPanel {
		private static final long serialVersionUID = 1L;

		private final JLabel titleLabel = new JLabel(" ");
		private final JLabel traitsLabel = new JLabel(" ");
		private final JLabel stateLabel = new JLabel(" ");
		private final JLabel affinityLabel = new JLabel(" ");

		DetailPanel() {
			super(new java.awt.GridLayout(4, 1));
			add(titleLabel);
			add(traitsLabel);
			add(stateLabel);
			add(affinityLabel);
		}

		void clear() {
			titleLabel.setText("Aucune creature selectionnee");
			traitsLabel.setText(" ");
			stateLabel.setText(" ");
			affinityLabel.setText(" ");
		}

		void update(Creature creature, List<Creature> creatures, boolean alive) {
			String status = alive ? "" : " [DECEDEE - dernier etat connu]";
			titleLabel.setText("Creature #" + creature.getId() + status);

			double speed = creature.getGenome().getSpeed();
			double agility = Math.toDegrees(creature.getGenome().getAgility());
			traitsLabel.setText(String.format("Vitesse heritee : %.2f   Agilite heritee : %.1f deg/tick", speed, agility));

			Creature salient = creature.getLastSalient();
			String salientText = salient!=null ? "#" + salient.getId() : "aucune";
			stateLabel.setText("Signal : " + creature.getCurrentSignal() + "   Creature saillante : " + salientText);

			StringBuilder sb = new StringBuilder("<html>Affinites : ");
			boolean any = false;
			for(Creature other : creatures) {
				if(other==creature) continue;
				sb.append(any ? ", " : "").append("#").append(other.getId()).append("=").append(String.format("%.2f", creature.getAffinity(other)));
				any = true;
			}
			if(!any) sb.append("aucun congenere vivant");
			sb.append("</html>");
			affinityLabel.setText(sb.toString());
		}
	}

	/*
	 * NETWORK PANEL
	 */

	private static class NetworkPanel extends JPanel {
		private static final long serialVersionUID = 1L;

		private static final String[] PERCEPTION_IN = {"Dist. nourriture", "Cos nourriture", "Sin nourriture", "Signal mur", "Densite voisins", "Dist. voisin proche"};
		private static final String[] PERCEPTION_OUT = {"Signal nourriture", "Signal mur", "Pression sociale"};
		private static final String[] DANGER_IN = {"Proximite", "Agitation", "Affinite"};
		private static final String[] DANGER_OUT = {"Danger/opportunite"};
		private static final String[] COMM_IN = {"Energie", "Sante", "Pression sociale", "Score saillant"};
		private static final String[] COMM_OUT = {"Calme", "Alerte", "Hostile"};
		private static final String[] DECISION_IN = {"Energie", "Sante", "Pression sociale", "Signal nourriture", "Signal mur", "Score saillant", "Signal recu", "Affinite saillante"};
		private static final String[] DECISION_OUT = {"Approcher", "Fuir", "Cooperer", "Attaquer", "Repos"};

		private final JLabel statusLabel = new JLabel("Aucune creature selectionnee");
		private final JPanel layersPanel = new JPanel();
		private final NeuralLayerPanel perception = new NeuralLayerPanel("Perception", Genome.PERCEPTION_OFFSET, Genome.PERCEPTION_INPUTS, Genome.PERCEPTION_OUTPUTS, PERCEPTION_IN, PERCEPTION_OUT);
		private final NeuralLayerPanel danger = new NeuralLayerPanel("Danger / opportunite", Genome.DANGER_OFFSET, Genome.DANGER_INPUTS, Genome.DANGER_OUTPUTS, DANGER_IN, DANGER_OUT);
		private final NeuralLayerPanel comm = new NeuralLayerPanel("Communication", Genome.COMM_OFFSET, Genome.COMM_INPUTS, Genome.COMM_OUTPUTS, COMM_IN, COMM_OUT);
		private final NeuralLayerPanel decision = new NeuralLayerPanel("Decision", Genome.DECISION_OFFSET, Genome.DECISION_INPUTS, Genome.DECISION_OUTPUTS, DECISION_IN, DECISION_OUT);

		NetworkPanel() {
			super(new BorderLayout());
			layersPanel.setLayout(new BoxLayout(layersPanel, BoxLayout.Y_AXIS));
			layersPanel.add(perception);
			layersPanel.add(danger);
			layersPanel.add(comm);
			layersPanel.add(decision);

			add(statusLabel, BorderLayout.NORTH);
			add(new JScrollPane(layersPanel), BorderLayout.CENTER);
		}

		void update(Creature creature, boolean alive) {
			if(creature==null) {
				statusLabel.setText("Aucune creature selectionnee");
				layersPanel.setVisible(false);
				return;
			}

			statusLabel.setText(alive ? "Creature #" + creature.getId()
					: "Creature #" + creature.getId() + " [DECEDEE - dernier etat connu]");
			layersPanel.setVisible(true);

			double[] genes = creature.getGenome().getGenes();
			double[] learned = creature.getBrain().getLearned();
			perception.update(genes, learned);
			danger.update(genes, learned);
			comm.update(genes, learned);
			decision.update(genes, learned);
		}
	}

	/*
	 * NEURAL LAYER PANEL
	 */

	private static class NeuralLayerPanel extends JPanel {
		private static final long serialVersionUID = 1L;

		private final int offset;
		private final int inputs;
		private final int outputs;
		private final JLabel[][] cells;

		NeuralLayerPanel(String title, int offset, int inputs, int outputs, String[] inLabels, String[] outLabels) {
			super(new java.awt.GridLayout(outputs+1, inputs+2, 2, 2));
			this.offset = offset;
			this.inputs = inputs;
			this.outputs = outputs;
			setBorder(BorderFactory.createTitledBorder(title));

			add(new JLabel());
			for(int i=0;i<inputs;i++) add(headerLabel(inLabels[i]));
			add(headerLabel("Biais"));

			cells = new JLabel[outputs][inputs+1];
			for(int o=0;o<outputs;o++) {
				add(headerLabel(outLabels[o]));
				for(int i=0;i<=inputs;i++) {
					JLabel cell = new JLabel("", SwingConstants.CENTER);
					cell.setOpaque(true);
					cells[o][i] = cell;
					add(cell);
				}
			}
		}

		private JLabel headerLabel(String text) {
			JLabel label = new JLabel(text, SwingConstants.CENTER);
			label.setFont(label.getFont().deriveFont(10f));
			return label;
		}

		void update(double[] genes, double[] learned) {
			for(int o=0;o<outputs;o++) {
				int base = offset + o*(inputs+1);
				for(int i=0;i<=inputs;i++) {
					double value = genes[base+i] + learned[base+i];
					JLabel cell = cells[o][i];
					cell.setText(String.format("%.2f", value));
					cell.setBackground(weightColor(value));
				}
			}
		}

		private Color weightColor(double value) {
			int alpha = (int) Math.min(255, 40+Math.abs(value)*140);
			return value>=0 ? new Color(60, 180, 90, alpha) : new Color(200, 70, 70, alpha);
		}
	}

	/*
	 * HISTORY CHART PANEL
	 */

	private static class HistoryChartPanel extends JPanel {
		private static final long serialVersionUID = 1L;

		private Deque<double[]> history = new ArrayDeque<>();

		HistoryChartPanel() {
			setPreferredSize(new Dimension(500, 220));
			setBackground(Color.WHITE);
		}

		void setHistory(Deque<double[]> history) {
			this.history = history;
			repaint();
		}

		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			if(history.size()<2) return;

			Graphics2D g2 = (Graphics2D) g;
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

			int w = getWidth();
			int h = getHeight();
			int n = history.size();
			double stepX = n>1 ? (double) w/(n-1) : 0;

			g2.setColor(Color.ORANGE);
			drawSeries(g2, w, h, stepX, 0, 0, 100);
			g2.setColor(Color.RED);
			drawSeries(g2, w, h, stepX, 1, 0, 100);
			g2.setColor(Color.BLUE);
			drawSeries(g2, w, h, stepX, 2, -1, 1);

			g2.setColor(Color.DARK_GRAY);
			g2.drawString("Energie (orange) / Sante (rouge) / Affinite moy. (bleu)", 8, 14);
		}

		private void drawSeries(Graphics2D g2, int w, int h, double stepX, int index, double min, double max) {
			int x0 = -1;
			int y0 = 0;
			double x = 0;
			for(double[] point : history) {
				int y = toY(point[index], h, min, max);
				if(x0>=0) g2.drawLine(x0, y0, (int) x, y);
				x0 = (int) x;
				y0 = y;
				x += stepX;
			}
		}

		private int toY(double value, int h, double min, double max) {
			double ratio = (value-min)/(max-min);
			ratio = Math.max(0, Math.min(1, ratio));
			return (int) (h-8-ratio*(h-28));
		}
	}
}
