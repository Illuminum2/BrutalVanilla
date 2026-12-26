"""How long an animal holds its run on the ground, from its plan and style/profile.toml's [endurance.*]."""

# A heavy animal lasts longer: burst * (mass / 100 kg) ** this, within the bounds. Estimates.
BY_MASS = 0.1
LEAST, MOST = 0.7, 1.4


def kind(plan):
    """Which [endurance.*] a plan falls under."""
    ways = {d.get("how") for d in plan.get("diet", [])}
    return ("pursuit" if "pursuit" in ways else "ambush" if "ambush" in ways
            else "hoofed" if "hoofed" in plan["profile"]["kinds"] else "other")


def endurance(plan, vocab):
    """(top speed, burst, stamina, drop), None for an animal that does not run on the ground."""
    profile = plan["profile"]
    run = profile["moves"].get("ground", {}).get("run")
    if run is None:
        return None
    usual = vocab.profile["endurance"][kind(plan)]
    burst = usual["burst"] * min(MOST, max(LEAST, (profile["mass"] / 100) ** BY_MASS))
    own = profile.get("endurance", {})
    return run, own.get("burst", round(burst, 1)), own.get("stamina", usual["stamina"]), own.get("drop", 0)


def java(plan, vocab):
    """The same as the kit takes it (Endurance), empty for one that does not run."""
    figures = endurance(plan, vocab)
    return "" if figures is None else ".running(new Endurance({}F, {}F, {}F, {}))".format(*figures)
