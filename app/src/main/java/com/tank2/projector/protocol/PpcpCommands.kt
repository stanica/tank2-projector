package com.tank2.projector.protocol

object PpcpCommands {
    // Display controls
    const val SET_BRIGHTNESS = 0x09
    const val GET_BRIGHTNESS = 0x0A
    const val SET_ASPECT_RATIO = 0x0B
    const val GET_ASPECT_RATIO = 0x0C
    const val SET_COLOR_MODE = 0x0D
    const val GET_COLOR_MODE = 0x0E
    const val SET_GAMMA = 0x0F
    const val GET_GAMMA = 0x10
    const val SET_PHASE = 0x11
    const val GET_PHASE = 0x12

    // Geometry
    const val FLIP_IMAGE = 0x13
    const val SET_OUTPUT_VIDEO_STATE = 0x15
    const val GET_OUTPUT_VIDEO_STATE = 0x16
    const val CORRECT_KEYSTONE = 0x17
    const val GET_KEYSTONE = 0x6E

    // Auto brightness
    const val SET_AUTO_BRIGHTNESS_STATE = 0x19
    const val GET_AUTO_BRIGHTNESS_STATE = 0x1A

    // Drawing / OSD
    const val DRAW_TEST_PATTERN = 0x2C
    const val DRAW_TEXT = 0x2D
    const val DRAW_POINT = 0x2F
    const val DRAW_LINE = 0x30
    const val DRAW_TRIANGLE = 0x31
    const val DRAW_RECTANGLE = 0x32
    const val RENDER = 0x33
    const val SET_OSD_STATE = 0x34
    const val GET_OSD_STATE = 0x35
    const val SET_OSD_INFO = 0x36
    const val GET_DISPLAY_INFO = 0x38
    const val LOAD_BITMAP = 0x39
    const val CLEAR_TARGET = 0x4F

    // System
    const val GET_SYSTEM_STATUS = 0x3A
    const val GET_SYSTEM_INFO = 0x3B
    const val GET_EVENT_LOG = 0x3C
    const val RESTORE_FACTORY = 0x40

    // Color alignment
    const val SET_COLOR_ALIGNMENT = 0x48
    const val GET_COLOR_ALIGNMENT = 0x49

    // Flip state
    const val SET_FLIP_STATE = 0x5B
    const val GET_FLIP_STATE = 0x5C

    // Viewport distortion
    const val SET_VIEWPORT_DISTORTION = 0x74
    const val GET_VIEWPORT_DISTORTION = 0x75

    // Splash screen
    const val SET_SPLASH_TIMEOUT = 0x6C
    const val GET_SPLASH_TIMEOUT = 0x6D

    // Gamma boost
    const val SET_GAMMA_BOOST = 0x7F
    const val GET_GAMMA_BOOST = 0x80

    // Enums
    object Color {
        const val RED = 0
        const val GREEN = 1
        const val BLUE = 2
        const val ALL = 3
    }

    object ColorMode {
        const val BRILLIANT = 0
        const val STANDARD = 1
        const val INVERTED = 2
        val names = arrayOf("Brilliant", "Standard", "Inverted")
    }

    object FlipState {
        const val NEITHER = 0
        const val HORIZONTAL = 1
        const val VERTICAL = 2
        const val BOTH = 3
        val names = arrayOf("None", "Horizontal", "Vertical", "Both")
    }

    object AspectRatio {
        const val NORMAL = 0
        const val WIDESCREEN = 1
        const val ZOOM_HORIZONTAL = 2
        const val ZOOM_VERTICAL = 3
        const val ZOOM_ANAMORPHIC = 4
        val names = arrayOf("Normal", "Widescreen", "Zoom H", "Zoom V", "Anamorphic")
    }

    object TestPattern {
        const val CHECKERBOARD = 0
        const val SPLASH_SCREEN = 2
        const val GRID_16X12 = 3
        const val CROSSHAIR = 4
        const val ALL_ON = 5
        const val ALL_OFF = 6
        const val NINE_POINT = 8
        val entries = listOf(
            "Checkerboard" to CHECKERBOARD,
            "Grid 16x12" to GRID_16X12,
            "Crosshair" to CROSSHAIR,
            "All On (White)" to ALL_ON,
            "All Off (Black)" to ALL_OFF,
            "Nine Point" to NINE_POINT,
        )
    }

    object RenderTarget {
        const val FRAME_BUFFER_0 = 0
        const val FRAME_BUFFER_1 = 1
        const val FRAME_BUFFER_2 = 2
        const val OSD_0 = 3
        const val OSD_1 = 4
    }

    object Direction {
        const val HORIZONTAL = 0
        const val VERTICAL = 1
        const val BOTH = 2
    }

    object StorageType {
        const val CURRENT = 0
        const val STARTUP = 1
        const val FACTORY = 2
    }
}
