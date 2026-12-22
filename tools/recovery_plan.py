"""How a plan's animal recovers from a hit on its rest, for the kit's HitRecovery (swimmers #448, fliers #449)."""


def compile_recovery(behaviours):
    """The Java GroundPlan.Recovery of the plan's one alert, or "null" and why a hit only wakes it.

    ground_plan.py has the same rule for a ground plan whose threat responses wait (#477).
    """
    alerts = [n for n, b in behaviours.items() if b.get("template") == "alert"]
    if len(alerts) != 1:
        return "null", f"expected one alert, found {len(alerts)}"
    name, alert = alerts[0], behaviours[alerts[0]]

    def least(key, field):
        """The smallest number of a test among a table's any, or as its only test; None without one."""
        table = alert.get(key, {})
        tests = table["any"] if set(table) == {"any"} else [table]
        found = [t[field] for t in tests if set(t) == {field}]
        return found[0] if len(found) == 1 and found[0] > 0 else None

    within, gone = least("starts", "threat_within"), least("ends", "threat_gone")
    if within is None or gone is None:
        return "null", f"{name}: expected any of threat_within and threat_gone"
    return f"new GroundPlan.Recovery({within}, {round(gone * 20)})", None
