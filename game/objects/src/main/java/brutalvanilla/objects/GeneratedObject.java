package brutalvanilla.objects;

import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * One object's local geometry before placement.
 *
 * @param request the inputs it was generated from
 * @param blocks its blocks; branches and foliage refer to them by index
 * @param tree a tree's branches and foliage, null for other objects
 * @param attachments the faces eligible for growths
 * @param condition a fallen tree's condition, null otherwise
 * @param measures sizes in blocks for review, such as {@code height} and {@code width}
 */
public record GeneratedObject(GenerationRequest request, List<Block> blocks, @Nullable TreeStructure tree,
		List<Attachment> attachments, @Nullable Condition condition, Map<String, Integer> measures) {
}
