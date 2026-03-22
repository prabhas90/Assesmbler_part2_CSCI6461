package com.csci6461.simulator;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

/**
 * Loads a .load file (produced by the CSCI 6461 assembler) into Memory.
 *
 * Each non-empty line has the format:
 * OOOOOO OOOOOO
 * where both tokens are 6-digit octal numbers representing:
 * [address] [value]
 */
public class Loader {

    /**
     * Read the given .load file and populate memory.
     *
     * @param filePath absolute or relative path to the .load file
     * @param memory   Memory instance to load into
     * @return number of words loaded
     * @throws IOException if the file cannot be read
     */
    public static int load(String filePath, Memory memory) throws IOException {
        int count = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            int lineNum = 0;
            while ((line = br.readLine()) != null) {
                lineNum++;
                line = line.trim();
                if (line.isEmpty())
                    continue;

                String[] parts = line.split("\\s+");
                if (parts.length < 2) {
                    System.err.println("Loader: skipping malformed line " + lineNum + ": " + line);
                    continue;
                }

                try {
                    int address = Integer.parseInt(parts[0], 8);
                    int value = Integer.parseInt(parts[1], 8);
                    memory.write(address, value);
                    count++;
                } catch (NumberFormatException e) {
                    System.err.println("Loader: parse error on line " + lineNum + ": " + line);
                } catch (IllegalArgumentException e) {
                    System.err.println("Loader: " + e.getMessage() + " (line " + lineNum + ")");
                }
            }
        }
        return count;
    }
}
