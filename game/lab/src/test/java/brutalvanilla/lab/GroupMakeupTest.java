package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroupMakeup;
import brutalvanilla.kit.GroupMakeup.Form;
import brutalvanilla.kit.GroupMakeup.Role;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** What groups of each social form are made of, over many draws. */
class GroupMakeupTest {
	private static final int DRAWS = 4000;

	private static List<List<Role>> draws(GroupMakeup makeup, int size) {
		RandomSource random = RandomSource.create(7);
		return IntStream.range(0, DRAWS).mapToObj(i -> makeup.draw(size, random)).toList();
	}

	private static int count(List<Role> group, Role role) {
		return Collections.frequency(group, role);
	}

	private static double share(List<List<Role>> groups, Role role) {
		return groups.stream().mapToDouble(group -> (double) count(group, role) / group.size()).average().orElseThrow();
	}

	@Test
	void everyYoungOneComesAfterItsMother() {
		for (Form form : Form.values()) {
			for (boolean apart : new boolean[] {false, true}) {
				for (List<Role> group : draws(new GroupMakeup(form, apart, 1, true), 6)) {
					for (int end = 1; end <= group.size(); end++) {
						List<Role> placed = group.subList(0, end);
						assertTrue(count(placed, Role.YOUNG) <= count(placed, Role.FEMALE), form + ": " + placed);
					}
				}
			}
		}
	}

	@Test
	void aFamilyHasOneMaleAndAPairOneEach() {
		draws(new GroupMakeup(Form.FAMILY, false, 1, false), 6)
				.forEach(group -> assertEquals(List.of(Role.FEMALE, Role.MALE, Role.YOUNG, Role.FEMALE, Role.YOUNG, Role.FEMALE), group));
		draws(new GroupMakeup(Form.PAIR, false, 1, false), 2)
				.forEach(group -> assertEquals(List.of(Role.FEMALE, Role.MALE), group));
	}

	@Test
	void malesThatLiveApartAreNeverWithMothers() {
		GroupMakeup herd = new GroupMakeup(Form.HERD, true, 1, true);
		List<List<Role>> herds = draws(herd, 5);
		herds.forEach(group -> assertTrue(group.size() == 5 && (count(group, Role.MALE) == 5 || count(group, Role.MALE) == 0),
				group.toString()));
		assertEquals(1 / 3.0, share(herds, Role.MALE), 0.03);

		GroupMakeup sounder = new GroupMakeup(Form.FAMILY, true, 0.8, true);
		List<List<Role>> sounders = draws(sounder, 5);
		sounders.forEach(group -> assertTrue(group.size() == 1 || group.size() == 5 && group.getFirst() == Role.FEMALE
				&& count(group, Role.MALE) == 0 && count(group, Role.OLD_MALE) == 0, group.toString()));
		assertEquals(1 / 8.0, share(sounders, Role.OLD_MALE), 0.02);
		assertEquals(sounder.meanSize(5), sounders.stream().mapToInt(List::size).average().orElseThrow(), 0.1);
	}

	@Test
	void oneAloneIsGrownAndOfEitherSex() {
		List<List<Role>> bears = draws(new GroupMakeup(Form.ALONE, false, 1, true), 1);
		assertEquals(0.5, share(bears, Role.FEMALE), 0.03);
		assertEquals(0.5, share(bears, Role.MALE), 0.03);
	}

	@Test
	void youngThatGoTheirOwnWayAreInNoGroup() {
		for (Form form : Form.values()) {
			assertEquals(0, share(draws(new GroupMakeup(form, false, 0, false), 6), Role.YOUNG), form.toString());
		}
	}
}
