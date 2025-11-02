# LWJGL ARM64 Fix Instructions

## Problem
LWJGL 3.1.6 OSGi bundles don't support ARM64 (Apple Silicon) architecture.

## Solution: Upgrade to LWJGL 3.3.4 with ARM64 natives

### Step 1: Remove old OSGi libraries from IntelliJ

1. Open **File → Project Structure → Libraries**
2. Remove these old libraries:
   - lwjgl.osgi.glfw
   - lwjgl.osgi.opengles
   - lwjgl.osgi.stb

### Step 2: Add new LWJGL 3.3.4 libraries

Download these JARs to your `lib/` folder:

#### Core LWJGL (Required)
- lwjgl-3.3.4.jar
- lwjgl-3.3.4-natives-macos-arm64.jar

#### GLFW (Window/Input)
- lwjgl-glfw-3.3.4.jar
- lwjgl-glfw-3.3.4-natives-macos-arm64.jar

#### OpenGL ES
- lwjgl-opengles-3.3.4.jar
- lwjgl-opengles-3.3.4-natives-macos-arm64.jar

#### STB (Image loading)
- lwjgl-stb-3.3.4.jar
- lwjgl-stb-3.3.4-natives-macos-arm64.jar

### Step 3: Add to IntelliJ

1. **File → Project Structure → Libraries → + → Java**
2. Select all downloaded JARs
3. Name: "lwjgl-3.3.4-arm64"
4. Click OK

### Step 4: Update module dependencies

1. **File → Project Structure → Modules → PhiKotSim → Dependencies**
2. Make sure "lwjgl-3.3.4-arm64" library is added

## Alternative: Use Maven/Gradle (Better for long-term)

Create `pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.phikotsim</groupId>
    <artifactId>PhiKotSim</artifactId>
    <version>1.0-SNAPSHOT</version>

    <properties>
        <kotlin.version>2.1.10</kotlin.version>
        <lwjgl.version>3.3.4</lwjgl.version>
        <lwjgl.natives>natives-macos-arm64</lwjgl.natives>
    </properties>

    <dependencies>
        <!-- Kotlin -->
        <dependency>
            <groupId>org.jetbrains.kotlin</groupId>
            <artifactId>kotlin-stdlib</artifactId>
            <version>${kotlin.version}</version>
        </dependency>

        <!-- LWJGL Core -->
        <dependency>
            <groupId>org.lwjgl</groupId>
            <artifactId>lwjgl</artifactId>
            <version>${lwjgl.version}</version>
        </dependency>
        <dependency>
            <groupId>org.lwjgl</groupId>
            <artifactId>lwjgl</artifactId>
            <version>${lwjgl.version}</version>
            <classifier>${lwjgl.natives}</classifier>
        </dependency>

        <!-- LWJGL GLFW -->
        <dependency>
            <groupId>org.lwjgl</groupId>
            <artifactId>lwjgl-glfw</artifactId>
            <version>${lwjgl.version}</version>
        </dependency>
        <dependency>
            <groupId>org.lwjgl</groupId>
            <artifactId>lwjgl-glfw</artifactId>
            <version>${lwjgl.version}</version>
            <classifier>${lwjgl.natives}</classifier>
        </dependency>

        <!-- LWJGL OpenGL ES -->
        <dependency>
            <groupId>org.lwjgl</groupId>
            <artifactId>lwjgl-opengles</artifactId>
            <version>${lwjgl.version}</version>
        </dependency>
        <dependency>
            <groupId>org.lwjgl</groupId>
            <artifactId>lwjgl-opengles</artifactId>
            <version>${lwjgl.version}</version>
            <classifier>${lwjgl.natives}</classifier>
        </dependency>

        <!-- LWJGL STB -->
        <dependency>
            <groupId>org.lwjgl</groupId>
            <artifactId>lwjgl-stb</artifactId>
            <version>${lwjgl.version}</version>
        </dependency>
        <dependency>
            <groupId>org.lwjgl</groupId>
            <artifactId>lwjgl-stb</artifactId>
            <version>${lwjgl.version}</version>
            <classifier>${lwjgl.natives}</classifier>
        </dependency>

        <!-- JSON -->
        <dependency>
            <groupId>org.json</groupId>
            <artifactId>json</artifactId>
            <version>20250517</version>
        </dependency>

        <!-- YAML -->
        <dependency>
            <groupId>org.yaml</groupId>
            <artifactId>snakeyaml</artifactId>
            <version>2.2</version>
        </dependency>
    </dependencies>

    <build>
        <sourceDirectory>src</sourceDirectory>
        <plugins>
            <plugin>
                <groupId>org.jetbrains.kotlin</groupId>
                <artifactId>kotlin-maven-plugin</artifactId>
                <version>${kotlin.version}</version>
                <executions>
                    <execution>
                        <id>compile</id>
                        <phase>compile</phase>
                        <goals>
                            <goal>compile</goal>
                        </goals>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

Then in IntelliJ:
1. Right-click on `pom.xml` → "Add as Maven Project"
2. Maven will automatically download ARM64 natives
3. Remove old libraries from Project Structure

## Verify Fix

Run this test:

```kotlin
import org.lwjgl.glfw.GLFW

fun main() {
    println("System: ${System.getProperty("os.arch")}")
    println("LWJGL Version: ${org.lwjgl.Version.getVersion()}")
    
    if (GLFW.glfwInit()) {
        println("✓ GLFW initialized successfully (ARM64 natives working)")
        GLFW.glfwTerminate()
    } else {
        println("✗ GLFW initialization failed")
    }
}
```

Expected output:
```
System: aarch64
LWJGL Version: 3.3.4
✓ GLFW initialized successfully (ARM64 natives working)
```
