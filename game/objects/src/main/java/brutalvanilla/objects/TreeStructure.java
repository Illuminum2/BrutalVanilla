package brutalvanilla.objects;

import java.util.List;

/** A tree's connectivity: its branches, trunk first, and the indices of its foliage blocks. */
public record TreeStructure(List<Branch> branches, List<Integer> foliage) {
}
