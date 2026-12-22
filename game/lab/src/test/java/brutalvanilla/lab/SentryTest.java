package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.Sentry;
import brutalvanilla.kit.Sentry.Member;
import java.util.List;
import org.junit.jupiter.api.Test;

class SentryTest {
	private static final Action LOOKOUT = new Action("lookout", "alert", new Duration(100, 800));
	private static final Member GRAZING = new Member("graze", "feeding"), WATCHING = new Member("lookout", "alert"),
			DOZING = new Member("sleep", "resting");

	@Test
	void oneSentryAtATime() {
		var marmot = new Sentry(LOOKOUT, 2, null);
		assertTrue(marmot.free(List.of()), "alone");
		assertTrue(marmot.free(List.of(GRAZING, DOZING)));
		assertFalse(marmot.free(List.of(GRAZING, WATCHING)));
	}

	@Test
	void watchesOnlyWhileOthersAreInThePlansState() {
		var zebra = new Sentry(LOOKOUT, 2, "feeding");
		assertTrue(zebra.free(List.of(DOZING, GRAZING)));
		assertFalse(zebra.free(List.of(DOZING)));
		assertFalse(zebra.free(List.of()), "alone");
		assertFalse(zebra.free(List.of(GRAZING, WATCHING)));
	}
}
