; test_str.asm
; Verification program for Store (STR) instruction
;
; Logic:
; 1. Load the value 777 from 'Source' into Register 1.
; 2. Store Register 1 into 'Target'.
; 3. Halt.

        LOC 16          ; Start program at decimal address 16 (Octal 000020)
        LDR 1, 0, 20    ; Load R1 with value at address 20
        STR 1, 0, 21    ; Store R1 to address 21
        HLT             ; Stop execution

        LOC 20          ; Data section at decimal address 20 (Octal 000024)
Source: Data 777        ; Value to copy (Decimal 777 = Octal 001411)
Target: Data 0          ; Destination (Initially 0)
        End
