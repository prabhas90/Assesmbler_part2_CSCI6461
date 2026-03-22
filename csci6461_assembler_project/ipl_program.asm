; IPL Test Program
; Demonstrates instructions and addressing modes
; Direct, Indexed, Indirect
LOC 10
Data 1234  ; M[10] = 1234
Data 5670  ; M[11] = 5670
Data 1     ; M[12] = 1 (Used for Index Register offset)
Data 20    ; M[14] = 20 (Used for Indirect pointer)

LOC 100
        LDR 1, 0, 10  ; Direct: Load M[10] into R1. R1 = 1234
        LDX 1, 12     ; Load X1 from M[12]. X1 = 1
        LDR 2, 1, 10  ; Indexed: EA = 10 + X1 = 11. Load M[11] into R2. R2 = 5670
        STR 1, 0, 14, 1 ; Indirect: EA = M[14] = 20. Store R1 (1234) into M[20].
        HLT
End
