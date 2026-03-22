package com.csci6461.simulator;

/**
 * Decodes an 18-bit instruction word into its constituent fields.
 * Format:
 * [17-12] Opcode
 * [11-10] R (Register)
 * [ 9- 8] IX (Index Register)
 * [ 7   ] I (Indirect Bit)
 * [ 6- 0] Address
 */
public class InstructionDecoder {

    public static class DecodedInstruction {
        public int opcode;
        public int r;
        public int ix;
        public int i;
        public int addr;
    }

    public static DecodedInstruction decode(int instruction) {
        DecodedInstruction d = new DecodedInstruction();
        
        // Extract bits using shifting and masking
        d.opcode = (instruction >> 12) & 0x3F; // Bits 17-12
        d.r      = (instruction >> 10) & 0x03; // Bits 11-10
        d.ix     = (instruction >> 8)  & 0x03; // Bits 9-8
        d.i      = (instruction >> 7)  & 0x01; // Bit 7
        d.addr   = instruction & 0x7F;         // Bits 6-0
        
        return d;
    }
}