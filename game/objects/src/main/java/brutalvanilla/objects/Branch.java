package brutalvanilla.objects;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * One branch of a tree's structure: a stable ID that keeps its identity across ages of the same seed, its parent
 * branch (null for the trunk) and the indices of its blocks in {@link GeneratedObject#blocks()}. A branch can have no
 * blocks: it is in the structure whether or not anything shows.
 */
public record Branch(String id, @Nullable String parent, List<Integer> blocks) {
}
