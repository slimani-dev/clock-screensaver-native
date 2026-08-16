package dev.witec.clockscreensaver

import androidx.annotation.FontRes

/**
 * Mirrors data/fonts.ts from the original Nuxt web app.
 * Fonts that were loaded via Fontsource/Fontshare in the web version
 * (UnifontEX, Workbench, Kola, Styro, Array, Technor, Nippo) aren't
 * bundled here to keep APK size reasonable — everything else is a 1:1
 * port of the real font files from the web repo.
 */
data class ClockFont(val displayName: String, @FontRes val resId: Int)

object Fonts {
    val all: List<ClockFont> = listOf(
        ClockFont("Share Tech Mono", R.font.share_tech_mono),
        ClockFont("VT323", R.font.vt323),
        ClockFont("Orbitron", R.font.orbitron),
        ClockFont("Nova Mono", R.font.nova_mono),
        ClockFont("Source Code Pro", R.font.source_code_pro),
        ClockFont("Calculator", R.font.calculator),
        ClockFont("Chuck Chillout", R.font.chuck_chillout),
        ClockFont("delia Black", R.font.delia_black),
        ClockFont("delia", R.font.delia_regular),
        ClockFont("DISPLAY TFB", R.font.display_tfb),
        ClockFont("Energized", R.font.energized),
        ClockFont("HydrogenType", R.font.hydrogen_type),
        ClockFont("JD DigiSquare", R.font.jd_digisquare),
        ClockFont("LCDDot TR", R.font.lcddot_tr),
        ClockFont("LED Calculator", R.font.led_calculator),
        ClockFont("LED Dot-Matrix", R.font.led_dot_matrix),
        ClockFont("Pica Hole - MRT", R.font.pica_hole_mrt),
        ClockFont("Pica Hole - MRST", R.font.pica_hole_mrst),
        ClockFont("Pica Hole - Grids", R.font.pica_hole_grids),
        ClockFont("Pica Hole - ABS", R.font.pica_hole_abs),
        ClockFont("Pica Hole - SIM", R.font.pica_hole_sim),
        ClockFont("Pica Hole - XPL", R.font.pica_hole_xpl),
        ClockFont("Pica Hole - 1890 Morse", R.font.pica_hole_morse),
        ClockFont("Retro Party", R.font.retro_party),
        ClockFont("Seven Segment", R.font.seven_segment),
        ClockFont("Squarodynamic 01", R.font.squarodynamic_01),
        ClockFont("Squarodynamic 02", R.font.squarodynamic_02),
        ClockFont("Squarodynamic 03", R.font.squarodynamic_03),
        ClockFont("Squarodynamic 04", R.font.squarodynamic_04),
        ClockFont("Squarodynamic 05", R.font.squarodynamic_05),
        ClockFont("Squarodynamic 06", R.font.squarodynamic_06),
        ClockFont("Squarodynamic 07", R.font.squarodynamic_07),
        ClockFont("Squarodynamic 08", R.font.squarodynamic_08),
        ClockFont("Squarodynamic 09", R.font.squarodynamic_09),
        ClockFont("Squarodynamic 10", R.font.squarodynamic_10),
        ClockFont("Atomic Clock Radio", R.font.atomic_clock_radio),
        ClockFont("Back to 1982", R.font.back_to_1982),
        ClockFont("Digitek", R.font.digitek),
        ClockFont("DS-Digital", R.font.ds_digital),
    )

    val default: ClockFont get() = all.first { it.displayName == "VT323" }

    fun byName(name: String?): ClockFont = all.firstOrNull { it.displayName == name } ?: default
}
