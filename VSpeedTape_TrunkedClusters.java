import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.util.*;
import java.util.List;

//VSPEEDCLUSTERS 
public class VSpeedTape_TrunkedClusters {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(VSpeedTape_TrunkedClusters::createAndShow);
    }

    private static void createAndShow() {
        JFrame f = new JFrame("V-Speed Tape — Trunked Clusters (abs gap ≤ 5 kt)");
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        AirspeedTapePanel tape = new AirspeedTapePanel();
        tape.setPreferredSize(new Dimension(820, 720));

        // Controls
        JSlider ias = new JSlider(60, 220, 170);
        ias.setPaintTicks(true);
        ias.setMajorTickSpacing(10);
        ias.setMinorTickSpacing(5);
        ias.addChangeListener(e -> tape.setIAS(ias.getValue()));

        JButton tight = new JButton("Tight Cluster (≤5 kt)");
        tight.addActionListener(e -> tape.forceTightClusterAroundIAS());

        JButton spread = new JButton("Spread Out");
        spread.addActionListener(e -> tape.spreadOut());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(new JLabel("IAS"));
        controls.add(ias);
        controls.add(tight);
        controls.add(spread);

        f.add(controls, BorderLayout.NORTH);
        f.add(tape, BorderLayout.CENTER);
        f.pack();
        f.setLocationRelativeTo(null);
        f.setVisible(true);
    }

    static class AirspeedTapePanel extends JPanel {
       
        private static final int PADDING   = 16;
        private static final int RAIL_X    = 120;
        private static final int TICK_HALF = 7;

        
        private static final int SCALE_TICK = 10;
        private static final double PX_PER_KT = 3.0;


        private static final int COL_NEAR_X = 235;  // for singles
        private static final int COL_FAR_X  = 480;  // far spine for clusters
        private static final int STUB_LEN   = 16;
        private static final int BRANCH_GAP = 8;

        
        private static final int ROW_TOP_PAD  = 8;
        private static final int ROW_BOT_PAD  = 8;

  
        private static final int CLUSTER_ADJ_GAP_KTS = 5; // |Δkts| ≤ 5 joins items


        private int currentIAS = 170;
        private final List<VSpeed> vSpeeds = new ArrayList<>();

    
        private final Font labelFont = new Font("SansSerif", Font.BOLD, 14);
        private final Font tapeFont  = new Font("SansSerif", Font.PLAIN, 12);

        AirspeedTapePanel() {
            setBackground(new Color(16, 18, 22));
            spreadOut();
            new Timer(33, e -> repaint()).start();
        }

        void setIAS(int ias) { currentIAS = ias; repaint(); }

        // Somewhat of a demo build lol
        void forceTightClusterAroundIAS() {
            int mid = currentIAS;

            vSpeeds.clear();
           
            vSpeeds.add(new VSpeed("V6", mid - 50)); 
            vSpeeds.add(new VSpeed("V5", mid + 50)); 

            // cluster chain (abs gaps: 3,2,5) → ONE cluster
            vSpeeds.add(new VSpeed("V1", mid - 3));  
            vSpeeds.add(new VSpeed("V2", mid + 0));  
            vSpeeds.add(new VSpeed("V3", mid + 2));  
            vSpeeds.add(new VSpeed("V4", mid + 7));  

            repaint();
        }

        
        void spreadOut() {
            int b = currentIAS;
            vSpeeds.clear();
            vSpeeds.add(new VSpeed("V1", b - 30));
            vSpeeds.add(new VSpeed("V2", b - 12));
            vSpeeds.add(new VSpeed("VR", b + 6));
            vSpeeds.add(new VSpeed("VREF", b + 22));
            vSpeeds.add(new VSpeed("VAPP", b + 38));
            vSpeeds.add(new VSpeed("VFE", b + 62));
            repaint();
        }

        private int ktsToY(double kts) {
            int centerY = getHeight()/2;
            double dy = (kts - currentIAS) * PX_PER_KT;
            return (int)Math.round(centerY - dy);
        }

        @Override
        protected void paintComponent(Graphics gRaw) {
            super.paintComponent(gRaw);
            Graphics2D g = (Graphics2D) gRaw.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            drawTape(g);

           
            for (VSpeed v : vSpeeds) v.bugY = ktsToY(v.kts);
            vSpeeds.sort(Comparator.comparingInt(v -> v.bugY));

         
            List<List<VSpeed>> blocks = clusterByAdjacentAbsGap(vSpeeds, CLUSTER_ADJ_GAP_KTS);

            g.setFont(labelFont);
            drawBugs(g);

           
            for (List<VSpeed> b : blocks) if (b.size() > 1) drawCluster(g, b);
            for (List<VSpeed> b : blocks) if (b.size() == 1) drawSingles(g, b);

            g.dispose();
        }

        private void drawTape(Graphics2D g) {
            int h = getHeight();

            
            g.setColor(new Color(200,200,200));
            g.fillRect(RAIL_X - 1, PADDING, 2, h - 2*PADDING);

           
            g.setFont(tapeFont);
            g.setColor(new Color(180,180,180));
            int base = currentIAS - (currentIAS % SCALE_TICK);
            for (int k = base - 100; k <= base + 100; k += SCALE_TICK) {
                int y = ktsToY(k);
                if (y < PADDING || y > h - PADDING) continue;
                g.drawLine(RAIL_X - 12, y, RAIL_X + 12, y);
                String txt = Integer.toString(k);
                int w = g.getFontMetrics().stringWidth(txt);
                g.drawString(txt, RAIL_X - 16 - w, y + g.getFontMetrics().getAscent()/2 - 2);
            }

            // IAS pointer
            int y = ktsToY(currentIAS);
            Polygon p = new Polygon(new int[]{RAIL_X - 24, RAIL_X - 6, RAIL_X - 6},
                                    new int[]{y, y - 8, y + 8}, 3);
            g.setColor(new Color(90,200,255));
            g.fill(p);

            
            g.setColor(new Color(70, 90, 110, 110));
            g.drawLine(COL_NEAR_X, PADDING, COL_NEAR_X, h - PADDING);
            g.setColor(new Color(70, 110, 90, 110));
            g.drawLine(COL_FAR_X, PADDING, COL_FAR_X, h - PADDING);
        }

        private void drawBugs(Graphics2D g) {
            g.setStroke(new BasicStroke(2f));
            for (VSpeed v : vSpeeds) {
                int y = v.bugY;
                if (y < PADDING || y > getHeight() - PADDING) continue;
                g.setColor(new Color(255,200,80));
                g.drawLine(RAIL_X - TICK_HALF, y, RAIL_X + TICK_HALF, y);
                g.setColor(new Color(255,200,80,90));
                g.fillOval(RAIL_X - 3, y - 3, 6, 6);
            }
        }

        private void drawSingles(Graphics2D g, List<VSpeed> items) {
            FontMetrics fm = g.getFontMetrics();
            int ascent = fm.getAscent();

            final int x0 = RAIL_X + TICK_HALF + BRANCH_GAP;
            final int x1 = COL_NEAR_X;

            g.setColor(new Color(230,230,235));
            g.setStroke(new BasicStroke(2f));

            for (VSpeed v : items) {
                int y = v.bugY;
                g.drawLine(x0, y, x1, y);
                g.setColor(new Color(245,245,250));
                g.drawString(v.code + " " + v.kts, x1 + STUB_LEN, y + ascent/2 - 1);
                g.setColor(new Color(230,230,235));
            }
        }

       
        private void drawCluster(Graphics2D g, List<VSpeed> block) {
            FontMetrics fm = g.getFontMetrics();
            int ascent = fm.getAscent();
            int rowH   = fm.getHeight();
            int minSep = rowH + 6; // bump to +8 if you want more air

            
            int midIdx = block.size() / 2;
            int trunkY = block.get(midIdx).bugY;

            
            int topLimit = PADDING + ROW_TOP_PAD + rowH/2;
            int botLimit = getHeight() - PADDING - ROW_BOT_PAD - rowH/2;

            int n = block.size();
            int[] slot = new int[n];
            for (int i = 0; i < n; i++) slot[i] = trunkY + (i - midIdx) * minSep;

           
            int shiftUp = Math.max(0, topLimit - slot[0]);
            int shiftDn = Math.max(0, slot[n - 1] - botLimit);
            int shift = shiftUp - shiftDn;
            if (shift != 0) for (int i = 0; i < n; i++) slot[i] += shift;

          
            final int x0 = RAIL_X + TICK_HALF + BRANCH_GAP;
            final int TRUNK_END_GAP = 3;

            g.setStroke(new BasicStroke(2f));
            g.setColor(new Color(230,230,235));
            g.drawLine(x0, trunkY, COL_FAR_X - TRUNK_END_GAP, trunkY);

            
            int minY = trunkY, maxY = trunkY;
            for (int y : slot) { minY = Math.min(minY, y); maxY = Math.max(maxY, y); }
            g.drawLine(COL_FAR_X, minY, COL_FAR_X, maxY);

          
            for (int i = 0; i < n; i++) {
                int yS = slot[i];
                VSpeed v = block.get(i);
                g.drawLine(COL_FAR_X, yS, COL_FAR_X + STUB_LEN, yS);
                g.setColor(new Color(245,245,250));
                g.drawString(v.code + " " + v.kts, COL_FAR_X + STUB_LEN, yS + ascent/2 - 1);
                g.setColor(new Color(230,230,235));
            }
        }

        // For the adjacent bois 
        private static List<List<VSpeed>> clusterByAdjacentAbsGap(List<VSpeed> sortedByY, int maxAbsGapKts) {
            List<List<VSpeed>> out = new ArrayList<>();
            if (sortedByY.isEmpty()) return out;

            List<VSpeed> cur = new ArrayList<>();
            cur.add(sortedByY.get(0));

            for (int i = 1; i < sortedByY.size(); i++) {
                VSpeed prev = sortedByY.get(i - 1);
                VSpeed v    = sortedByY.get(i);
                int gapAbs  = Math.abs(v.kts - prev.kts);  
                if (gapAbs <= maxAbsGapKts) {
                    cur.add(v);                 
                } else {
                    out.add(cur);               // split
                    cur = new ArrayList<>();
                    cur.add(v);
                }
            }
            out.add(cur);
            return out;
        }

        private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
    }

    
    static class VSpeed {
        final String code;
        int kts;
        int bugY; // compute each frame???
        VSpeed(String code, int kts) { this.code = code; this.kts = kts; }
    }
}
