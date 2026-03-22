package com.csci6461.simulator;

import com.csci6461.simulator.InstructionDecoder.DecodedInstruction;
import java.util.LinkedList;
import java.util.Queue;

/**
 * Models the CSCI 6461 CPU.
 *
 * Registers
 * ---------
 * GPR[0..3] General-Purpose Registers (18-bit)
 * X[0..3] Index Registers (18-bit); X[0] hardwired to 0
 * PC Program Counter (12-bit, values 0–4095)
 * MAR Memory Address Register (12-bit)
 * MBR Memory Buffer Register (18-bit)
 * IR Instruction Register (18-bit)
 * CC Condition Code (4-bit)
 *
 * Instruction word (18-bit)
 * --------------------------
 * [17-12] opcode (6 bits)
 * [11-10] r (2 bits)
 * [ 9- 8] ix (2 bits)
 * [ 7] i (1 bit, indirect)
 * [ 6- 0] addr (7 bits)
 *
 * Supported opcodes (Part 1 – Load / Store)
 * ------------------------------------------
 * 000 HLT Halt
 * 001 LDR Load Register from Memory GPR[r] <- M[EA]
 * 002 STR Store Register to Memory M[EA] <- GPR[r]
 * 003 LDA Load Register with Address GPR[r] <- EA
 * 041 LDX Load Index Register X[ix] <- M[EA]
 * 042 STX Store Index Register M[EA] <- X[ix]
 *
 * Effective Address
 * -----------------
 * EA = addr + (ix != 0 ? X[ix] : 0)
 * If i == 1 (indirect): EA = M[EA]
 */
public class CPU {

    // Opcodes (decimal equivalents of octal ISA values)
    public static final int OP_HLT = 0; // 000 octal
    public static final int OP_LDR = 1; // 001 octal
    public static final int OP_STR = 2; // 002 octal
    public static final int OP_LDA = 3; // 003 octal
    public static final int OP_AMR = 4; // 004 octal
    public static final int OP_SMR = 5; // 005 octal
    public static final int OP_AIR = 6; // 006 octal
    public static final int OP_SIR = 7; // 007 octal
    public static final int OP_JZ = 8; // 010 octal
    public static final int OP_JNE = 9; // 011 octal
    public static final int OP_JCC = 10;// 012 octal
    public static final int OP_JMA = 11;// 013 octal
    public static final int OP_JSR = 12;// 014 octal
    public static final int OP_RFS = 13;// 015 octal
    public static final int OP_SOB = 14;// 016 octal
    public static final int OP_JGE = 15;// 017 octal
    public static final int OP_LDX = 33;// 041 octal
    public static final int OP_STX = 34;// 042 octal

    // Part II Opcodes
    public static final int OP_MLT = 16; // 020 octal
    public static final int OP_DVD = 17; // 021 octal
    public static final int OP_TRR = 18; // 022 octal
    public static final int OP_AND = 19; // 023 octal
    public static final int OP_ORR = 20; // 024 octal
    public static final int OP_NOT = 21; // 025 octal
    public static final int OP_SRC = 25; // 031 octal
    public static final int OP_RRC = 26; // 032 octal
    public static final int OP_IN = 49; // 061 octal
    public static final int OP_OUT = 50; // 062 octal
    public static final int OP_CHK = 51; // 063 octal

    private static final int WORD_MASK = 0x3FFFF; // 18-bit
    private static final int ADDR_MASK = 0xFFF; // 12-bit address space
    private static final int SIGN_BIT = 0x20000; // Bit 17

    // CC Bits
    private static final int CC_OVERFLOW = 0;
    private static final int CC_UNDERFLOW = 1;
    private static final int CC_DIVZERO = 2;
    private static final int CC_EQUAL = 3;

    // Registers
    private final int[] gpr = new int[4]; // R0..R3 (18-bit)
    private final int[] x = new int[4]; // X0..X3 (18-bit; x[0] always 0)
    private int pc; // 12-bit
    private int mar; // 12-bit
    private int mbr; // 18-bit
    private int ir; // 18-bit
    private int cc; // 4-bit

    // State
    private boolean halted;
    private boolean waitingForInput;
    private Queue<Integer> keyboardQueue = new LinkedList<>();
    private Queue<Integer> fileQueue = new LinkedList<>();
    private StringBuilder outputBuffer = new StringBuilder();
    private String lastMessage = "";

