package com.momo.dope.data

import com.momo.dope.ballistics.DragModel
import com.momo.dope.model.Profile

/**
 * Starter profiles: 7mm Remington Magnum factory loads with the makers' published numbers (24" test barrels).
 * Velocities are box values — true them. Bullet length only affects stability/spin drift; where the maker
 * does not publish it the value is a retailer/third-party figure or an estimate, as noted.
 */
object Seed {
    private fun p(id: String, name: String, bullet: String, model: DragModel, bc: Double, wt: Double, len: Double, mv: Double, notes: String) =
        Profile(id = "seed-$id", name = name, bullet = bullet, dragModel = model, bc = bc, weightGr = wt, lengthIn = len, mvFps = mv, notes = notes)

    val profiles: List<Profile> = listOf(
        p("hornady-162-eldx", "Hornady PH 162 ELD-X", "Hornady Precision Hunter 162 gr ELD-X (#80636)", DragModel.G7, 0.318, 162.0, 1.478, 2975.0,
            "Hornady: 2975 fps (24\"), G1 .631 / G7 .318 at Mach 2.25. Length 1.478\" is a retailer figure (Hornady does not publish); measure one."),
        p("nosler-168-ablr", "Nosler TG-LR 168 ABLR", "Nosler Trophy Grade LR 168 gr AccuBond Long Range (#60108)", DragModel.G7, 0.310, 168.0, 1.500, 2880.0,
            "Nosler: 2880 fps (24\"), G1 .616 / G7 .310, OAL 1.500\". Winchester Expedition Big Game LR (S7LR) is the same bullet at 2900 fps."),
        p("federal-168-berger", "Federal 168 Berger Hybrid", "Federal Premium 168 gr Berger Hybrid Hunter (P7RBCH1)", DragModel.G7, 0.290, 168.0, 1.372, 2870.0,
            "Federal: 2870 fps, G1 .566 / G7 .290. Length 1.372\" per Berger catalog (Federal lists 1.352\")."),
        p("federal-155-ta", "Federal 155 Terminal Ascent", "Federal Premium 155 gr Terminal Ascent (P7RTA1)", DragModel.G7, 0.300, 155.0, 1.514, 3000.0,
            "Federal: 3000 fps, G1 .586 / G7 .300, length 1.514\"."),
        p("nosler-160-ab", "Nosler TG 160 AccuBond", "Nosler Trophy Grade 160 gr AccuBond (#47284)", DragModel.G1, 0.531, 160.0, 1.385, 3000.0,
            "Nosler: 3000 fps (24\"), G1 .531, OAL 1.385\". No G7 published."),
        p("hornady-150-cx", "Hornady Outfitter 150 CX", "Hornady Outfitter 150 gr CX (#806114)", DragModel.G1, 0.455, 150.0, 1.45, 3000.0,
            "Hornady: 3000 fps (24\"). G1 .455 from Hornady catalog data via dealers; length 1.45\" third-party."),
        p("hornady-139-sst", "Hornady SPF 139 SST", "Hornady Superformance 139 gr SST (#80593)", DragModel.G1, 0.486, 139.0, 1.22, 3240.0,
            "Hornady: 3240 fps (24\"). G1 .486 via dealers; length 1.22\" third-party."),
        p("barnes-160-tsx", "Barnes VOR-TX 160 TSX BT", "Barnes VOR-TX 160 gr TSX BT (#21529)", DragModel.G1, 0.443, 160.0, 1.45, 2950.0,
            "Barnes table via dealers: 2950 fps, G1 .443. Length is an estimate."),
        p("rem-150-corelokt", "Remington 150 Core-Lokt", "Remington Core-Lokt 150 gr PSP (#29487)", DragModel.G1, 0.346, 150.0, 1.25, 3110.0,
            "Remington: 3110 fps, BC .346 (G1). Length is an estimate."),
        p("rem-175-corelokt", "Remington 175 Core-Lokt", "Remington Core-Lokt 175 gr PSP (#27814)", DragModel.G1, 0.427, 175.0, 1.35, 2860.0,
            "Remington: 2860 fps, BC .427 (G1). Length is an estimate."),
    )
}
