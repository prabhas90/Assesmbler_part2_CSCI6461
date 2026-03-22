; Program 2
LOC 0
    JMA 0, 0, Start

LOC 10
ParaPtr:    Data 200
WordPtr:    Data 800
Sentence:   Data 1
WordNum:    Data 1
IsMatch:    Data 1
CharSpace:  Data 32
CharPeriod: Data 46
CharNL:     Data 10
CharNul:    Data 0
One:        Data 1
Zero:       Data 0
Ten:        Data 10
Char0:      Data 48
CharDash:   Data 45
StackBase:  Data 80
ParaIndex:  Data 200
TargetIndex: Data 800
CurrentPtr: Data 0
TempChar:   Data 0
Current:    Data 0

LOC 35
PrintNum:
    STR 0, 0, TempChar
    JZ  0, 0, PZero
    JGE 0, 0, PItoa
    STR 0, 0, TempChar
    LDR 0, 0, CharDash
    OUT 0, 1
    LDR 0, 0, Zero
    SMR 0, 0, TempChar
    STR 0, 0, TempChar
    JMA 0, 0, PItoa
PZero:
    LDR 0, 0, Char0
    OUT 0, 1
    RFS 0
PItoa:
    LDR 2, 0, StackBase
    STR 2, 0, Current
PLoop:
    LDR 0, 0, TempChar
    JZ  0, 0, PPrint
    DVD 0, 0, Ten      ; Fix: Use Ten's address directly
    STR 0, 0, TempChar
    AMR 1, 0, Char0
    LDR 2, 0, Current
    STR 1, 0, Current, 1 
    AMR 2, 0, One
    STR 2, 0, Current
    JMA 0, 0, PLoop
PPrint:
    LDR 2, 0, Current
    SMR 2, 0, StackBase
    JZ 2, 0, PDone
    LDR 2, 0, Current
    SMR 2, 0, One
    STR 2, 0, Current
    LDR 0, 0, Current, 1
    OUT 0, 1
    JMA 0, 0, PPrint
PDone:
    RFS 0

Start:
    LDR 1, 0, ParaPtr
    STR 1, 0, CurrentPtr
FReadLoop:
    IN 0, 2
    JZ 0, 0, FReadDone
    OUT 0, 1                 
    LDR 1, 0, CurrentPtr
    STR 0, 0, CurrentPtr, 1  
    AMR 1, 0, One
    STR 1, 0, CurrentPtr
    JMA 0, 0, FReadLoop

FReadDone:
    LDR 0, 0, Zero
    STR 0, 0, CurrentPtr, 1

    LDR 0, 0, CharNL
    OUT 0, 1                 
    LDR 1, 0, WordPtr
    STR 1, 0, CurrentPtr

WReadLoop:
    IN 0, 0
    SMR 0, 0, CharNL
    JZ 0, 0, WReadDone
    AMR 0, 0, CharNL         
    LDR 1, 0, CurrentPtr
    STR 0, 0, CurrentPtr, 1
    AMR 1, 0, One
    STR 1, 0, CurrentPtr
    JMA 0, 0, WReadLoop

WReadDone:
    LDR 0, 0, Zero
    STR 0, 0, CurrentPtr, 1  

    LDR 1, 0, One
    STR 1, 0, Sentence
    STR 1, 0, WordNum

WordLoop:
    LDR 0, 0, One
    STR 0, 0, IsMatch
    LDR 1, 0, WordPtr
    STR 1, 0, TargetIndex

CharLoop:
    LDR 0, 0, ParaIndex, 1   
    JZ 0, 0, EndMatchPrg     

    LDR 1, 0, CharSpace
    SMR 1, 0, ParaIndex, 1   
    JZ  1, 0, EndOfWord
    
    LDR 1, 0, CharPeriod
    SMR 1, 0, ParaIndex, 1   
    JZ  1, 0, EndOfSentence
    
    LDR 1, 0, CharNL
    SMR 1, 0, ParaIndex, 1
    JZ  1, 0, EndOfWord      

    LDR 1, 0, IsMatch
    JZ  1, 0, NextChar       

    LDR 1, 0, TargetIndex, 1 
    JZ  1, 0, CharMismatch   
    
    SMR 1, 0, ParaIndex, 1   
    JZ  1, 0, CharMatch

CharMismatch:
    LDR 0, 0, Zero
    STR 0, 0, IsMatch
    JMA 0, 0, NextChar

CharMatch:
    LDR 1, 0, TargetIndex
    AMR 1, 0, One
    STR 1, 0, TargetIndex
    
NextChar:
    LDR 1, 0, ParaIndex
    AMR 1, 0, One
    STR 1, 0, ParaIndex
    JMA 0, 0, CharLoop

EndOfWord:
    JSR 3, 0, CheckMatchLogic
    LDR 1, 0, ParaIndex
    AMR 1, 0, One
    STR 1, 0, ParaIndex
    LDR 1, 0, WordNum
    AMR 1, 0, One
    STR 1, 0, WordNum
    JMA 0, 0, WordLoop

EndOfSentence:
    JSR 3, 0, CheckMatchLogic
    LDR 1, 0, ParaIndex
    AMR 1, 0, One
    STR 1, 0, ParaIndex
    LDR 1, 0, Sentence
    AMR 1, 0, One
    STR 1, 0, Sentence
    LDR 1, 0, One
    STR 1, 0, WordNum
    JMA 0, 0, WordLoop

CheckMatchLogic:
    LDR 1, 0, IsMatch
    JZ  1, 0, CheckRet
    LDR 1, 0, TargetIndex, 1
    JNE 1, 0, CheckRet
    LDR 1, 0, WordPtr
    STR 1, 0, CurrentPtr
PrintWM:
    LDR 0, 0, CurrentPtr, 1
    JZ  0, 0, PStat
    OUT 0, 1
    LDR 1, 0, CurrentPtr
    AMR 1, 0, One
    STR 1, 0, CurrentPtr
    JMA 0, 0, PrintWM
PStat:
    LDR 0, 0, CharSpace
    OUT 0, 1
    LDR 0, 0, Sentence
    JSR 3, 0, PrintNum
    LDR 0, 0, CharDash
    OUT 0, 1
    LDR 0, 0, WordNum
    JSR 3, 0, PrintNum
    LDR 0, 0, CharNL
    OUT 0, 1
CheckRet:
    RFS 0

EndMatchPrg:
    HLT
