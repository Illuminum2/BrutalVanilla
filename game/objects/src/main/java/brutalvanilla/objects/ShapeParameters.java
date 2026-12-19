package brutalvanilla.objects;

/** A definition's validated shape parameters; each family and shape has its own. */
public sealed interface ShapeParameters permits ConiferParameters, BroadleafParameters, RainforestParameters,
		StiltParameters, UmbrellaParameters, BottleParameters, ShrubParameters, BoulderParameters, FieldstoneParameters {
}
