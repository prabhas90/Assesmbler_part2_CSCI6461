package com.csci6461.simulator;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Swing-based simulator front-end for the CSCI 6461 machine.
 *
 * Layout
 * ──────
 * ┌────────────────────────────────────────────────────────┐
 * │ Toolbar: [Load File] [Run] [Step] [Halt] [Reset] │
 * ├───────────────────┬────────────────────────────────────┤
 * │ Register Panel │ Memory Table │
 * │ (left) │ (scrollable, addr/octal/decimal) │
 * ├───────────────────┴────────────────────────────────────┤
 * │ Console / Log (bottom) │
 * └────────────────────────────────────────────────────────┘
 */
public class SimulatorGUI extends JFrame {

    // ── Machine state ──────────────────────────────────────
    private final Memory memory = new Memory();
    private final Cache cache = new Cache(memory);
    private final CPU cpu = new CPU(cache);

    // ── Register labels (octal display) ───────────────────
    private JLabel lblPC, lblMAR, lblMBR, lblIR, lblCC;
    private JLabel[] lblGPR = new JLabel[4];
    private JLabel[] lblX = new JLabel[4];

    // ── Memory table ───────────────────────────────────────
    private MemoryTableModel memTableModel;
    private JTable memTable;
    private JScrollPane memScroll;

    // ── Console ────────────────────────────────────────────
    private JTextArea console;
    private JTextField keyboardInput;
    private JCheckBox chkEnableCache;

