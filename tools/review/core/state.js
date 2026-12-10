// The page's shared state, and what the pipeline's entry hands the core (pipeline). Every module of the core reads
// and changes `state` directly; a pipeline adds the fields only it uses (the mob: the concept, the variant shown,
// the inset, an approval being sent). `pipeline` is filled once by start() (page.js) before the page is built.

function storedLanguage() {
  try { return localStorage.getItem("review-lang"); } catch { return null; }
}

export const state = {
  lang: storedLanguage() || ((navigator.language || "en").toLowerCase().startsWith("de") ? "de" : "en"),
  de: {},                       // the review/de.json of what is reviewed
  info: null,
  tab: "",                      // the tab shown, one of pipeline.tabs (the pipeline sets the first)
  model: new URLSearchParams(location.search).get("model") || "",
  compare: "",                  // the model shown beside the main one, in the second viewer
  yaw: 45, pitch: 30, zoom: 1, grid: false, flat: false,
  rotation: false,              // the rotation notation's rings at the model's centre or the marked part's pivot
  animation: "", time: 0,
  playing: false,
  hold: false,                  // an action's loop section is held: playing turns back at its end
  over: "", standing: false,    // what the row adds to the animation: the clip under it, the ambients
  clock: 0,                     // seconds the added clips have run on beyond the time: they go on when playing turns back
  notes: null,
  refs: [],
  sheet: false,                 // the texture sheet beside the model (on a tab where the model has its texture)
  pending: null,                // what the open note box is about: {kind: model|ref|heading|card|general, ...}
  markNote: null,               // the note on the model whose point the marker shows
  shownNote: null,              // the note last opened from the list: its points on the sheet and references are marked
  agent: { waiting: false, messages: [] },
};

// What is the pipeline's own: its tabs and words, and the parts of the page the core calls back into. The defaults
// are what a page without them would do.
export const pipeline = {
  // tab id -> what the tab shows, each true or left out: model (the model viewer; else the tab has a page of its
  // own, like the mob's concept), flat (always flat grey), texture (the model has its texture there: the texture
  // sheet and the paint tool), play (playback of the animations), captions (each viewer names its model)
  tabs: {},
  clipKinds: [],                // the kinds of clip the play data knows, in the animation dropdown's order
  extraSlots: [],               // views drawn after the viewers at the first one's camera (the mob's inset), see models.js
  relabel() {},                 // draws the pipeline's own parts again after the language or its texts changed
  loadInfo: async () => {},     // reads /api/info into state.info again and shows what it says
  renderTabs() {},              // the tabs after the notes changed (what a stage's progress opens)
  renderSign() {},              // the sign-off bar after the notes or the agent changed
  restore(note) {},             // shows what a note was written on: its tab, view, model and pictures
  noteStage: () => "",          // the stage a note the open note box sends belongs to (state.pending)
  modelLabel: (file) => file,   // a model file's name on the page: a viewer's caption
  noteTags: () => [],           // elements beside a note's stage in its card (the mob: which variant it is on)
  noteFields: () => ({}),       // what a note on a target of the pipeline's own sends besides its text (state.pending)
  stages: () => [],             // the asset's stages in order, for the sign-off bar
  lastStage: () => "",          // the stage whose approval is Ship
  hasVariants: () => false,     // whether variants are approved after the last stage (the mob's forms and coats)
  reached: () => true,          // whether a tab is open to the reviewer yet
  showTab() {},                 // shows a tab
  describeTarget: () => null,   // what a note on a target the pipeline knows is on (a heading, a card table), or null
};

// Whether a tab shows something of pipeline.tabs: "model", "flat", "texture", "play" or "captions".
export function tabHas(feature, tab = state.tab) {
  return Boolean((pipeline.tabs[tab] || {})[feature]);
}
