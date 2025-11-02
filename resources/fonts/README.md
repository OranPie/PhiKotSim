# Fonts Directory

This directory contains TrueType fonts used by the game.

## Default Font

Place a `default.ttf` file in this directory for text rendering.

### Recommended Free Fonts:

1. **Roboto** (Apache License 2.0)
   - Download: https://fonts.google.com/specimen/Roboto
   - Modern, clean, highly readable

2. **Open Sans** (Apache License 2.0)
   - Download: https://fonts.google.com/specimen/Open+Sans
   - Friendly, neutral appearance

3. **Liberation Sans** (SIL Open Font License)
   - Download: https://github.com/liberationfonts/liberation-fonts
   - Metrically compatible with Arial

4. **Source Sans Pro** (SIL Open Font License)
   - Download: https://fonts.google.com/specimen/Source+Sans+Pro
   - Adobe's first open source font

## Installation Instructions

### Option 1: Download from Google Fonts

1. Visit https://fonts.google.com/
2. Search for "Roboto" (recommended)
3. Click "Download family"
4. Extract the ZIP file
5. Copy `Roboto-Regular.ttf` to this directory as `default.ttf`

### Option 2: Use System Font (macOS)

```bash
# macOS system fonts
cp /System/Library/Fonts/Helvetica.ttc resources/fonts/default.ttf
# or
cp /Library/Fonts/Arial.ttf resources/fonts/default.ttf
```

### Option 3: Download Roboto Directly

```bash
cd resources/fonts
curl -o Roboto.zip https://fonts.google.com/download?family=Roboto
unzip Roboto.zip
mv static/Roboto-Regular.ttf default.ttf
rm -rf static Roboto.zip
```

## Fallback Behavior

If `default.ttf` is not found, the application will:
1. Print a warning: "Warning: Default font not found, text rendering disabled"
2. Continue running but skip text rendering

## Custom Fonts

You can add additional fonts for different languages or styles:
- `default.ttf` - Main UI font (Latin characters)
- `cjk.ttf` - Chinese/Japanese/Korean characters
- `arabic.ttf` - Arabic/RTL scripts
- etc.