    private final Cache cache;

    public CPU(Cache cache) {
        this.cache = cache;
    }

    // ------------------------------------------------------------------ //
    // Public control //
    // ------------------------------------------------------------------ //

    /** Reset all registers to 0, clear halted flag. */
    public void reset() {
        for (int k = 0; k < 4; k++) {
            gpr[k] = 0;
            x[k] = 0;
        }
        pc = 0;
        mar = 0;
        mbr = 0;
        ir = 0;
        cc = 0;
        halted = false;
        waitingForInput = false;
        keyboardQueue.clear();
        fileQueue.clear();
        lastMessage = "CPU reset.";
    }

    /** Execute one full fetch-decode-execute cycle. */
    public void step() {
        if (halted) {
            lastMessage = "CPU is halted. Reset to continue.";
            return;
        }
        if (waitingForInput) {
            lastMessage = "";
            return;
        }

        // FETCH
        mar = pc & ADDR_MASK;
        ir = cache.read(mar);
        mbr = ir;
        pc = (pc + 1) & ADDR_MASK;

        // DECODE
        DecodedInstruction instr = InstructionDecoder.decode(ir);

        // EXECUTE
        execute(instr);
    }

    // ------------------------------------------------------------------ //
    // Execution //
    // ------------------------------------------------------------------ //

