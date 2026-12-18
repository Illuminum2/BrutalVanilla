package brutalvanilla.objects;

import org.jspecify.annotations.Nullable;

/**
 * An eligible face for growths (081): the supporting block's position, the face's outward direction, the surface's
 * material role and, on a tree, the branch the block belongs to. The shared placer decides what is placed.
 */
public record Attachment(int x, int y, int z, Face face, String role, @Nullable String branch) {
}
