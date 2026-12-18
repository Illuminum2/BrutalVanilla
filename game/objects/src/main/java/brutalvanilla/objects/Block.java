package brutalvanilla.objects;

/**
 * One block of an object: its position relative to the object origin (y = 0 is the first block above the ground), its
 * material role, which consumers resolve to a block, and its orientation.
 */
public record Block(int x, int y, int z, String role, Orientation orientation) {
}