    private void execute(DecodedInstruction d) {
        switch (d.opcode) {
            case OP_HLT:
                halted = true;
                lastMessage = String.format("HLT at PC=%05o", (pc - 1) & ADDR_MASK);
                break;

            case OP_LDR: {
                int ea = effectiveAddress(d.ix, d.i, d.addr);
                mbr = cache.read(ea);
                gpr[d.r] = mbr & WORD_MASK;
                lastMessage = String.format("LDR R%d <- M[%05o] = %06o", d.r, ea, gpr[d.r]);
                break;
            }

            case OP_STR: {
                int ea = effectiveAddress(d.ix, d.i, d.addr);
                mbr = gpr[d.r] & WORD_MASK;
                cache.write(ea, mbr);
                lastMessage = String.format("STR M[%05o] <- R%d = %06o", ea, d.r, mbr);
                break;
            }

            case OP_LDA: {
                int ea = effectiveAddress(d.ix, d.i, d.addr);
                gpr[d.r] = ea & WORD_MASK;
                lastMessage = String.format("LDA R%d <- EA=%05o", d.r, ea);
                break;
            }

            case OP_AMR: {
                int ea = effectiveAddress(d.ix, d.i, d.addr);
                int val = cache.read(ea);
                gpr[d.r] = setCCAndReturnResult(gpr[d.r] + val);
                lastMessage = String.format("AMR R%d <- R%d + M[%05o] = %06o", d.r, d.r, ea, gpr[d.r]);
                break;
            }

            case OP_SMR: {
                int ea = effectiveAddress(d.ix, d.i, d.addr);
                int val = cache.read(ea);
                gpr[d.r] = setCCAndReturnResult(gpr[d.r] - val);
                lastMessage = String.format("SMR R%d <- R%d - M[%05o] = %06o", d.r, d.r, ea, gpr[d.r]);
                break;
            }

            case OP_AIR: {
                gpr[d.r] = setCCAndReturnResult(gpr[d.r] + d.addr);
                lastMessage = String.format("AIR R%d <- R%d + %d = %06o", d.r, d.r, d.addr, gpr[d.r]);
                break;
            }

            case OP_SIR: {
                gpr[d.r] = setCCAndReturnResult(gpr[d.r] - d.addr);
                lastMessage = String.format("SIR R%d <- R%d - %d = %06o", d.r, d.r, d.addr, gpr[d.r]);
                break;
            }

            case OP_JZ: {
                int ea = effectiveAddress(d.ix, d.i, d.addr);
                if (gpr[d.r] == 0) {
                    pc = ea;
                    lastMessage = String.format("JZ: R%d=0, Jumping to %05o", d.r, ea);
                } else {
                    lastMessage = String.format("JZ: R%d=%06o, No jump", d.r, gpr[d.r]);
                }
                break;
            }

            case OP_JNE: {
                int ea = effectiveAddress(d.ix, d.i, d.addr);
                if (gpr[d.r] != 0) {
                    pc = ea;
                    lastMessage = String.format("JNE: R%d!=0, Jumping to %05o", d.r, ea);
                } else {
                    lastMessage = String.format("JNE: R%d=0, No jump", d.r);
                }
                break;
            }

            case OP_JCC: {
                int ea = effectiveAddress(d.ix, d.i, d.addr);
                if (((cc >> (3 - d.r)) & 1) == 1) { // Check CC bit specified by r
                    pc = ea;
                    lastMessage = String.format("JCC: CC bit %d set, Jumping to %05o", d.r, ea);
                } else {
                    lastMessage = String.format("JCC: CC bit %d not set, No jump", d.r);
                }
                break;
            }

            case OP_JMA: {
                int ea = effectiveAddress(d.ix, d.i, d.addr);
                pc = ea;
                lastMessage = String.format("JMA: Jumping to %05o", ea);
                break;
            }

            case OP_JSR: {
                int ea = effectiveAddress(d.ix, d.i, d.addr);
                gpr[3] = pc & ADDR_MASK;
                pc = ea;
                lastMessage = String.format("JSR: R3 <- %05o, Jumping to %05o", gpr[3], ea);
                break;
            }

            case OP_RFS: {
                gpr[0] = d.addr & WORD_MASK;
                pc = gpr[3] & ADDR_MASK;
                lastMessage = String.format("RFS: R0 <- %d, Jumping back to %05o", gpr[0], pc);
                break;
            }

            case OP_SOB: {
                int ea = effectiveAddress(d.ix, d.i, d.addr);
                gpr[d.r] = (gpr[d.r] - 1) & WORD_MASK;
                if (gpr[d.r] > 0) {
                    pc = ea;
                    lastMessage = String.format("SOB: R%d=%d, Jumping to %05o", d.r, gpr[d.r], ea);
                } else {
                    lastMessage = String.format("SOB: R%d=%d, No jump", d.r, gpr[d.r]);
                }
                break;
            }

            case OP_JGE: {
                int ea = effectiveAddress(d.ix, d.i, d.addr);
                // Simple check for >= 0 in 18-bit (assume unsigned for now or check sign bit)
                if (gpr[d.r] < 0x20000) { // Bit 17 is 0
                    pc = ea;
                    lastMessage = String.format("JGE: R%d=%06o, Jumping to %05o", d.r, gpr[d.r], ea);
                } else {
                    lastMessage = String.format("JGE: R%d=%06o (negative), No jump", d.r, gpr[d.r]);
                }
                break;
            }

            case OP_LDX: {
                if (d.ix == 0) {
                    lastMessage = "LDX: ix=0 is reserved; no operation.";
                    break;
                }
                int ea = effectiveAddress(0, d.i, d.addr);
                mbr = cache.read(ea);
                x[d.ix] = mbr & WORD_MASK;
                lastMessage = String.format("LDX X%d <- M[%05o] = %06o", d.ix, ea, x[d.ix]);
                break;
            }

            case OP_STX: {
                if (d.ix == 0) {
                    lastMessage = "STX: ix=0 is reserved; no operation.";
                    break;
                }
                int ea = effectiveAddress(0, d.i, d.addr);
                mbr = x[d.ix] & WORD_MASK;
                cache.write(ea, mbr);
                lastMessage = String.format("STX M[%05o] <- X%d = %06o", ea, d.ix, mbr);
                break;
            }

            // --- Part II Instructions ---
            case OP_MLT: {
                int rx = d.r;
                int ry = d.ix;
                if (rx == 0 || rx == 2) {
                    long result = (long) gpr[rx] * (long) gpr[ry];
                    gpr[rx] = (int) (result >> 18) & WORD_MASK; // High order
                    gpr[rx + 1] = (int) (result & WORD_MASK); // Low order
                    lastMessage = String.format("MLT R%d, R%d -> High:%06o, Low:%06o", rx, ry, gpr[rx], gpr[rx + 1]);
                } else {
                    lastMessage = "MLT fault: Rx must be 0 or 2";
                }
                break;
            }

            case OP_DVD: {
                int rx = d.r;
                int ry = d.ix;
                if (rx == 0 || rx == 2) {
                    if (gpr[ry] == 0) {
                        cc |= (1 << (3 - CC_DIVZERO));
                        lastMessage = "DVD fault: Divide by zero";
                    } else {
                        int quotient = gpr[rx] / gpr[ry];
                        int remainder = gpr[rx] % gpr[ry];
                        gpr[rx] = quotient & WORD_MASK;
                        gpr[rx + 1] = remainder & WORD_MASK;
                        lastMessage = String.format("DVD R%d, R%d -> Quot:%06o, Rem:%06o", rx, ry, gpr[rx],
                                gpr[rx + 1]);
                    }
                } else {
                    lastMessage = "DVD fault: Rx must be 0 or 2";
                }
                break;
            }

            case OP_TRR: {
                if (gpr[d.r] == gpr[d.ix]) {
                    cc |= (1 << (3 - CC_EQUAL));
                } else {
                    cc &= ~(1 << (3 - CC_EQUAL));
                }
                lastMessage = String.format("TRR R%d, R%d -> CC.EQUAL = %b", d.r, d.ix, (gpr[d.r] == gpr[d.ix]));
                break;
            }

            case OP_AND: {
                gpr[d.r] = (gpr[d.r] & gpr[d.ix]) & WORD_MASK;
                lastMessage = String.format("AND R%d, R%d = %06o", d.r, d.ix, gpr[d.r]);
                break;
            }

            case OP_ORR: {
                gpr[d.r] = (gpr[d.r] | gpr[d.ix]) & WORD_MASK;
                lastMessage = String.format("ORR R%d, R%d = %06o", d.r, d.ix, gpr[d.r]);
                break;
            }

            case OP_NOT: {
                gpr[d.r] = (~gpr[d.r]) & WORD_MASK;
                lastMessage = String.format("NOT R%d = %06o", d.r, gpr[d.r]);
                break;
            }

            case OP_SRC: {
                int count = d.addr & 0x1F;
                int lr = d.i; // i bit represents L/R (1=Left, 0=Right) in my modified assembler mapping if
                              // needed. Wait, we'll parse it explicitly.
                // Standard SRC instruction: [9] AL, [8] LR, [4-0] count
                // In DecodedInstruction, ix represents [9-8], so:
                int al = (d.ix >> 1) & 1; // 1 = Logical, 0 = Arithmetic
                lr = d.ix & 1; // 1 = Left, 0 = Right

                int val = gpr[d.r];
                if (lr == 1) { // Left
                    val = (val << count) & WORD_MASK;
                } else { // Right
                    if (al == 0 && (val & 0x20000) != 0) { // Arithmetic right and sign bit 1
                        val = (val >> count);
                        // fill sign bit manually since it's 18-bit
                        for (int i = 0; i < count; i++)
                            val |= (0x20000 >> i);
                    } else { // Logical right
                        val = (val >> count);
                    }
                    val &= WORD_MASK;
                }
                gpr[d.r] = val;
                lastMessage = String.format("SRC R%d, COUNT=%d, AL=%d, LR=%d -> %06o", d.r, count, al, lr, val);
                break;
            }

            case OP_RRC: {
                int count = d.addr & 0x1F;
                int al = (d.ix >> 1) & 1;
                int lr = d.ix & 1;

                int val = gpr[d.r];
                if (lr == 1) { // Rotate Left
                    val = ((val << count) | (val >> (18 - count))) & WORD_MASK;
                } else { // Rotate Right
                    val = ((val >> count) | (val << (18 - count))) & WORD_MASK;
                }
                gpr[d.r] = val;
                lastMessage = String.format("RRC R%d, COUNT=%d, AL=%d, LR=%d -> %06o", d.r, count, al, lr, val);
                break;
            }

            case OP_IN: {
                int devID = d.addr;
                if (devID == 0 || devID == 2) { // console keyboard (0) or file reader (2)
                    Queue<Integer> q = (devID == 0) ? keyboardQueue : fileQueue;
                    if (!q.isEmpty()) {
                        gpr[d.r] = q.poll() & WORD_MASK;
                        char c = (char) gpr[d.r];
                        String display = (c == '\n' || c == '\r' || c == 0) ? "'\\n'" : String.format("'%c'", c);
                        lastMessage = String.format("IN R%d <- %s (Dev %d)", d.r, display, devID);
                    } else if (devID == 2) { // File EOF
                        gpr[d.r] = 0; // Return 0 for EOF
                        lastMessage = String.format("IN R%d <- EOF (Dev 2)", d.r);
                    } else { // Keyboard empty
                        if (!waitingForInput) {
                            outputBuffer.append("\nEnter Input: ");
                        }
                        waitingForInput = true;
                        pc = (pc - 1) & ADDR_MASK; // Point back to IN instruction to re-execute after input
                        lastMessage = String.format("IN R%d from Dev %d: Waiting for user input...", d.r, devID);
                    }
                } else {
                    gpr[d.r] = 0; // unknown device
                }
                break;
            }

            case OP_OUT: {
                int devID = d.addr;
                if (devID == 1 || devID == 0) { // console printer
                    char c = (char) (gpr[d.r] & 0x7F);
                    outputBuffer.append(c);
                    lastMessage = String.format("OUT Dev %d <- '%c' (from R%d)", devID, c, d.r);
                }
                break;
            }

            case OP_CHK: {
                // Device status always 1 for this simple simulator
                gpr[d.r] = 1;
                lastMessage = String.format("CHK Dev %d status to R%d", d.addr, d.r);
                break;
            }

            default:
                lastMessage = String.format(
                        "Unimplemented opcode %02o at PC=%05o — halting.", d.opcode, (pc - 1) & ADDR_MASK);
                halted = true;
                break;
        }
    }