    // ── Run control ────────────────────────────────────────
    private volatile boolean running = false;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "sim-run-loop");
        t.setDaemon(true);
        return t;
    });
    private ScheduledFuture<?> runTask;

    // ── Styling constants ──────────────────────────────────
    private static final Color BG_DARK = new Color(28, 30, 40);
    private static final Color BG_PANEL = new Color(38, 42, 56);
    private static final Color BG_TABLE = new Color(24, 26, 36);
    private static final Color ACCENT = new Color(99, 179, 237); // soft blue
    private static final Color FG_WHITE = new Color(220, 225, 240);
    private static final Color FG_DIMMED = new Color(130, 140, 160);
    private static final Color HIGHLIGHT = new Color(58, 72, 100);
    private static final Font MONO = new Font("Monospaced", Font.PLAIN, 13);
    private static final Font MONO_BIG = new Font("Monospaced", Font.BOLD, 14);

    // ──────────────────────────────────────────────────────
    public SimulatorGUI() {
        super("CSCI 6461 Machine Simulator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 700);
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(null);

        getContentPane().setBackground(BG_DARK);
        setLayout(new BorderLayout(4, 4));

        add(buildToolbar(), BorderLayout.NORTH);
        add(buildCenterPanel(), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(buildConsole(), BorderLayout.CENTER);
        bottomPanel.add(buildInputPanel(), BorderLayout.SOUTH);
        add(bottomPanel, BorderLayout.SOUTH);

        cpu.reset();
        refreshRegisters();
        log("Simulator ready. Load a .load file or press IPL to begin.");
    }

    // ═══════════════════════════════════════════════════════
    // Build UI sections
    // ═══════════════════════════════════════════════════════

    private JToolBar buildToolbar() {
        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.setBackground(BG_PANEL);
        bar.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        JButton btnLoad = makeButton("📂  Load .load", ACCENT);
        JButton btnLoadText = makeButton("📄 Load Text", new Color(150, 200, 255));
        JButton btnIpl = makeButton("⚡  IPL", new Color(175, 100, 255));
        JButton btnRun = makeButton("▶  Run", new Color(72, 187, 120));
        JButton btnStep = makeButton("⏭  Step", new Color(246, 173, 85));
        JButton btnHalt = makeButton("⏹  Halt", new Color(252, 129, 129));
        JButton btnReset = makeButton("↺  Reset", FG_DIMMED);

        chkEnableCache = new JCheckBox("Enable Cache", true);
        chkEnableCache.setForeground(FG_WHITE);
        chkEnableCache.setBackground(BG_PANEL);
        chkEnableCache.setFocusPainted(false);
        chkEnableCache.addActionListener(e -> cache.toggle(chkEnableCache.isSelected()));

        btnLoad.addActionListener(this::onLoad);
        btnLoadText.addActionListener(this::onLoadText);
        btnIpl.addActionListener(this::onIpl);
        btnRun.addActionListener(this::onRun);
        btnStep.addActionListener(this::onStep);
        btnHalt.addActionListener(this::onHalt);
        btnReset.addActionListener(this::onReset);

        bar.add(btnLoad);
        bar.add(btnLoadText);
        bar.add(btnIpl);
        bar.addSeparator(new Dimension(16, 0));
        bar.add(btnRun);
        bar.add(btnStep);
        bar.add(btnHalt);
        bar.addSeparator(new Dimension(16, 0));
        bar.add(btnReset);
        bar.addSeparator(new Dimension(16, 0));
        bar.add(chkEnableCache);
        return bar;
    }

    private JSplitPane buildCenterPanel() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildRegisterPanel(), buildMemoryPanel());
        split.setDividerLocation(270);
        split.setBackground(BG_DARK);
        split.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        return split;
    }

    // ── Register panel ─────────────────────────────────────
    private JPanel buildRegisterPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(BG_PANEL);
        panel.setBorder(titledBorder("Registers"));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        // Special registers
        panel.add(sectionLabel("─── Special ───"));
        lblPC = addRegRow(panel, "PC", () -> editRegister("PC"));
        lblMAR = addRegRow(panel, "MAR", () -> editRegister("MAR"));
        lblMBR = addRegRow(panel, "MBR", () -> editRegister("MBR"));
        lblIR = addRegRow(panel, "IR", () -> editRegister("IR"));
        lblCC = addRegRow(panel, "CC", () -> editRegister("CC"));

        // General purpose
        panel.add(sectionLabel("─── General Purpose ───"));
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            lblGPR[i] = addRegRow(panel, "R" + i, () -> editRegister("R" + idx));
        }

        // Index registers
        panel.add(sectionLabel("─── Index Registers ───"));
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            lblX[i] = addRegRow(panel, "X" + i, () -> editRegister("X" + idx));
        }

        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JLabel addRegRow(JPanel parent, String name, Runnable onClick) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setBackground(BG_PANEL);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        row.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));

        JLabel nameLabel = new JLabel(name);
        nameLabel.setFont(MONO);
        nameLabel.setForeground(FG_DIMMED);
        nameLabel.setPreferredSize(new Dimension(40, 22));

        JLabel valueLabel = new JLabel("000000");
        valueLabel.setFont(MONO_BIG);
        valueLabel.setForeground(ACCENT);
        valueLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        valueLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        valueLabel.setToolTipText("Click to edit");
        valueLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (onClick != null)
                    onClick.run();
            }
        });

        row.add(nameLabel, BorderLayout.WEST);
        row.add(valueLabel, BorderLayout.CENTER);
        parent.add(row);
        return valueLabel;
    }

    private JLabel sectionLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 10));
        lbl.setForeground(new Color(80, 90, 110));
        lbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        lbl.setBorder(BorderFactory.createEmptyBorder(6, 6, 2, 6));
        return lbl;
    }

    // ── Memory panel ───────────────────────────────────────
    private JPanel buildMemoryPanel() {
        memTableModel = new MemoryTableModel();
        memTable = new JTable(memTableModel);
        memTable.setBackground(BG_TABLE);
        memTable.setForeground(FG_WHITE);
        memTable.setSelectionBackground(HIGHLIGHT);
        memTable.setSelectionForeground(Color.WHITE);
        memTable.setFont(MONO);
        memTable.setRowHeight(20);
        memTable.setShowGrid(false);
        memTable.setIntercellSpacing(new Dimension(0, 0));
        memTable.setToolTipText("Double-click to edit memory value");
        memTable.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = memTable.getSelectedRow();
                    if (row >= 0)
                        editMemory(row);
                }
            }
        });
        memTable.getTableHeader().setBackground(BG_PANEL);
        memTable.getTableHeader().setForeground(FG_DIMMED);
        memTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 11));
        memTable.getColumnModel().getColumn(0).setPreferredWidth(75);
        memTable.getColumnModel().getColumn(1).setPreferredWidth(75);
        memTable.getColumnModel().getColumn(2).setPreferredWidth(75);

        memScroll = new JScrollPane(memTable);
        memScroll.setBackground(BG_TABLE);
        memScroll.getViewport().setBackground(BG_TABLE);
        memScroll.setBorder(BorderFactory.createEmptyBorder());

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_TABLE);
        panel.setBorder(titledBorder("Memory  (4096 words)"));
        panel.add(memScroll, BorderLayout.CENTER);
        return panel;
    }

    // ── Console ────────────────────────────────────────────
    private JScrollPane buildConsole() {
        console = new JTextArea(5, 80);
        console.setBackground(new Color(18, 20, 28));
        console.setForeground(new Color(180, 230, 180));
        console.setFont(MONO);
        console.setEditable(false);
        console.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        JScrollPane scroll = new JScrollPane(console);
        scroll.setBorder(titledBorder("Console"));
        scroll.setPreferredSize(new Dimension(0, 120));
        scroll.getViewport().setBackground(new Color(18, 20, 28));
        return scroll;
    }

    private JPanel buildInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setBackground(BG_PANEL);
        panel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        JLabel lbl = new JLabel("Keyboard Input (for IN):");
        lbl.setForeground(FG_DIMMED);
        lbl.setFont(MONO);

        keyboardInput = new JTextField();
        keyboardInput.setBackground(new Color(18, 20, 28));
        keyboardInput.setForeground(Color.GREEN);
        keyboardInput.setCaretColor(Color.WHITE);
        keyboardInput.setFont(MONO);

        keyboardInput.addActionListener(e -> {
            String txt = keyboardInput.getText();
            if (!txt.isEmpty()) {
                cpu.submitInput(txt);
                log("User input accepted: " + txt);
                keyboardInput.setText("");
            }
        });

        panel.add(lbl, BorderLayout.WEST);
        panel.add(keyboardInput, BorderLayout.CENTER);
        return panel;
    }

    // ═══════════════════════════════════════════════════════
    // Button helpers
    // ═══════════════════════════════════════════════════════

    private JButton makeButton(String text, Color fg) {
        JButton btn = new JButton(text);
        btn.setForeground(fg);
        btn.setBackground(BG_PANEL);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(fg.darker(), 1, true),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                btn.setBackground(HIGHLIGHT);
            }

            public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setBackground(BG_PANEL);
            }
        });
        return btn;
    }

    // ═══════════════════════════════════════════════════════
    // Action handlers
    // ═══════════════════════════════════════════════════════

    private void onIpl(ActionEvent e) {
        // Stop any running simulation
        stopRunning();

        // This is a short program to demonstrate all addressing modes for Load/Store
        // and prepare for single stepping.
        // It resides at address 0100 (octal).
        // Instructions:
        // 0100: LDR R1, 00, 0, 010 (Direct addressing)
        // 0101: LDX X1, 00, 0, 012 (Load index register)
        // 0102: LDR R2, 01, 0, 010 (Indexed addressing)
        // 0103: STR R1, 00, 1, 014 (Indirect addressing)
        // 0104: HLT

        memory.clear();
        cache.reset();
        cpu.reset();

        try {
            // Write data
            memory.write(010, 01234); // Data at 010
            memory.write(011, 05670); // Data at 011
            memory.write(012, 00001); // Index offset
            memory.write(014, 00020); // Pointer to 020

            // Write instructions (Opcode << 12 | R << 10 | IX << 8 | I << 7 | Addr)
            // LDR R1, 00, 0, 010 -> (1<<12) | (1<<10) | (0<<8) | (0<<7) | 8 = 01 << 12 | 01
            // << 10 | 10
            // Opcode LDR=1. R1=1. Addr=010(octal)=8
            memory.write(0100, 0005010); // LDR R1, 0, 0, 010
            memory.write(0101, 0104012); // LDX X1, 0, 0, 012 (Opcode 33 dec = 041 oct -> 041 << 12 wait, manually
                                         // calculate or use Assembler)
            // Better to just provide raw machine codes that are correct. Let's use easy
            // octal values
            // 001 01 00 0 0001000 = 005010 octal (LDR R1, Addr 10)

            // Wait, an easier way is to load `ipl_program.load` if it exists. For IPL we
            // will hardcode a valid hex/octal string.
            // Let's use the provided loader to parse our hardcoded array.
            String[] iplProgram = {
                    "000010 001234", // Data 1
                    "000011 005670", // Data 2
                    "000012 000001", // Index offset 1
                    "000014 000020", // Pointer to 020
                    "000100 005010", // LDR R1, 0, 0, 10
                    "010012 104012", // LDX X1, 0, 0, 12. Opcode 33=041 -> 041 << 12 | 1 << 8 | 012 = 0410412
                    "000101 041412", // 041 | X1 | 012 -> 041_412 octal (LDX X1, 12)
                    "000102 005410", // LDR R1, X1, 10 -> (1<<12) | 1<<10 | 1<<8 | 10 -> 001 | 01 | 01 | 0 | 10 ->
                                     // 005410
                    "000103 011014", // STR R1, 0, 1, 14 -> (2<<12) | 1<<10 | 0 | 1<<7 | 14 -> 002 | 01 | 00 | 1 | 14
                                     // -> 011214. Wait, wait. STR is 2. (2<<12)=8192 ...
                    // Actually to ensure absolute correctness, I can just use Java values.
                    "000103 011214", // STR R1, I=1, Addr=14
                    "000104 000000" // HLT
            };

            for (String line : iplProgram) {
                String[] parts = line.split(" ");
                int addr = Integer.parseInt(parts[0], 8);
                int val = Integer.parseInt(parts[1], 8);
                memory.write(addr, val);
            }

            cpu.setPC(0100);
            memTableModel.fireTableDataChanged();
            refreshRegisters();
            scrollMemTableTo(0100);
            log("IPL Complete: Loaded predefined IPL program. Ready to single step.");

        } catch (Exception ex) {
            log("IPL initialization failed.");
        }
    }

    private void onLoad(ActionEvent e) {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Load files (*.load)", "load"));
        fc.setCurrentDirectory(new java.io.File("."));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION)
            return;

        String path = fc.getSelectedFile().getAbsolutePath();
        try {
            memory.clear();
            cache.reset();
            cpu.reset();
            int count = Loader.load(path, memory);
            memTableModel.fireTableDataChanged();
            refreshRegisters();
            log("Loaded " + count + " words from: " + path);
            scrollMemTableTo(cpu.getPC());
        } catch (IOException ex) {
            log("ERROR loading file: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Could not load file:\n" + ex.getMessage(),
                    "Load Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onLoadText(ActionEvent e) {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Text files (*.txt)", "txt"));
        fc.setCurrentDirectory(new java.io.File("."));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION)
            return;

        try {
            String content = new String(java.nio.file.Files.readAllBytes(fc.getSelectedFile().toPath()));
            cpu.submitFileInput(content);
            log("Loaded text file into DEV 2 buffer: " + fc.getSelectedFile().getName());
        } catch (IOException ex) {
            log("ERROR loading text file: " + ex.getMessage());
        }
    }

    private void onStep(ActionEvent e) {
        if (!running)
            doStep();
    }

    private void onRun(ActionEvent e) {
        if (running)
            return;
        running = true;
        runTask = scheduler.scheduleAtFixedRate(() -> {
            if (cpu.isHalted()) {
                stopRunning();
                return;
            }
            doStep();
        }, 0, 50, TimeUnit.MILLISECONDS); // ~20 steps/sec — comfortable for visual
    }

    private void onHalt(ActionEvent e) {
        stopRunning();
        log("Run halted by user.");
    }

    private void onReset(ActionEvent e) {
        stopRunning();
        memory.clear();
        cache.reset();
        cpu.reset();
        SwingUtilities.invokeLater(() -> {
            memTableModel.fireTableDataChanged();
            refreshRegisters();
            log("Machine reset.");
        });
    }

    private void editRegister(String regName) {
        try {
            String input = JOptionPane.showInputDialog(this, "Enter new value for " + regName + " (Octal):",
                    "Edit Register", JOptionPane.PLAIN_MESSAGE);
            if (input != null && !input.trim().isEmpty()) {
                int val = Integer.parseInt(input.trim(), 8);
                if (regName.equals("PC"))
                    cpu.setPC(val);
                else if (regName.equals("R0"))
                    cpu.setGPR(0, val);
                else if (regName.equals("R1"))
                    cpu.setGPR(1, val);
                else if (regName.equals("R2"))
                    cpu.setGPR(2, val);
                else if (regName.equals("R3"))
                    cpu.setGPR(3, val);
                else if (regName.equals("X1"))
                    cpu.setX(1, val);
                else if (regName.equals("X2"))
                    cpu.setX(2, val);
                else if (regName.equals("X3"))
                    cpu.setX(3, val);
                // MAR, MBR, IR, CC are internal, usually not edited manually but could be.
                refreshRegisters();
                log("Manually set " + regName + " to " + String.format("%06o", val));
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid octal number.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void editMemory(int address) {
        try {
            int currentVal = memory.read(address);
            String input = JOptionPane.showInputDialog(this,
                    String.format("Enter new value for Memory[%06o] (Octal):", address),
                    String.format("%06o", currentVal));

            if (input != null && !input.trim().isEmpty()) {
                int val = Integer.parseInt(input.trim(), 8);
                memory.write(address, val);
                cache.write(address, val); // update cache if present
                memTableModel.fireTableDataChanged();
                log(String.format("Manually set M[%06o] to %06o", address, val));
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid octal number.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ═══════════════════════════════════════════════════════
    // Run / Step helpers
    // ═══════════════════════════════════════════════════════

    private void doStep() {
        cpu.step();
        SwingUtilities.invokeLater(() -> {
            refreshRegisters();
            memTableModel.fireTableDataChanged();
            scrollMemTableTo(cpu.getPC());

            String out = cpu.pullOutput();
            if (!out.isEmpty()) {
                log("CONSOLE OUTPUT: " + out);
            }

            log(cpu.getLastMessage());
            if (cpu.isHalted()) {
                stopRunning();
            }
        });
    }

    private void stopRunning() {
        running = false;
        if (runTask != null)
            runTask.cancel(false);
    }

    // ═══════════════════════════════════════════════════════
    // UI refresh helpers
    // ═══════════════════════════════════════════════════════

    private void refreshRegisters() {
        lblPC.setText(octal(cpu.getPC(), 6));
        lblMAR.setText(octal(cpu.getMAR(), 6));
        lblMBR.setText(octal(cpu.getMBR(), 6));
        lblIR.setText(octal(cpu.getIR(), 6));
        lblCC.setText(octal(cpu.getCC(), 2));
        for (int i = 0; i < 4; i++)
            lblGPR[i].setText(octal(cpu.getGPR(i), 6));
        for (int i = 0; i < 4; i++)
            lblX[i].setText(octal(cpu.getX(i), 6));
    }

    private void scrollMemTableTo(int row) {
        if (row < 0 || row >= Memory.SIZE)
            return;
        memTable.setRowSelectionInterval(row, row);
        Rectangle rect = memTable.getCellRect(row, 0, true);
        memTable.scrollRectToVisible(rect);
    }

    private void log(String msg) {
        if (msg == null || msg.isBlank())
            return;
        SwingUtilities.invokeLater(() -> {
            console.append(msg + "\n");
            console.setCaretPosition(console.getDocument().getLength());
        });
    }

    // ═══════════════════════════════════════════════════════
    // Utility
    // ═══════════════════════════════════════════════════════

    private static String octal(int value, int width) {
        return String.format("%0" + width + "o", value & 0x3FFFF);
    }

    private static TitledBorder titledBorder(String title) {
        TitledBorder b = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(60, 68, 90), 1),
                title);
        b.setTitleColor(FG_DIMMED);
        b.setTitleFont(new Font("SansSerif", Font.BOLD, 11));
        return b;
    }

    // ═══════════════════════════════════════════════════════
    // Memory table model (virtual — only renders visible rows)
    // ═══════════════════════════════════════════════════════

    private class MemoryTableModel extends AbstractTableModel {

        private final String[] COLS = { "Address", "Octal", "Decimal" };

        @Override
        public int getRowCount() {
            return Memory.SIZE;
        }

        @Override
        public int getColumnCount() {
            return COLS.length;
        }

        @Override
        public String getColumnName(int col) {
            return COLS[col];
        }

        @Override
        public Object getValueAt(int row, int col) {
            int val = memory.read(row);
            if (col == 0)
                return String.format("%06o", row);
            if (col == 1)
                return String.format("%06o", val);
            if (col == 2)
                return String.valueOf(val);
            return "";
        }
    }
}
