#!/bin/bash

# Font setup script for PhiKotSim
# Downloads Roboto Regular font from Google Fonts

FONTS_DIR="resources/fonts"
FONT_URL="https://github.com/google/fonts/raw/main/apache/roboto/static/Roboto-Regular.ttf"

echo "Setting up default font for PhiKotSim..."

# Create directory
mkdir -p "$FONTS_DIR"

# Download Roboto Regular
echo "Downloading Roboto Regular from GitHub..."
curl -L -o "$FONTS_DIR/default.ttf" "$FONT_URL"

if [ $? -eq 0 ]; then
    echo "✓ Font successfully downloaded to $FONTS_DIR/default.ttf"
    ls -lh "$FONTS_DIR/default.ttf"
else
    echo "✗ Failed to download font. Please download manually:"
    echo "  Visit: https://fonts.google.com/specimen/Roboto"
    echo "  Download and rename Roboto-Regular.ttf to $FONTS_DIR/default.ttf"
    exit 1
fi