    /**
     * Sets Condition Code based on result and returns masked 18-bit value.
     */
    private int setCCAndReturnResult(int result) {
        // Reset CC (we can choose to only reset specific bits if desired)
        // For Part 1, we focus on Overflow and Zero
        if (result > 0x1FFFF) { // Overflow
            cc |= (1 << (3 - CC_OVERFLOW));
        } else if (result < 0) { // Underflow
            cc |= (1 << (3 - CC_UNDERFLOW));
        } else {
            // Clear overflow/underflow if result is within range?
            // Usually, ISA specifies which operations change which bits.
        }

        if ((result & WORD_MASK) == 0) {
            cc |= (1 << (3 - CC_EQUAL));
        } else {
            cc &= ~(1 << (3 - CC_EQUAL));
        }

        return result & WORD_MASK;
    }

    /**
     * Compute the Effective Address.
     *
     * EA = addr + (ix != 0 ? X[ix] : 0)
     * If indirect (i == 1): EA = M[EA]
     */
    private int effectiveAddress(int ix, int i, int addr) {
        int ea = addr + (ix != 0 ? x[ix] : 0);
        ea &= ADDR_MASK;
        if (i == 1) {
            mar = ea;
            ea = cache.read(mar) & ADDR_MASK;
        }
        return ea;
    }

