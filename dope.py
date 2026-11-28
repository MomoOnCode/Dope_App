#!/usr/bin/env python3
"""Print a dope card (elevation and wind holds in mils) for any rifle load.

Requires:  pip install py-ballisticcalc

Example (Hornady 162 gr ELD-X, 7mm Rem Mag):
    python3 dope.py --name "7mm RM 162 ELD-X" --g7 0.318 --weight 162 \
        --diameter 0.284 --length 1.40 --mv 2940 --twist 9.25
"""
import argparse
from py_ballisticcalc import (
    Ammo, Angular, Atmo, Calculator, Distance, DragModel, Energy, Shot,
    TableG1, TableG7, Temperature, Velocity, Weapon, Weight, Wind,
)


def main():
    ap = argparse.ArgumentParser(description=__doc__,
                                 formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--name", default="load", help="label printed on the card")
    bc = ap.add_mutually_exclusive_group(required=True)
    bc.add_argument("--g7", type=float, help="G7 ballistic coefficient (preferred for long boat-tail bullets)")
    bc.add_argument("--g1", type=float, help="G1 ballistic coefficient (use if the maker lists only G1)")
    ap.add_argument("--weight", type=float, required=True, help="bullet weight, grains")
    ap.add_argument("--diameter", type=float, required=True, help="bullet diameter, inches")
    ap.add_argument("--length", type=float, required=True, help="bullet length, inches")
    ap.add_argument("--mv", type=float, required=True, help="muzzle velocity, fps (chronographed is best)")
    ap.add_argument("--twist", type=float, default=9.25, help="barrel twist, inches per turn")
    ap.add_argument("--sight-height", type=float, default=1.95, help="scope center above bore, inches (measure yours)")
    ap.add_argument("--zero", type=float, default=100, help="zero range, yards")
    ap.add_argument("--max", type=float, default=1000, help="longest range on the card, yards")
    ap.add_argument("--step", type=float, default=100, help="range step, yards")
    ap.add_argument("--wind", type=float, default=10, help="full-value crosswind, mph")
    ap.add_argument("--altitude", type=float, default=0, help="altitude, feet")
    ap.add_argument("--temp", type=float, default=59, help="air temperature, deg F")
    a = ap.parse_args()

    bc_value, table, bc_label = (a.g7, TableG7, "G7") if a.g7 else (a.g1, TableG1, "G1")
    drag = DragModel(bc_value, table, Weight.Grain(a.weight),
                     Distance.Inch(a.diameter), Distance.Inch(a.length))
    weapon = Weapon(sight_height=Distance.Inch(a.sight_height), twist=Distance.Inch(a.twist))
    ammo = Ammo(drag, Velocity.FPS(a.mv))
    atmo = Atmo.icao(altitude=Distance.Foot(a.altitude),
                     temperature=Temperature.Fahrenheit(a.temp))

    def fire(wind_mph):
        """Return {range_yd: trajectory row} for a given full-value crosswind."""
        calc = Calculator()
        calc.set_weapon_zero(Shot(weapon=weapon, ammo=ammo, atmo=atmo), Distance.Yard(a.zero))
        winds = [Wind(Velocity.MPH(wind_mph), Angular.OClock(3))] if wind_mph else None
        shot = Shot(weapon=weapon, ammo=ammo, atmo=atmo, winds=winds)
        rows = calc.fire(shot, Distance.Yard(a.max), Distance.Yard(a.step)).records
        return {round(r.distance >> Distance.Yard): r for r in rows}

    calm = fire(0)          # no wind: sideways movement here is spin drift only
    windy = fire(a.wind)    # same shot with the crosswind added

    print(f"{a.name}  |  {a.weight:g} gr  {bc_label} {bc_value}  MV {a.mv:g} fps")
    print(f"zero {a.zero:g} yd  |  {a.altitude:g} ft  {a.temp:g} F  |  twist 1:{a.twist:g}")
    print(f"wind column = {a.wind:g} mph full value, spin drift listed separately")
    print("-" * 58)
    print(f"{'yd':>5} {'elev mil':>9} {'wind mil':>9} {'spin mil':>9} {'fps':>6} {'ft-lb':>6} {'mach':>5}")
    for yd in sorted(calm):
        if yd < a.zero - 0.5:
            continue
        c, w = calm[yd], windy[yd]
        elev = -(c.drop_angle >> Angular.MRad)
        spin = c.windage_angle >> Angular.MRad
        wind = abs((w.windage_angle >> Angular.MRad) - spin)
        print(f"{yd:5d} {elev:9.1f} {wind:9.1f} {spin:9.2f} "
              f"{c.velocity >> Velocity.FPS:6.0f} {c.energy >> Energy.FootPound:6.0f} {c.mach:5.2f}")


if __name__ == "__main__":
    main()
