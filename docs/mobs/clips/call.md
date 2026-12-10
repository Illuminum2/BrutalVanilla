# call

An action: a display call of the head and neck ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the European herring gull.

## What the animal does

General knowledge and the reference (a herring gull's long call): the head dips low, is thrown up and back with the bill wide open, held through a run of loud cries, then comes down.

## Shape

```python
DIP = Pose(body=rot(-12), head=rot(-40), tail=rot(6))
THROWN = Pose(body=rot(10), head=rot(60) + pos(0, 0.3, 0.3), tail=rot(-6), bill=rot(-30))
t.at(0, REST).at(0.4, DIP, ease="in")
t.at(0.75, THROWN, ease="overshoot", amount=0.1).hold(until=2.95)
t.at(3.45, REST).hold(until=3.6)
cries = between(wave(14, 0.4), 0.95, 2.95, fade=0.1)   # the bill snaps with each cry
```

- Loop section: the cries (0.95 to 2.95 s). Claims: head and bill.
- Needs a hinged lower bill (`bill`, pivot at its back top edge); opening is negative pitch.

## What went wrong before

Nothing yet.

## Examples

None called good by the owner yet.
