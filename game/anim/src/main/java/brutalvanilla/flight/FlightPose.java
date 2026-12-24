package brutalvanilla.flight;

/**
 * How a bird in the air holds itself at one moment: everything the flight model offers to its animation. Every value
 * runs smoothly from frame to frame; angles are radians.
 *
 * @param share how far it is in the air: 1 in flight, falling to 0 over the moments after it has landed
 * @param beatPhase place in the beat, 0 to 1, only ever forward; 0 is the middle of a downstroke
 * @param beatRate beats per second
 * @param beatDepth depth of the beats, 0 in a glide to 1 for the deepest
 * @param heading the way it flies, as Minecraft's yaw
 * @param turnRate radians per second, right positive
 * @param bank right wing down positive
 * @param climb angle of its path against the ground
 * @param pitch angle of its body: along its path, and raised by the angle its wings meet the air at
 * @param strain that angle as a share of the one it stalls at
 * @param speed airspeed as a multiple of the stalling speed
 * @param flare 0 to 1: wings and tail thrown open to brake
 * @param tuck 0 to 1: wings folded for a dive
 * @param stall 0 to 1: the air torn off its wings
 * @param push 1 as its feet leave the ground, falling to 0
 */
public record FlightPose(double share, double beatPhase, double beatRate, double beatDepth, double heading,
		double turnRate, double bank, double climb, double pitch, double strain, double speed, double flare, double tuck,
		double stall, double push) {
}
