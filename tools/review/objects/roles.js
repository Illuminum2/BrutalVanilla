// The material roles' look in the review: a colour each, and later a texture path per role
// (architecture/interfaces/objects.md, "Age, materials and attachments"). A role the palette does not
// know is drawn grey; definitions may extend the vocabulary.

export const ROLES = {
  wood: { colour: "#b08850", texture: null },
  bark: { colour: "#5a4128", texture: null },
  branch: { colour: "#7a5a36", texture: null },
  exposed_wood: { colour: "#a89878", texture: null },
  rotten_wood: { colour: "#4a3c2c", texture: null },
  foliage: { colour: "#3f6b3a", texture: null },
  root: { colour: "#6e5638", texture: null },
  bed: { colour: "#8a8a86", texture: null },
  vein: { colour: "#c9c3b4", texture: null },
  inclusion: { colour: "#5d6470", texture: null },
  soil: { colour: "#6b4e34", texture: null },
  sediment: { colour: "#a8946c", texture: null },
  litter: { colour: "#7d6a3e", texture: null },
  stem: { colour: "#5f8a3c", texture: null },
  leaf: { colour: "#4f8a3f", texture: null },
  flower: { colour: "#d6c04a", texture: null },
  fruit: { colour: "#b8452f", texture: null },
};
const UNKNOWN = "#a0a0a0";

export function roleColour(role) {
  return (ROLES[role] || {}).colour || UNKNOWN;
}

// [r, g, b] in 0..1 of a role's colour.
export function roleRgb(role) {
  const hex = roleColour(role);
  return [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255);
}
