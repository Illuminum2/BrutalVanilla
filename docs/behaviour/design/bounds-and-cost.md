# Bounds and cost

What keeps behaviour from running away, and what it may cost.

## 8. Bounds

General rules must not run away *(owner agreed)*. These are settings of
the library; no plan touches them.

- A predator hunts only when hungry, and one kill feeds it for a long
  time.
- Every hunt ends: by distance, by time or by tiredness. Prey that reaches
  a zone or place the hunter cannot enter is safe.
- A number of kills per area and day that the library does not exceed.
- Fear fades. An alarm passed on from mob to mob loses strength each
  time, so one whistle does not empty a valley.
- A mob reacts to at most a few signals per second; the rest are dropped.
- Numbers of animals are the spawning definition's matter.

## 11. Cost

The library is built to be cheap first: one sensing pass per mob every
few ticks, shared between its behaviours; the pair table instead of tests;
far and unseen mobs think less often.

The lab counts work, not time, so the figures are the same on every
machine: per mob and 1,000 ticks, the sensing passes, the mobs looked at,
path requests and path nodes, behaviours scored, signals sent and
received, action changes and values synced. Each tier has a budget, and a
run reports each count against it with the behaviour that caused it. An
agent can then see that its mob's `stalk` asks for a path every tick, and
fix that.
