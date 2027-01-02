package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Sweep;
import brutalvanilla.kit.StrikeContact.Aim;
import brutalvanilla.kit.StrikeContact.Pose;
import brutalvanilla.kit.StrikeContact.Result;
import java.util.Set;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Exercise the resolver with the generated form, real collision shapes and server movement. */
public final class StrikeContactChecks {
	private final GameTestHelper helper;
	private final AnimatedMob actor;
	private final Player player;
	private final Sweep sweep;
	private final Vec3 centre;

	public StrikeContactChecks(GameTestHelper helper, AnimatedMob actor, GroundPlan plan) {
		this.helper = helper;
		this.actor = actor;
		player = helper.makeMockPlayer(GameType.SURVIVAL);
		sweep = plan.threats().defend().front().forms().get(actor.form());
		centre = helper.absoluteVec(new Vec3(12.5, 2, 12.5));
		actor.snapTo(centre);
	}

	private Pose pose(float yaw) {
		actor.setYBodyRot(yaw);
		return Pose.of(actor, player);
	}

	private void check(String why, Pose from, Pose to, Result expected) {
		var aim = new Aim(from.target(), player.getBbHeight());
		var actual = StrikeContact.test(helper.getLevel(), from, to, aim, sweep, actor.bodyScale(), player);
		helper.assertTrue(actual == expected, why + " expected " + expected + ", got " + actual + " " + from + " to " + to);
	}

	public void flanks(double range, double gap) {
		double side = sweep.before().halfWidth() + player.getBbWidth() / 2.0;
		for (int sign : new int[]{-1, 1}) {
			for (float pitch : new float[]{-60, 0, 60}) {
				actor.setXRot(pitch);
				player.setPos(centre.add(range, 0, sign * (side + gap)));
				var from = pose(-90);
				check("outside", from, from, Result.MISS);
				check("turning away", from, pose(-90 - 2 * sign), Result.MISS);
				check("turning in", from, pose(-90 + 2 * sign), Result.CONTACT);
				player.setPos(centre.add(range, 0, sign * (side - gap)));
				check("touching before turning away", pose(-90), pose(-90 - 2 * sign), Result.CONTACT);
			}
		}
	}

	public void limits() {
		double half = player.getBbWidth() / 2.0;
		double near = Math.min(sweep.before().near(), sweep.hit().near()) - half;
		double far = Math.max(sweep.before().far(), sweep.hit().far()) + half;
		for (int rise : new int[]{-1, 0, 1}) {
			for (int sign : new int[]{-1, 1}) {
				player.setPos(centre.add(near + sign * .0001, rise, 0));
				check("inner edge", pose(-90), pose(-90), sign < 0 ? Result.MISS : Result.CONTACT);
				player.setPos(centre.add(far + sign * .0001, rise, 0));
				check("outer edge", pose(-90), pose(-90), sign > 0 ? Result.MISS : Result.CONTACT);
			}
		}
	}

	public void cover(double reach, int wall) {
		player.setPos(centre.add(reach * .5, 0, reach * Math.sin(Math.toRadians(60))));
		var from = pose(-90);
		var to = pose(-30);
		check("clear turn", from, to, Result.CONTACT);
		helper.setBlock(12 + wall, 3, 12, Blocks.STONE);
		check("last heading clear", to, to, Result.CONTACT);
		check("initial heading obstructed", from, to, Result.COVER);
		helper.setBlock(12 + wall, 3, 12, Blocks.AIR);

		player.setPos(centre.add(0, 0, reach));
		helper.setBlock(12 + wall - 1, 3, 12 + wall - 1, Blocks.STONE);
		check("obstacle during turn", pose(-90), pose(0), Result.COVER);
		check("obstacle after first touch", pose(0), pose(-90), Result.CONTACT);
		helper.setBlock(12 + wall - 1, 3, 12 + wall - 1, Blocks.AIR);
		check("turn with clear endpoints", pose(-45), pose(45), Result.CONTACT);
		check("yaw wrap", pose(315), pose(45), Result.CONTACT);
	}

	public void crossings() {
		player.setPos(centre.add(1.95, 0, 0));
		for (int sign : new int[]{-1, 1}) {
			Vec3 from = centre.add(0, 0, -.75 * sign);
			Vec3 to = centre.add(0, 0, .75 * sign);
			actor.snapTo(from);
			var start = pose(-90);
			check("clear start", start, start, Result.MISS);
			actor.setDeltaMovement(Vec3.ZERO);
			actor.push(to.subtract(from));
			actor.move(MoverType.SELF, actor.getDeltaMovement());
			helper.assertTrue(actor.position().distanceToSqr(to) < 1E-12, "push did not cross");
			var end = pose(-90);
			check("clear end", end, end, Result.MISS);
			check("pushed across", start, end, Result.CONTACT);

			boolean moved = actor.teleportTo(helper.getLevel(), from.x, from.y, from.z, Set.of(), -90, 0, false);
			helper.assertTrue(moved, "server teleport failed");
			check("teleported back", end, pose(-90), Result.MISS);
			actor.move(MoverType.SELF, new Vec3(0, 0, .1 * sign));
			check("moved after teleport", end, pose(-90), Result.MISS);
			actor.teleportTo(centre.x, centre.y, centre.z);
			var reset = pose(-90);
			check("teleported into reach", start, reset, Result.MISS);
			check("next interval", reset, reset, Result.CONTACT);

			for (double distance : new double[]{1.999, 2, 2.001}) {
				actor.snapTo(centre.add(0, 0, -sign * distance / 2));
				var before = pose(-90);
				actor.move(MoverType.SELF, new Vec3(0, 0, sign * distance));
				check("travel limit", before, pose(-90), distance > 2 ? Result.MISS : Result.CONTACT);
			}
		}
	}
}
