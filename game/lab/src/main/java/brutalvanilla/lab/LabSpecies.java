package brutalvanilla.lab;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.anim.Clip;
import brutalvanilla.lab.gen.BisonPlay;
import brutalvanilla.lab.gen.DomesticSheepPlay;
import brutalvanilla.lab.gen.PlainsZebraPlay;
import brutalvanilla.lab.gen.RedDeerPlay;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** The species the lab can show: each one's id, generated play data and play format. */
public enum LabSpecies {
	BISON("bison", BisonPlay.RIG, BisonPlay.FORMAT),
	DOMESTIC_SHEEP("domestic_sheep", DomesticSheepPlay.RIG, DomesticSheepPlay.FORMAT),
	PLAINS_ZEBRA("plains_zebra", PlainsZebraPlay.RIG, PlainsZebraPlay.FORMAT),
	RED_DEER("red_deer", RedDeerPlay.RIG, RedDeerPlay.FORMAT);

	private final String id;
	private final AnimRig rig;
	private final int playFormat;

	LabSpecies(String id, AnimRig rig, int playFormat) {
		this.id = id;
		this.rig = rig;
		this.playFormat = playFormat;
	}

	public String id() {
		return id;
	}

	public AnimRig rig() {
		return rig;
	}

	public int playFormat() {
		return playFormat;
	}

	/** The species' actions, by name. */
	public List<String> actions() {
		return rig.clips().stream().filter(c -> c.play() == Clip.Play.ACTION).map(Clip::name).toList();
	}

	/** The species' gaits, by name. */
	public List<String> gaits() {
		return rig.clips().stream().filter(c -> c.play() == Clip.Play.GAIT).map(Clip::name).toList();
	}

	public boolean hasAction(String name) {
		return actions().contains(name);
	}

	public boolean hasGait(String name) {
		return gaits().contains(name);
	}

	/** The species with this id, null for one the lab does not know. */
	public static @Nullable LabSpecies byId(String id) {
		for (LabSpecies species : values()) {
			if (species.id.equals(id)) {
				return species;
			}
		}
		return null;
	}
}
