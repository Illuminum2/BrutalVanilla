package brutalvanilla.kit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.util.RandomSource;

/**
 * Who is in a group of one species that starts in the wild, as its plan's {@code social} tells it. A group is made of
 * mothers, each with her young right after her, and the males its form lives with. The shares are estimates.
 *
 * @param form the plan's {@code social.form}
 * @param malesApart whether grown males live apart from the mothers ({@code social.males = "apart"})
 * @param young the share of a year that a young one stays with its mother, 0 for young that go their own way
 * @param old whether the species has a form for old males
 */
public record GroupMakeup(Form form, boolean malesApart, double young, boolean old) {
	/** Mothers to one male where the sexes live together in a herd or a colony. */
	private static final int MOTHERS_PER_MALE = 3;
	/** One group in so many is of males, where they live apart: a herd of them, or in a family species a lone one. */
	private static final int MALE_HERD_ONE_IN = 3;
	private static final int LONE_MALE_ONE_IN = 4;
	/** Mothers with a young one among those that could have it: outside a family not every one bears each year. */
	private static final double BEARING = 0.5;

	public enum Form {
		ALONE, PAIR, FAMILY, HERD, COLONY
	}

	public enum Role {
		FEMALE, MALE, OLD_MALE, YOUNG
	}

	/** The members of a group of {@code size}, each young one after its mother; fewer only where a male lives alone. */
	public List<Role> draw(int size, RandomSource random) {
		if (malesApart && random.nextInt(form == Form.FAMILY ? LONE_MALE_ONE_IN : MALE_HERD_ONE_IN) == 0) {
			return form == Form.FAMILY ? List.of(old && random.nextBoolean() ? Role.OLD_MALE : Role.MALE)
					: Collections.nCopies(size, Role.MALE);
		}
		if (size == 1) {
			return List.of(either(random));
		}
		List<Role> group = new ArrayList<>();
		for (int mothers = 1; group.size() < size; mothers++) {
			if (form == Form.ALONE && mothers > 1) {
				group.add(either(random));
				continue;
			}
			group.add(Role.FEMALE);
			if (group.size() < size && maleWith(mothers)) {
				group.add(Role.MALE);
			}
			if (group.size() < size && random.nextDouble() < (form == Form.FAMILY ? young : young * BEARING)) {
				group.add(Role.YOUNG);
			}
		}
		return group;
	}

	/** The mean number of members where the sizes asked for have this mean. */
	public double meanSize(double asked) {
		return malesApart && form == Form.FAMILY ? asked + (1 - asked) / LONE_MALE_ONE_IN : asked;
	}

	/** Whether a male comes with this mother, the first being 1. */
	private boolean maleWith(int mother) {
		return !malesApart && switch (form) {
			case ALONE -> false;
			case PAIR -> true;
			case FAMILY -> mother == 1;
			case HERD, COLONY -> mother % MOTHERS_PER_MALE == 1;
		};
	}

	private static Role either(RandomSource random) {
		return random.nextBoolean() ? Role.FEMALE : Role.MALE;
	}
}
