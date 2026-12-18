// A WebGL 2 view of block objects: one canvas behind a container's cells, each cell's rectangle showing one
// object. Blocks are unit cubes coloured by material role (roles.js), each face shaded by its direction; only
// faces between a block and air are drawn. All cells share one camera and one scale, so objects compare in
// size: drag turns them all, the wheel zooms. Orientation is not drawn until blocks have textures.
//
// With `ground`, each object stands on a translucent plate at y = 0 (objects.md: y = 0 is the ground layer)
// with a line per block and an arrow pointing north (-z), as the mob review's ground. The plate is drawn after
// the blocks, tested against their depth but not writing it, so what is sunk below y = 0 shows through it; a
// polygon offset puts it behind faces in its plane seen from above and in front of them seen from below. With
// `compass`, a corner gizmo shows north, east and up for the camera all cells share.

import { roleRgb } from "./roles.js";
import { t } from "./texts.js";

const BACKGROUND = [0.93, 0.94, 0.95];
const DRAG_PIXELS = 4;          // a press that moves less is a click
const GROUND_PAD = 2;           // blocks of plate beyond the object on each side
const PAD_NORTH = 3;            // on the north side, room for the arrow
const ARROW = 1.5;              // the north arrow's length in blocks
const DEPTH_SPAN = 6;           // depth clipping in unzoomed framing radii, so zooming in does not cut objects
const PLATE = [0.36, 0.42, 0.33, 0.18];
const LINE = [0.2, 0.24, 0.2, 0.55];
const NORTH = "#c23a3a";        // the gizmo's and the arrow's north, the mob review's front colour
const COMPASS = [["north", [0, 0, -1], NORTH], ["east", [1, 0, 0], "#2b8148"], ["up", [0, 1, 0], "#3352c9"]];

const VERTEX = `#version 300 es
in vec3 position; in vec3 colour; uniform mat4 matrix; out vec3 tint;
void main() { gl_Position = matrix * vec4(position, 1.0); tint = colour; }`;
const FRAGMENT = `#version 300 es
precision mediump float; in vec3 tint; out vec4 outColour;
void main() { outColour = vec4(tint, 1.0); }`;
const GROUND_VERTEX = `#version 300 es
in vec2 xz; uniform mat4 matrix; out vec2 at;
void main() { at = xz; gl_Position = matrix * vec4(xz.x, 0.0, xz.y, 1.0); }`;
// The plate, a line on every block edge, the north arrow (base at z = box.y, tip ARROW further north, centred
// on x = north), all fading out towards the plate's edge; premultiplied alpha.
const GROUND_FRAGMENT = `#version 300 es
precision highp float;
in vec2 at; uniform vec4 box; uniform float north; uniform vec4 plate; uniform vec4 line; uniform vec4 arrow;
out vec4 outColour;
float lineAt(float v, float w) { return 1.0 - smoothstep(0.0, w, abs(fract(v + 0.5) - 0.5)); }
void main() {
  vec2 w = fwidth(at);
  float edges = max(lineAt(at.x, w.x), lineAt(at.y, w.y));
  vec2 inside = min(at - box.xy, box.zw - at);
  float fade = smoothstep(0.0, 1.5, min(inside.x, inside.y));
  float ahead = box.y + ${PAD_NORTH.toFixed(1)} - at.y;
  float tip = (ahead >= 0.0 && ahead <= ${ARROW.toFixed(1)} && abs(at.x - north) <= (${ARROW.toFixed(1)} - ahead) * 0.6) ? 1.0 : 0.0;
  vec4 c = vec4(plate.rgb * plate.a, plate.a);
  float la = edges * line.a;
  c = vec4(line.rgb * la, la) + c * (1.0 - la);
  float aa = tip * arrow.a;
  c = vec4(arrow.rgb * aa, aa) + c * (1.0 - aa);
  outColour = c * fade;
}`;

