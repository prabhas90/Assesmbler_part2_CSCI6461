package com.csci6461.simulator;

import javax.swing.SwingUtilities;

/**
 * Entry point for the CSCI 6461 Simulator.
 */
public class SimulatorMain {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new SimulatorGUI().setVisible(true);
        });
    }
}