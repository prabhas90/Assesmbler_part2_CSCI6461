# CSCI 6461 Assembler Project

**Course**: CSCI 6461 Computer Architecture

## Overview
This project implements a two-pass assembler for the CSCI 6461 architecture. It takes assembly source files (`.asm`) and produces listing (`.lst`) and load (`.load`) files.

## Features
- **Full Two-Pass Assembly**: Resolves forward and backward references.
- **Support for all ISA Instructions**: LDR, STR, AMR, SMR, JZ, JNE, etc.
- **Directives**: Supports `LOC`, `Data`, `End`.
- **18-bit Machine Code generation**: Compatible with 6-digit octal output format.
- **Detailed Error Reporting**: Identifies syntax errors, duplicate labels, and address overflows.

## Directory Structure
```
csci6461_assembler_project/
├── src/main/java/  # Source Code
├── tests/          # Test files (*.asm)
├── docs/           # Documentation
└── USER_GUIDE.md   # Usage Instructions
```

## Quick Start
1.  Navigate to source: `cd "csci6461_assembler_project"`
2.  Run: `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass`
3.  Run: `.\build-simulator.ps1`
4.  Run: `.\run-simulator.ps1`

See `USER_GUIDE.md` for detailed instructions.
