package com.csci6461.simulator;

/**
 * 16-word fully associative cache with FIFO replacement.
 */
public class Cache {
    private static final int CACHE_SIZE = 16;

    private static class CacheLine {
        int tag; // The 12-bit address
        int data;
        boolean valid;
    }

    private final CacheLine[] lines;
    private int fifoIndex;
    private final Memory memory;

    private boolean enabled = true;

    public Cache(Memory memory) {
        this.memory = memory;
        this.lines = new CacheLine[CACHE_SIZE];
        for (int i = 0; i < CACHE_SIZE; i++) {
            lines[i] = new CacheLine();
        }
        this.fifoIndex = 0;
    }

    public void reset() {
        for (int i = 0; i < CACHE_SIZE; i++) {
            lines[i].valid = false;
        }
        fifoIndex = 0;
    }

    public int read(int address) {
        if (!enabled)
            return memory.read(address);

        // Search
        for (int i = 0; i < CACHE_SIZE; i++) {
            if (lines[i].valid && lines[i].tag == address) {
                // Cache Hit
                System.out.println("Cache HIT for address " + String.format("%05o", address));
                return lines[i].data;
            }
        }

        // Cache Miss
        System.out.println("Cache MISS for address " + String.format("%05o", address));
        int value = memory.read(address);

        // Evict/Replace
        lines[fifoIndex].valid = true;
        lines[fifoIndex].tag = address;
        lines[fifoIndex].data = value;
        fifoIndex = (fifoIndex + 1) % CACHE_SIZE;

        return value;
    }

    public void write(int address, int value) {
        // Write-through policy
        memory.write(address, value);

        if (!enabled)
            return;

        // Update cache if present
        for (int i = 0; i < CACHE_SIZE; i++) {
            if (lines[i].valid && lines[i].tag == address) {
                lines[i].data = value;
                return;
            }
        }

        // Write miss - allocate based on Write-Allocate policy. Here we allocate.
        lines[fifoIndex].valid = true;
        lines[fifoIndex].tag = address;
        lines[fifoIndex].data = value;
        fifoIndex = (fifoIndex + 1) % CACHE_SIZE;
    }

    public void toggle(boolean en) {
        this.enabled = en;
    }

    public CacheLine[] getLines() {
        return lines;
    }
}
