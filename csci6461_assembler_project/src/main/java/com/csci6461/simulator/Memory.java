package com.csci6461.simulator;

import java.util.Arrays;

/**
 * Represents the main memory of the CSCI 6461 machine.
 * Size: 4096 words (12-bit address space).
 * Word size: 18 bits.
 */
public class Memory {

    public static final int SIZE = 4096;
    private final int[] data = new int[SIZE];
    private static final int WORD_MASK = 0x3FFFF; // 18-bit mask

    public int read(int address) {
        if (address < 0 || address >= SIZE) {
            // In a real machine this might raise a fault, here we return 0 or log error
            return 0;
        }
        return data[address] & WORD_MASK;
    }

    public void write(int address, int value) {
        if (address >= 0 && address < SIZE) {
            data[address] = value & WORD_MASK;
        }
    }

    public void clear() {
        Arrays.fill(data, 0);
    }
}