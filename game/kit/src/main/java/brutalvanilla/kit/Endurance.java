package brutalvanilla.kit;

/**
 * How long an animal holds its run, worked out from its plan ({@code tools/endurance.py}): the words of a bird's
 * {@link brutalvanilla.flight.Airframe}.
 *
 * @param run its top speed on the ground, in blocks a second
 * @param burst seconds rested to spent at that speed
 * @param stamina the share of that speed it holds after, for as long as it likes
 * @param drop blocks it drops unhurt and at its pace as it runs down a slope, 0 for as any animal falls
 */
public record Endurance(float run, float burst, float stamina, int drop) {}
