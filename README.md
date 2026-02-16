# Tank 2 Projector Control

Android app for controlling the hidden DLP projector in the Unihertz Tank 2 via the PPCP (Projector Protocol Control Protocol) serial interface.

## What this does

The Tank 2 has a TI DLP projector connected via `/dev/ttyS2` at 57600 baud. The stock firmware exposes only basic brightness and keystone controls. This app unlocks the full feature set by communicating directly with the projector's PPCP protocol over serial. Controls automatically read current values from the projector when the serial bridge connects.

## Requirements

- Unihertz Tank 2
- Magisk root (for serial port access)
- `WRITE_SECURE_SETTINGS` permission for brightness/keystone without serial:
  ```
  adb shell pm grant com.tank2.projector android.permission.WRITE_SECURE_SETTINGS
  ```

## Features

### Display Tab
- **Brightness** (0-20) — works without serial via Settings.Global
- **Gamma R/G/B** (0.0-3.0) — individual color channel gamma curves
- **Color Mode** — Brilliant, Standard, Inverted
- **Scan Phase** (-50 to +50) — pixel clock timing adjustment
- **Save as Fix Preset** — saves current color mode + gamma R/G/B as the Quick Fix preset

### Geometry Tab
- **Keystone** (-100 to +100) — works without serial via Settings.Global
- **Flip** — None, Horizontal, Vertical, Both
- **Aspect Ratio** — Normal, Widescreen, Zoom H, Zoom V, Anamorphic
- **Viewport Distortion** — per-corner adjustment (TL, TR, BL, BR)

### Patterns Tab
- **Test Patterns** — Checkerboard, Grid, Crosshair, White, Black, Nine Point (rendered locally, tap to dismiss)

### System Tab
- **System Status** — temperature, status flags, state
- **System Info** — serial number, firmware version, FPGA version
- **Raw Command** — send arbitrary hex PPCP packets
- **Auto Brightness** — toggle
- **Gamma Boost** (0.0-3.0) — overall contrast curve
- **Splash Timeout** — boot splash duration in milliseconds
- **Color Alignment** — per-channel H/V pixel offset (-32 to +32)
- **Factory Restore** — reset projector to factory defaults (with confirmation)
- **Command Log** — live TX/RX log of all serial communication

### Quick Fix
- **QS Tile** ("Fix projector") — one-tap toggle that applies your saved preset (default: Standard + Gamma Green 2.0). Revert always returns to Brilliant + Gamma 1.8.
- **PTT Button** — same fix triggered by the hardware PTT key (set Projector Control as the PTT app in Unihertz settings)
- **Save Preset** — save current color mode and gamma R/G/B from the Display tab as the fix preset

## Architecture

```
MainActivity
├── SerialConnection     — root shell (su) running serial_handler.sh
├── ProjectorSettings    — Settings.Global read/write for brightness/keystone
├── DisplayFragment      — display controls
├── GeometryFragment     — geometry controls
├── TestPatternFragment  — test patterns and OSD
└── SystemFragment       — system info, raw commands, misc settings

FixProjectorReceiver     — BroadcastReceiver for PTT key fix
FixProjectorActivity     — transparent Activity launcher for button mapping
ProjectorTileService     — Quick Settings tile

protocol/
├── PpcpCommands         — command IDs and enums
├── PpcpPacket           — packet builder (SOM, checksum, little-endian params)
└── PpcpResponse         — response parser
```

## PPCP Protocol

Binary protocol over UART. Packets have the structure:

```
SOM(C0) DEST SRC PRI_LEN(2) DEST_FID SRC_FID SEQ CMD [params...] CHECKSUM
```

- Request checksum: two's complement of `SUM(bytes[2..N-1]) & 0xFF`
- Response checksum: two's complement of `SUM(bytes[1..N-1]) & 0xFF`
- All multi-byte values are little-endian
- Responses do NOT include a CMD byte (payload starts at byte index 8)

## Serial Handler

The app spawns a root shell process running `serial_handler.sh` which:
1. Accepts hex-encoded commands on stdin
2. Drains stale framework poll data from the serial buffer
3. Starts a background `cat` capture before sending the command
4. Polls the capture file until a complete PPCP packet is detected
5. Returns the hex-encoded response on stdout

This approach is needed because `dd iflag=nonblock` doesn't work on this device's serial port.

## Building

```
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