// Each face: the neighbour's offset, its shade and its corners on the unit cube.
const FACES = [
  [[1, 0, 0], 0.75, [[1, 0, 0], [1, 1, 0], [1, 1, 1], [1, 0, 1]]],
  [[-1, 0, 0], 0.75, [[0, 0, 1], [0, 1, 1], [0, 1, 0], [0, 0, 0]]],
  [[0, 1, 0], 1.0, [[0, 1, 0], [0, 1, 1], [1, 1, 1], [1, 1, 0]]],
  [[0, -1, 0], 0.5, [[0, 0, 0], [1, 0, 0], [1, 0, 1], [0, 0, 1]]],
  [[0, 0, 1], 0.88, [[0, 0, 1], [1, 0, 1], [1, 1, 1], [0, 1, 1]]],
  [[0, 0, -1], 0.88, [[1, 0, 0], [0, 0, 0], [0, 1, 0], [1, 1, 0]]],
];

// Interleaved position and colour of the visible faces' triangles, and the blocks' bounds.
function buildMesh(blocks) {
  const filled = new Set(blocks.map(([x, y, z]) => `${x},${y},${z}`));
  const data = [];
  const min = [Infinity, Infinity, Infinity], max = [-Infinity, -Infinity, -Infinity];
  for (const [x, y, z, role] of blocks) {
    [x, y, z].forEach((v, i) => { min[i] = Math.min(min[i], v); max[i] = Math.max(max[i], v + 1); });
    const rgb = roleRgb(role);
    for (const [[dx, dy, dz], shade, corners] of FACES) {
      if (filled.has(`${x + dx},${y + dy},${z + dz}`)) continue;
      for (const k of [0, 1, 2, 0, 2, 3]) {
        const [cx, cy, cz] = corners[k];
        data.push(x + cx, y + cy, z + cz, rgb[0] * shade, rgb[1] * shade, rgb[2] * shade);
      }
    }
  }
  return { data: new Float32Array(data), min, max };
}

// The camera's right, up and toward-the-viewer directions: turned by yaw about y, then pitch about x.
function basis(yaw, pitch) {
  const [cy, sy, cp, sp] = [Math.cos(yaw), Math.sin(yaw), Math.cos(pitch), Math.sin(pitch)];
  return [[cy, 0, sy], [sp * sy, cp, -sp * cy], [-cp * sy, sp, cp * cy]];
}

// Column-major matrix: orthographic along basis(yaw, pitch), centre to the middle, depth over ±depth.
function viewMatrix(centre, radius, depth, yaw, pitch, aspect) {
  const rows = basis(yaw, pitch);
  const scale = [1 / radius / Math.max(aspect, 1), Math.min(aspect, 1) / radius, -1 / depth];
  const m = new Float32Array(16);
  for (let r = 0; r < 3; r++) {
    for (let c = 0; c < 3; c++) m[c * 4 + r] = rows[r][c] * scale[r];
    m[12 + r] = -(rows[r][0] * centre[0] + rows[r][1] * centre[1] + rows[r][2] * centre[2]) * scale[r];
  }
  m[15] = 1;
  return m;
}

function program(gl, vertex, fragment) {
  const linked = gl.createProgram();
  for (const [type, source] of [[gl.VERTEX_SHADER, vertex], [gl.FRAGMENT_SHADER, fragment]]) {
    const shader = gl.createShader(type);
    gl.shaderSource(shader, source);
    gl.compileShader(shader);
    gl.attachShader(linked, shader);
  }
  gl.linkProgram(linked);
  return linked;
}

// The plate under an object: its bounds widened by GROUND_PAD, more to the north; two triangles in x, z.
function plateOf(min, max) {
  const box = [Math.floor(min[0]) - GROUND_PAD, Math.floor(min[2]) - GROUND_PAD - PAD_NORTH,
    Math.ceil(max[0]) + GROUND_PAD, Math.ceil(max[2]) + GROUND_PAD];
  const [x0, z0, x1, z1] = box;
  return { box, data: new Float32Array([x0, z0, x1, z0, x1, z1, x0, z0, x1, z1, x0, z1]) };
}

