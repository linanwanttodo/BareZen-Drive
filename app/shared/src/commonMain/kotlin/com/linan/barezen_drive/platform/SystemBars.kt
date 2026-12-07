package com.linan.barezen_drive.platform

/**
 * Paints the system bar icon appearance for the resolved in-app theme.
 *
 * The window's night mode follows the OS, while this app's light/dark choice is
 * its own setting, so the platform default mismatches whenever the two disagree:
 * dark icons over a dark page (invisible) or light icons over a light one. Called
 * from the composition root whenever the resolved theme changes; platforms with
 * no window chrome no-op.
 */
expect fun applySystemBars(dark: Boolean)