// A WebGL 2 view of block objects: one canvas behind a container's cells, each cell's rectangle showing one
// object. Blocks are unit cubes coloured by material role (roles.js), each face shaded by its direction; only
// faces between a block and air are drawn. All cells share one camera and one scale, so objects compare in
// size: drag turns them all, the wheel zooms. Orientation is not drawn until blocks have textures.

import { roleRgb } from "./roles.js";

const VERTEX = `#version 300 es
in vec3 position; in vec3 colour; uniform mat4 matrix; out vec3 tint;
void main() { gl_Position = matrix * vec4(position, 1.0); tint = colour; }`;
const FRAGMENT = `#version 300 es
precision mediump float; in vec3 tint; out vec4 outColour;
void main() { outColour = vec4(tint, 1.0); }`;

// Each face: the neighbour's offset, its shade and its corners on the unit cube.
const FACES = [
  [[1, 0, 0], 0.75, [[1, 0, 0], [1, 1, 0], [1, 1, 1], [1, 0, 1]]],
  [[-1, 0, 0], 0.75, [[0, 0, 1], [0, 1, 1], [0, 1, 0], [0, 0, 0]]],
  [[0, 1, 0], 1.0, [[0, 1, 0], [0, 1, 1], [1, 1, 1], [1, 1, 0]]],
  [[0, -1, 0], 0.5, [[0, 0, 0], [1, 0, 0], [1, 0, 1], [0, 0, 1]]],
  [[0, 0, 1], 0.88, [[0, 0, 1], [1, 0, 1], [1, 1, 1], [0, 1, 1]]],
  [[0, 0, -1], 0.88, [[1, 0, 0], [0, 0, 0], [0, 1, 0], [1, 1, 0]]],
];
const BACKGROUND = [0.93, 0.94, 0.95];
const DRAG_PIXELS = 4;          // a press that moves less is a click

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

// Column-major matrix: orthographic, turned by yaw about y then pitch about x, centre to the middle.
function viewMatrix(centre, radius, yaw, pitch, aspect) {
  const [cy, sy, cp, sp] = [Math.cos(yaw), Math.sin(yaw), Math.cos(pitch), Math.sin(pitch)];
  const rows = [[cy, 0, sy], [sp * sy, cp, -sp * cy], [-cp * sy, sp, cp * cy]];
  const scale = [1 / radius / Math.max(aspect, 1), Math.min(aspect, 1) / radius, -0.99 / radius];
  const m = new Float32Array(16);
  for (let r = 0; r < 3; r++) {
    for (let c = 0; c < 3; c++) m[c * 4 + r] = rows[r][c] * scale[r];
    m[12 + r] = -(rows[r][0] * centre[0] + rows[r][1] * centre[1] + rows[r][2] * centre[2]) * scale[r];
  }
  m[15] = 1;
  return m;
}

export class BlockView {
  constructor(container) {
    this.container = container;
    this.canvas = document.createElement("canvas");
    container.prepend(this.canvas);
    this.gl = this.canvas.getContext("webgl2");
    this.items = [];
    this.yaw = Math.PI / 5;
    this.pitch = 0.45;
    this.zoom = 1;
    if (this.gl) this.program = this.compile();
    new ResizeObserver(() => this.draw()).observe(container);
    this.listen();
  }

  compile() {
    const gl = this.gl;
    const program = gl.createProgram();
    for (const [type, source] of [[gl.VERTEX_SHADER, VERTEX], [gl.FRAGMENT_SHADER, FRAGMENT]]) {
      const shader = gl.createShader(type);
      gl.shaderSource(shader, source);
      gl.compileShader(shader);
      gl.attachShader(program, shader);
    }
    gl.linkProgram(program);
    return program;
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
    for (const item of this.items) if (item.buffer) gl.deleteBuffer(item.buffer);
    this.items = items.map(({ cell, blocks }) => {
      if (!gl || !blocks || !blocks.length) return { cell };
      const mesh = buildMesh(blocks);
      const buffer = gl.createBuffer();
      gl.bindBuffer(gl.ARRAY_BUFFER, buffer);
      gl.bufferData(gl.ARRAY_BUFFER, mesh.data, gl.STATIC_DRAW);
      return { cell, buffer, count: mesh.data.length / 6, min: mesh.min, max: mesh.max };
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
    if (!drawn.length) return;
    // One scale for all: half the largest diagonal, so the same size reads the same in every cell.
    const radius = Math.max(...drawn.map((i) => Math.hypot(...i.max.map((v, k) => v - i.min[k])) / 2)) / this.zoom;
    gl.useProgram(this.program);
    gl.enable(gl.DEPTH_TEST);
    gl.enable(gl.SCISSOR_TEST);
    const position = gl.getAttribLocation(this.program, "position");
    const colour = gl.getAttribLocation(this.program, "colour");
    const matrix = gl.getUniformLocation(this.program, "matrix");
    for (const item of drawn) {
      const r = item.cell.getBoundingClientRect();
      const [x, y, w, h] = [r.left - box.left, box.bottom - r.bottom, r.width, r.height].map((v) => Math.round(v * ratio));
      gl.viewport(x, y, w, h);
      gl.scissor(x, y, w, h);
      gl.clear(gl.DEPTH_BUFFER_BIT);
      const centre = item.min.map((v, k) => (v + item.max[k]) / 2);
      gl.uniformMatrix4fv(matrix, false, viewMatrix(centre, radius, this.yaw, this.pitch, w / h));
      gl.bindBuffer(gl.ARRAY_BUFFER, item.buffer);
      gl.enableVertexAttribArray(position);
      gl.vertexAttribPointer(position, 3, gl.FLOAT, false, 24, 0);
      gl.enableVertexAttribArray(colour);
      gl.vertexAttribPointer(colour, 3, gl.FLOAT, false, 24, 12);
      gl.drawArrays(gl.TRIANGLES, 0, item.count);
    }
  }
}