// The compass gizmo as SVG: an arrow per direction from the centre, labelled; those pointing away are faded.
function compassSvg(rows) {
  const L = 28;
  const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
  const parts = COMPASS.map(([key, d, colour]) => ({
    label: t("compass_" + key), colour, dx: dot(d, rows[0]) * L, dy: -dot(d, rows[1]) * L, at: dot(d, rows[2]),
  })).sort((a, b) => a.at - b.at);
  let out = "";
  for (const p of parts) {
    const len = Math.max(Math.hypot(p.dx, p.dy), 0.001), ux = p.dx / len, uy = p.dy / len;
    const fade = p.at < -0.2 ? ' opacity=".5"' : "";
    out += `<g${fade}><line x1="0" y1="0" x2="${p.dx}" y2="${p.dy}" stroke="${p.colour}" stroke-width="2.5" `
      + `stroke-linecap="round"/><text x="${p.dx + ux * 10}" y="${p.dy + uy * 10 + 4}" text-anchor="middle" `
      + `fill="${p.colour}">${p.label}</text></g>`;
  }
  return out + '<circle class="hub" r="3"/>';
}

export class BlockView {
  // options: ground (a plate under each object), compass (the direction gizmo in the corner), notice (says so
  // in the container when the browser has no WebGL 2).
  constructor(container, { ground = false, compass = false, notice = false } = {}) {
    this.container = container;
    this.canvas = document.createElement("canvas");
    container.prepend(this.canvas);
    this.gl = this.canvas.getContext("webgl2");
    this.ground = ground;
    this.items = [];
    this.yaw = Math.PI / 5;
    this.pitch = 0.45;
    this.zoom = 1;
    if (this.gl) {
      this.program = program(this.gl, VERTEX, FRAGMENT);
      if (ground) this.groundProgram = program(this.gl, GROUND_VERTEX, GROUND_FRAGMENT);
    } else if (notice) {
      container.append(Object.assign(document.createElement("p"), { className: "nogl", textContent: t("no_webgl") }));
      container.lastChild.dataset.t = "no_webgl";
    }
    if (compass && this.gl) {
      this.compass = document.createElementNS("http://www.w3.org/2000/svg", "svg");
      this.compass.classList.add("compass");
      this.compass.setAttribute("viewBox", "-40 -40 80 80");
      container.append(this.compass);
    }
    new ResizeObserver(() => this.draw()).observe(container);
    this.listen();
  }

  // Drag turns, the wheel zooms; a click after a drag is swallowed so it does not select.
  listen() {
    let press = null, dragged = false;
    this.container.addEventListener("pointerdown", (e) => { press = [e.clientX, e.clientY]; dragged = false; });
    window.addEventListener("pointerup", () => { press = null; });
    window.addEventListener("pointermove", (e) => {
      if (!press) return;
      const [dx, dy] = [e.clientX - press[0], e.clientY - press[1]];
      if (!dragged && Math.hypot(dx, dy) < DRAG_PIXELS) return;
      dragged = true;
      press = [e.clientX, e.clientY];
      this.yaw += dx * 0.01;
      this.pitch = Math.max(-1.5, Math.min(1.5, this.pitch + dy * 0.01));
      this.draw();
    });
    this.container.addEventListener("click", (e) => { if (dragged) e.stopPropagation(); }, true);
    this.container.addEventListener("wheel", (e) => {
      e.preventDefault();
      this.zoom = Math.max(0.3, Math.min(5, this.zoom * Math.exp(-e.deltaY * 0.001)));
      this.draw();
    }, { passive: false });
  }

  // items: [{cell, blocks}], blocks null for a cell that shows nothing (a failed object).
  show(items) {
    const gl = this.gl;
    for (const item of this.items) for (const buffer of [item.buffer, item.plate]) if (buffer) gl.deleteBuffer(buffer);
    const upload = (data) => {
      const buffer = gl.createBuffer();
      gl.bindBuffer(gl.ARRAY_BUFFER, buffer);
      gl.bufferData(gl.ARRAY_BUFFER, data, gl.STATIC_DRAW);
      return buffer;
    };
    this.items = items.map(({ cell, blocks }) => {
      if (!gl || !blocks || !blocks.length) return { cell };
      const mesh = buildMesh(blocks);
      const item = { cell, buffer: upload(mesh.data), count: mesh.data.length / 6, min: mesh.min, max: mesh.max };
      if (this.ground) {
        const plate = plateOf(mesh.min, mesh.max);
        Object.assign(item, { plate: upload(plate.data), box: plate.box });
      }
      return item;
    });
    this.draw();
  }

