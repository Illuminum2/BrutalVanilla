package brutalvanilla.objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Set;

/**
 * A tree's {@code growth} parameter: height and radius by age, from points {@code [{age, height, radius}]} that run
 * from age 0 to 1. Heights never fall, so a tree keeps its trunk as it ages.
 *
 * @param height height in blocks by age
 * @param radius crown radius in blocks by age
 */
record Growth(Curve height, Curve radius) {

	static Growth read(Fields f, JsonElement json, String path) {
		JsonArray growth = f.array(json, path);
		if (growth.size() < 2) {
			throw f.error(path, "expected at least two growth points");
		}
		double[] ages = new double[growth.size()];
		double[] heights = new double[growth.size()];
		double[] radii = new double[growth.size()];
		for (int i = 0; i < growth.size(); i++) {
			String pointPath = Fields.at(path, i);
			JsonObject point = f.object(growth.get(i), pointPath);
			f.only(point, pointPath, Set.of("age", "height", "radius"));
			ages[i] = f.number(f.required(point, "age", pointPath), Fields.at(pointPath, "age"), 0, 1);
			heights[i] = f.number(f.required(point, "height", pointPath), Fields.at(pointPath, "height"), 1, 256);
			radii[i] = f.number(f.required(point, "radius", pointPath), Fields.at(pointPath, "radius"), 0, 32);
			if (i > 0 && ages[i] <= ages[i - 1]) {
				throw f.error(Fields.at(pointPath, "age"), "growth ages must rise");
			}
			if (i > 0 && heights[i] < heights[i - 1]) {
				throw f.error(Fields.at(pointPath, "height"), "height may not fall with age: the trunk is kept");
			}
		}
		if (ages[0] != 0 || ages[ages.length - 1] != 1) {
			throw f.error(path, "growth must run from age 0 to age 1");
		}
		return new Growth(new Curve(ages, heights), new Curve(ages, radii));
	}
}