    // ------------------------------------------------------------------ //
    // Accessors (read-only views for the GUI) //
    // ------------------------------------------------------------------ //

    public int getPC() {
        return pc;
    }

    public int getMAR() {
        return mar;
    }

    public int getMBR() {
        return mbr;
    }

    public int getIR() {
        return ir;
    }

    public int getCC() {
        return cc;
    }

    public int getGPR(int idx) {
        return gpr[idx & 3];
    }

    public int getX(int idx) {
        return x[idx & 3];
    }

    public boolean isHalted() {
        return halted;
    }

    public String getLastMessage() {
        return lastMessage;
    }

    // For tests / programmatic init
    public void setPC(int val) {
        pc = val & ADDR_MASK;
    }

    public void setGPR(int idx, int val) {
        gpr[idx & 3] = val & WORD_MASK;
    }

    public void setX(int idx, int val) {
        if (idx != 0)
            x[idx & 3] = val & WORD_MASK;
    }

    public void submitInput(String text) {
        if (waitingForInput) {
            for (char c : text.toCharArray()) {
                keyboardQueue.offer((int) c);
            }
            keyboardQueue.offer((int) '\n');
            this.waitingForInput = false;
        }
    }

    public void submitFileInput(String content) {
        fileQueue.clear();
        for (char c : content.toCharArray()) {
            fileQueue.offer((int) c);
        }
        fileQueue.offer(0); // EOF marker
    }

    public String pullOutput() {
        String out = outputBuffer.toString();
        outputBuffer.setLength(0);
        return out;
    }
}