  draw() {
    const gl = this.gl;
    if (!gl) return;
    const ratio = window.devicePixelRatio || 1;
    const box = this.container.getBoundingClientRect();
    this.canvas.width = Math.round(box.width * ratio);
    this.canvas.height = Math.round(box.height * ratio);
    gl.disable(gl.SCISSOR_TEST);
    gl.viewport(0, 0, this.canvas.width, this.canvas.height);
    gl.clearColor(...BACKGROUND, 1);
    gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
    const drawn = this.items.filter((item) => item.buffer);
    if (this.compass) this.compass.innerHTML = drawn.length ? compassSvg(basis(this.yaw, this.pitch)) : "";
    if (!drawn.length) return;
    // One scale for all: half the largest diagonal, so the same size reads the same in every cell.
    const reach = Math.max(...drawn.map((i) => Math.hypot(...i.max.map((v, k) => v - i.min[k])) / 2));
    const radius = reach / this.zoom;
    gl.enable(gl.DEPTH_TEST);
    gl.enable(gl.SCISSOR_TEST);
    for (const item of drawn) {
      const r = item.cell.getBoundingClientRect();
      const [x, y, w, h] = [r.left - box.left, box.bottom - r.bottom, r.width, r.height].map((v) => Math.round(v * ratio));
      gl.viewport(x, y, w, h);
      gl.scissor(x, y, w, h);
      gl.clear(gl.DEPTH_BUFFER_BIT);
      const centre = item.min.map((v, k) => (v + item.max[k]) / 2);
      const matrix = viewMatrix(centre, radius, reach * DEPTH_SPAN, this.yaw, this.pitch, w / h);
      this.drawBlocks(item, matrix);
      if (item.plate) this.drawPlate(item, matrix);
    }
  }

  drawBlocks(item, matrix) {
    const gl = this.gl, p = this.program;
    gl.useProgram(p);
    gl.uniformMatrix4fv(gl.getUniformLocation(p, "matrix"), false, matrix);
    gl.bindBuffer(gl.ARRAY_BUFFER, item.buffer);
    const position = gl.getAttribLocation(p, "position"), colour = gl.getAttribLocation(p, "colour");
    gl.enableVertexAttribArray(position);
    gl.vertexAttribPointer(position, 3, gl.FLOAT, false, 24, 0);
    gl.enableVertexAttribArray(colour);
    gl.vertexAttribPointer(colour, 3, gl.FLOAT, false, 24, 12);
    gl.drawArrays(gl.TRIANGLES, 0, item.count);
    gl.disableVertexAttribArray(position);
    gl.disableVertexAttribArray(colour);
  }

  // After the blocks: blended, depth-tested, writing no depth; behind faces in its plane from above.
  drawPlate(item, matrix) {
    const gl = this.gl, p = this.groundProgram;
    const above = this.pitch >= 0 ? 1 : -1;
    gl.useProgram(p);
    gl.uniformMatrix4fv(gl.getUniformLocation(p, "matrix"), false, matrix);
    gl.uniform4fv(gl.getUniformLocation(p, "box"), item.box);
    gl.uniform1f(gl.getUniformLocation(p, "north"), (item.min[0] + item.max[0]) / 2);
    gl.uniform4fv(gl.getUniformLocation(p, "plate"), PLATE);
    gl.uniform4fv(gl.getUniformLocation(p, "line"), LINE);
    gl.uniform4fv(gl.getUniformLocation(p, "arrow"), [...[1, 3, 5].map((i) => parseInt(NORTH.slice(i, i + 2), 16) / 255), 0.85]);
    gl.depthMask(false);
    gl.enable(gl.BLEND);
    gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    gl.enable(gl.POLYGON_OFFSET_FILL);
    gl.polygonOffset(above, above * 4);
    gl.bindBuffer(gl.ARRAY_BUFFER, item.plate);
    const xz = gl.getAttribLocation(p, "xz");
    gl.enableVertexAttribArray(xz);
    gl.vertexAttribPointer(xz, 2, gl.FLOAT, false, 0, 0);
    gl.drawArrays(gl.TRIANGLES, 0, 6);
    gl.disableVertexAttribArray(xz);
    gl.disable(gl.POLYGON_OFFSET_FILL);
    gl.disable(gl.BLEND);
    gl.depthMask(true);
  }
}
