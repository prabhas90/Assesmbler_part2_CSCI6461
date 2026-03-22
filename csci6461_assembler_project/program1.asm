; Program 1
LOC 0
    JMA 0, 0, Start

LOC 1
ArrPtr:   Data 200
ArrEnd:   Data 220
Target:   Data 0
Closest:  Data 0
MinDiff:  Data 100000
StackBase: Data 300
Accum:    Data 0
Sign:     Data 0
TempChar: Data 0
Current:  Data 0
Diff:     Data 0
StackPtr: Data 0

LOC 15
ReadNum:
    LDA 0, 0, 0
    STR 0, 0, Accum
    STR 0, 0, Sign
RLoop:
    IN 2, 0
    STR 2, 0, TempChar
    SIR 2, 45           ; Check for '-'
    JZ 2, 0, RIsDash
    LDR 2, 0, TempChar
    SIR 2, 48           ; Check if >= '0'
    JGE 2, 0, RCheck9
    JMA 0, 0, RCheckSign
RCheck9:
    SIR 2, 10           ; Check if <= '9'
    JGE 2, 0, RCheckSign
RIsDigit:
    LDR 2, 0, TempChar
    SIR 2, 48
    STR 2, 0, TempChar
    LDR 0, 0, Accum
    LDA 2, 0, 10
    MLT 0, 2, 0
    AMR 1, 0, TempChar
    STR 1, 0, Accum
    JMA 0, 0, RLoop
RIsDash:
    LDA 0, 0, 1
    STR 0, 0, Sign
    JMA 0, 0, RLoop
RCheckSign:
    LDR 0, 0, Sign
    JZ 0, 0, RDone
    LDA 0, 0, 0
    SMR 0, 0, Accum
    STR 0, 0, Accum
RDone:
    LDR 1, 0, Accum
    RFS 0

PrintNum:
    STR 0, 0, TempChar
    JGE 0, 0, PItoa
    LDA 0, 0, 45        ; Print '-'
    OUT 0, 1
    LDA 0, 0, 0
    SMR 0, 0, TempChar
    STR 0, 0, TempChar
PItoa:
    LDR 2, 0, StackBase
    STR 2, 0, StackPtr
PLoop:
    LDA 2, 0, 10
    DVD 0, 2, 0
    STR 0, 0, TempChar
    AIR 1, 48
    LDR 2, 0, StackPtr
    STR 1, 0, StackPtr, 1 
    AIR 2, 1
    STR 2, 0, StackPtr
    LDR 0, 0, TempChar
    JNE 0, 0, PLoop
PPrint:
    LDR 2, 0, StackPtr
    SMR 2, 0, StackBase
    JZ 2, 0, PDone
    LDR 2, 0, StackPtr
    SIR 2, 1
    STR 2, 0, StackPtr
    LDR 0, 0, StackPtr, 1
    OUT 0, 1
    JMA 0, 0, PPrint
PDone:
    RFS 0

Start:
    LDR 1, 0, ArrPtr
    STR 1, 0, Current
ReadArrLoop:
    JSR 3, 0, ReadNum
    LDR 0, 0, Current
    STR 1, 0, Current, 1 
    AIR 0, 1
    STR 0, 0, Current
    SMR 0, 0, ArrEnd
    JNE 0, 0, ReadArrLoop

    LDR 1, 0, ArrPtr
    STR 1, 0, Current
    LDA 0, 0, 10
    OUT 0, 1

PrintArrLoop:
    LDR 0, 0, Current, 1
    JSR 3, 0, PrintNum
    LDA 0, 0, 32
    OUT 0, 1
    LDR 0, 0, Current
    AIR 0, 1
    STR 0, 0, Current
    SMR 0, 0, ArrEnd
    JNE 0, 0, PrintArrLoop
    
    LDA 0, 0, 10
    OUT 0, 1

    JSR 3, 0, ReadNum
    STR 1, 0, Target
    
    LDR 1, 0, ArrPtr
    STR 1, 0, Current

SearchLoop:
    LDR 0, 0, Current, 1
    SMR 0, 0, Target 
    JGE 0, 0, IsPositive
    STR 0, 0, Diff
    LDA 0, 0, 0
    SMR 0, 0, Diff
IsPositive:
    STR 0, 0, Diff
    LDR 1, 0, MinDiff
    SMR 1, 0, Diff
    JGE 1, 0, UpdateMin
    JMA 0, 0, NextIter       

UpdateMin:
    LDR 0, 0, Diff
    STR 0, 0, MinDiff
    LDR 2, 0, Current, 1
    STR 2, 0, Closest

NextIter:
    LDR 0, 0, Current
    AIR 0, 1          ; Increment Array Pointer
    STR 0, 0, Current
    SMR 0, 0, ArrEnd
    JNE 0, 0, SearchLoop

    LDR 0, 0, Target
    JSR 3, 0, PrintNum
    LDR 0, 0, Closest
    JSR 3, 0, PrintNum
    LDA 0, 0, 10      ; Print NL
    OUT 0, 1
    HLT
