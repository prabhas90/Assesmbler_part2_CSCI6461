package com.csci6461.simulator;

import com.csci6461.simulator.*;

public class TestP1 {
    public static void main(String[] args) throws Exception {
        Memory memory = new Memory();
        Cache cache = new Cache(memory);
        CPU cpu = new CPU(cache);

        Loader.load("program1.load", memory);
        cpu.setPC(0144);

        // Feed 22 inputs
        for (int i = 1; i <= 22; i++) {
            cpu.submitInput(i + "\n");
        }

        int steps = 0;
        int maxSteps = 15000;
        while (!cpu.isHalted() && steps < maxSteps) {
            cpu.step();
            System.out.println("Step " + steps + ": " + cpu.getLastMessage());
            String out = cpu.pullOutput();
            if (out.contains("Enter Input:")) {
                System.out.println("WAITING AT STEP " + steps);
                break;
            }
            steps++;
        }

        System.out.println("Steps to halt or wait: " + steps);

        System.out.println("Output collected: " + cpu.pullOutput());
    }
}
