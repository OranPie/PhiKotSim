# macOS GLFW -XstartOnFirstThread Fix

## Problem
On macOS, GLFW requires all UI operations to run on the main thread (the first thread created by the process). This is a macOS AppKit requirement.

**Error:**
```
java.lang.IllegalStateException: GLFW may only be used on the main thread and that thread must be the first thread in the process. Please run the JVM with -XstartOnFirstThread.
```

## Solution: Add JVM flag to IntelliJ Run Configuration

### Option 1: Modify Existing Run Configuration

1. **Open Run Configurations**
   - Click on the dropdown next to the Run button (top right)
   - Select **"Edit Configurations..."**

2. **Add VM Options**
   - Select your **MainKt** configuration
   - Find the **"VM options"** field
   - If not visible, click **"Modify options"** → Check **"Add VM options"**
   - Add: `-XstartOnFirstThread`
   - Click **Apply** and **OK**

3. **Run Again**
   - Run MainKt normally
   - Should now work!

### Option 2: Add to .idea/runConfigurations

IntelliJ will automatically pick up run configurations from the `.idea/runConfigurations/` folder.

The configuration has been created automatically - just rebuild and run.

### Option 3: Run from Command Line (Alternative)

If you want to run from terminal:

```bash
cd /Users/yanyige/IdeaProjects/PhiKotSim

# Compile
javac -d out/production/PhiKotSim -cp <classpath> src/**/*.kt

# Run with -XstartOnFirstThread
java -XstartOnFirstThread -cp out/production/PhiKotSim:<classpath> MainKt
```

## Verify Fix

After adding the flag, you should see:

```
==================================================
PhiKotSim - Phigros Chart Simulator
==================================================
Initializing renderer...
LWJGL Renderer initialized:
  OpenGL Version: OpenGL ES 3.0 Metal - 88
  GLSL Version: OpenGL ES GLSL ES 3.00
  Renderer: Apple M1
  Vendor: Apple
```

## Why is this required?

- **macOS AppKit requirement**: All UI operations must happen on the first thread
- **GLFW uses Cocoa**: Which is built on AppKit
- **JVM creates threads**: By default, `main()` runs on a secondary thread
- **-XstartOnFirstThread**: Forces `main()` to run on thread 0

This is **ONLY required on macOS**. Linux and Windows don't need this flag.
