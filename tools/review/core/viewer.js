// The model viewer of the review page: draws the scene the review server computed (/api/scene) with
// WebGL 2. The server does every piece of model maths: each cube comes with its faces in its own rest
// coordinates and its world matrix, an animation with the cubes' matrices per frame (/api/frames). This
// file only places boxes with those matrices, with the camera of render.camera_view (same yaw, pitch,
// zoom and framing for the same width and height in CSS pixels), so a note's camera shows the same view
// in `preview --camera`. Where WebGL 2 is missing, ImageViewer shows the server's own image instead.
//
// Faces of two cubes that lie in one plane and overlap (a flat plane on a cube's face, two flush boxes)
// fight in the depth buffer: the two cubes' matrices round their depths differently, so the winner
// changes from pixel to pixel and with every turn of the camera. `check` reports such faces; the game
// keeps the picture stable in an order of its own (the kit's `DrawOrder`). Here each cube is pushed back by
// a few steps of the depth buffer per place in the model's order, so of two faces in one plane the
// cube earlier in the model wins, as in the server's renderer, which keeps the face drawn first on a tie.
//
// The ground plate is drawn after the model, translucent, tested against the model's depth but not writing
// it: seen from above it is behind what of the model stands on it, seen from below in front, fragment by
// fragment (a leg reaching below y = 0 in a step goes behind the plate). Its triangles are clipped with
// GROUND_DEPTH so the wide plate is not cut off, but each fragment writes the depth MODEL_DEPTH gives it,
// clamped to the depth range, so both are compared on one scale. Where the plate and a face lie in one
// plane (the soles), the plate is moved a few tie steps behind from above and in front from below.
//
// The page imports it as a namespace: `import * as Viewer from "./viewer.js"`.

const MODEL_DEPTH = 3;          // the model's clip depth: this many framing radii in front of and behind the centre
const GROUND_DEPTH = 16;        // the ground plate's clipping (its depth is compared on MODEL_DEPTH's scale)
const TIE_STEPS = 16;           // depth buffer steps between one cube and the next, beyond float rounding
const GROUND_PAD = 16;          // units of ground plate beyond the model at rest on each side
const GRID_DARKEN = 0.6;        // as render._draw_grid

// (right, up, toward) of render.camera_basis; exact at quarter turns like the server.
function cosSin(degrees) {
  const q = degrees / 90;
  if (Number.isInteger(q)) return [[1, 0], [0, 1], [-1, 0], [0, -1]][((q % 4) + 4) % 4];
  const a = degrees * Math.PI / 180;
  return [Math.cos(a), Math.sin(a)];
}

function cameraBasis(yaw, pitch) {
  const [cy, sy] = cosSin(yaw);
  const [cp, sp] = cosSin(pitch);
  const toward = [-sy * cp, sp, -cy * cp];
  const up = [sy * sp, cp, cy * sp];
  const right = [up[1] * toward[2] - up[2] * toward[1], up[2] * toward[0] - up[0] * toward[2],
    up[0] * toward[1] - up[1] * toward[0]];
  return { right, up, toward };
}

const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];

// The screen mapping of render.camera_view for a view of width x height CSS pixels:
// pixel x = ox + p.right * ppu, pixel y = oy - p.up * ppu.
function framing(scene, camera, width, height) {
  const f = scene.frame;
  const basis = cameraBasis(camera.yaw, camera.pitch);
  const avail = Math.min(width - 2 * f.margin, height - f.header - f.label - 2 * f.margin);
  const ppu = camera.zoom * avail / (2 * f.radius);
  const rowY = f.header + (height - f.header - f.label) / 2;
  const ox = width / 2 - dot(f.centre, basis.right) * ppu;
  const oy = rowY + dot(f.centre, basis.up) * ppu;
  return { basis, ppu, ox, oy, width, height };
}

function project(fr, p) {
  return [fr.ox + dot(p, fr.basis.right) * fr.ppu, fr.oy - dot(p, fr.basis.up) * fr.ppu];
}

// Where the ground's front arrow is (its tip's far side), for its label.
function frontPoint(scene) {
  const { min, max } = scene.bounds;
  return [(min[0] + max[0]) / 2, 0, min[2] - 3 - 6];
}

// A cube's matrix in the shown frame: the pose's, else its rest matrix (column-major, 16 numbers).
function cubeMatrix(scene, pose, i) {
  return pose ? pose.subarray(16 * i, 16 * i + 16) : scene.cubes[i].matrix;
}

// Each cube's box in its own rest coordinates, from its faces' corners; kept per scene.
const boxes = new WeakMap();
function cubeBoxes(scene) {
  if (!boxes.has(scene)) {
    boxes.set(scene, scene.cubes.map((cube) => {
      const lo = [Infinity, Infinity, Infinity], hi = [-Infinity, -Infinity, -Infinity];
      for (const f of cube.faces) {
        for (let k = 0; k < 12; k++) {
          lo[k % 3] = Math.min(lo[k % 3], f.corners[k]);
          hi[k % 3] = Math.max(hi[k % 3], f.corners[k]);
        }
      }
      return [lo, hi];
    }));
  }
  return boxes.get(scene);
}

// Whether a ray from point towards the camera (along toward) passes through a cube of the shown frame: the
// model covers the point. Each cube is a box in its own coordinates, the ray taken into them by the inverse
// of the cube's matrix; transparent texels count as covering.
function covers(scene, pose, point, toward) {
  if (!scene) return false;
  const all = cubeBoxes(scene);
  for (let i = 0; i < all.length; i++) {
    const [lo, hi] = all[i];
    if (!(lo[0] <= hi[0])) continue;                        // no faces
    const m = cubeMatrix(scene, pose, i);
    const inv = invert3([m[0], m[1], m[2], m[4], m[5], m[6], m[8], m[9], m[10]]);
    if (!inv) continue;
    const rel = [point[0] - m[12], point[1] - m[13], point[2] - m[14]];
    const o = mul3(inv, rel), d = mul3(inv, toward);
    let near = 1e-3, far = Infinity;                       // past the point itself
    for (let a = 0; a < 3 && near <= far; a++) {
      if (Math.abs(d[a]) < 1e-12) {
        if (o[a] < lo[a] || o[a] > hi[a]) far = -Infinity;
        continue;
      }
      const t0 = (lo[a] - o[a]) / d[a], t1 = (hi[a] - o[a]) / d[a];
      near = Math.max(near, Math.min(t0, t1));
      far = Math.min(far, Math.max(t0, t1));
    }
    if (near <= far) return true;
  }
  return false;
}

// The inverse of a 3 x 3 matrix given by its columns (flat, column-major), or null when singular.
function invert3(m) {
  const [a, b, c, d, e, f, g, h, k] = m;             // columns (a, b, c), (d, e, f), (g, h, k)
  const A = e * k - f * h, B = f * g - d * k, C = d * h - e * g;
  const det = a * A + b * B + c * C;
  if (Math.abs(det) < 1e-12) return null;
  return [A / det, (c * h - b * k) / det, (b * f - c * e) / det,
    B / det, (a * k - c * g) / det, (c * d - a * f) / det,
    C / det, (b * g - a * h) / det, (a * e - b * d) / det];
}

const mul3 = (m, v) => [m[0] * v[0] + m[3] * v[1] + m[6] * v[2], m[1] * v[0] + m[4] * v[1] + m[7] * v[2],
  m[2] * v[0] + m[5] * v[1] + m[8] * v[2]];

// Where cube i's part turns about in the shown frame: the scene's pivot through the cube's matrix, or null for a
// cube outside every group.
function pivotOf(scene, pose, i) {
  const p = scene && scene.cubes[i] && scene.cubes[i].pivot;
  if (!p) return null;
  const m = cubeMatrix(scene, pose, i);
  return [0, 1, 2].map((a) => m[a] * p[0] + m[4 + a] * p[1] + m[8 + a] * p[2] + m[12 + a]);
}

const VERTEX = `#version 300 es
in vec3 aPos; in vec2 aUv; in vec4 aRect; in vec3 aNormal;
uniform mat4 uView; uniform mat4 uModel; uniform vec3 uToward; uniform vec4 uShade; uniform float uBias;
out vec2 vUv; flat out vec4 vRect; flat out float vShade; flat out float vFacing;
void main() {
  gl_Position = uView * (uModel * vec4(aPos, 1.0));
  gl_Position.z += uBias * gl_Position.w;                // this cube's place in the model order: later is behind
  vec3 n = mat3(uModel) * aNormal;
  float len = length(n);
  n = len > 0.0 ? n / len : aNormal;
  // render.shade: a mix of the face brightnesses by the squared normal, rounded to 1/256
  float light = n.x * n.x * uShade.z + n.z * n.z * uShade.y + n.y * n.y * (n.y > 0.0 ? uShade.x : uShade.w);
  vShade = floor(min(1.0, light) * 256.0 + 0.5) / 256.0;
  vFacing = dot(n, uToward);
  vUv = aUv;
  vRect = aRect;
}`;

const FRAGMENT = `#version 300 es
precision highp float;
in vec2 vUv; flat in vec4 vRect; flat in float vShade; flat in float vFacing;
uniform sampler2D uTex; uniform bool uTextured; uniform bool uGrid; uniform vec3 uGrey; uniform float uCutout;
uniform float uEdge;
out vec4 color;
void main() {
  if (vFacing <= 1e-9) discard;                          // back faces are culled, as in the game
  // the nearest texel, kept inside the face's own rectangle so edges never bleed (render.Canvas.triangle)
  float tu = clamp(floor(vUv.x), vRect.x, vRect.z - 1.0);
  float tv = clamp(floor(vUv.y), vRect.y, vRect.w - 1.0);
  vec3 c = uGrey;
  if (uTextured) {
    ivec2 size = textureSize(uTex, 0);
    if (tu < 0.0 || tv < 0.0 || tu >= float(size.x) || tv >= float(size.y)) discard;
    vec4 texel = texelFetch(uTex, ivec2(tu, tv), 0);
    if (texel.a * 255.0 < uCutout - 0.5) discard;
    c = texel.rgb;
  }
  c = floor(c * 255.0 * vShade + 0.5) / 255.0;
  if (!uTextured) {
    // flat grey: a one pixel outline at the face's own rectangle, so boxes of the same grey still read
    vec2 w = fwidth(vUv);
    vec2 edge = min(vUv - vRect.xy, vRect.zw - vUv);
    if (edge.x < w.x || edge.y < w.y) c *= uEdge;
  }
  if (uGrid) {
    vec2 w = fwidth(vUv);
    vec2 f = fract(vUv);
    if (f.x < w.x || f.y < w.y) c *= ${GRID_DARKEN};
  }
  color = vec4(c, 1.0);
}`;

const GROUND_VERTEX = `#version 300 es
in vec2 aXz; uniform mat4 uView; out vec2 vXz;
void main() { vXz = aXz; gl_Position = uView * vec4(aXz.x, 0.0, aXz.y, 1.0); }`;

// The ground plate on y = 0: a soft plate, a block grid (16 units), a fainter texel grid while it is
// wide enough to read, and an arrow pointing the way the mob faces (-z).
const GROUND_FRAGMENT = `#version 300 es
precision highp float;
in vec2 vXz;
uniform vec4 uPlate; uniform vec4 uLine; uniform vec4 uArrow; uniform vec4 uBox; uniform vec3 uFront;
uniform vec3 uToward; uniform vec3 uDepth;   // the model's depth scale: centre, half depth, this plate's tie offset
out vec4 color;
float lineAt(float v, float step, float w) {
  float d = abs(fract(v / step + 0.5) - 0.5) * step;
  return 1.0 - smoothstep(0.0, w, d);
}
void main() {
  vec2 w = fwidth(vXz);
  float px = max(w.x, w.y);
  vec2 edge = min(vXz - uBox.xy, uBox.zw - vXz);
  float fade = smoothstep(0.0, 12.0, min(edge.x, edge.y));
  float block = max(lineAt(vXz.x, 16.0, px), lineAt(vXz.y, 16.0, px));
  float texel = max(lineAt(vXz.x, 1.0, px * 0.75), lineAt(vXz.y, 1.0, px * 0.75)) * (1.0 - smoothstep(0.18, 0.45, px));
  float line = max(block, texel * 0.35);
  // the front arrow: base at z = uFront.z, its tip uFront.y further in front, centred on x = uFront.x
  float ahead = uFront.z - vXz.y;
  float arrow = (ahead >= 0.0 && ahead <= uFront.y && abs(vXz.x - uFront.x) <= (uFront.y - ahead) * 0.6) ? 1.0 : 0.0;
  // premultiplied: the plate, the lines over it, the arrow over both, all fading out at the plate's edge
  vec4 c = vec4(uPlate.rgb * uPlate.a, uPlate.a);
  float la = line * uLine.a;
  c = vec4(uLine.rgb * la, la) + c * (1.0 - la);
  float aa = arrow * uArrow.a;
  c = vec4(uArrow.rgb * aa, aa) + c * (1.0 - aa);
  color = c * fade;
  float z = (uDepth.x - (vXz.x * uToward.x + vXz.y * uToward.z)) / uDepth.y + uDepth.z;   // as the model's clip z
  gl_FragDepth = clamp(z * 0.5 + 0.5, 0.0, 1.0);
}`;

function compile(gl, vertex, fragment) {
  const program = gl.createProgram();
  for (const [type, source] of [[gl.VERTEX_SHADER, vertex], [gl.FRAGMENT_SHADER, fragment]]) {
    const shader = gl.createShader(type);
    gl.shaderSource(shader, source);
    gl.compileShader(shader);
    if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(shader));
    gl.attachShader(program, shader);
  }
  gl.linkProgram(program);
  if (!gl.getProgramParameter(program, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(program));
  const at = {};
  const n = gl.getProgramParameter(program, gl.ACTIVE_UNIFORMS);
  for (let i = 0; i < n; i++) { const u = gl.getActiveUniform(program, i); at[u.name] = gl.getUniformLocation(program, u.name); }
  return { program, at };
}

// A CSS colour as [r, g, b, a] in 0..1, read from a custom property of an element.
function cssColor(element, name) {
  const probe = document.createElement("span");
  probe.style.color = getComputedStyle(element).getPropertyValue(name).trim() || "transparent";
  element.append(probe);
  const m = getComputedStyle(probe).color.match(/[\d.]+/g).map(Number);
  probe.remove();
  return [m[0] / 255, m[1] / 255, m[2] / 255, m.length > 3 ? m[3] : 1];
}

class GLViewer {
  static supported() {
    try { return Boolean(document.createElement("canvas").getContext("webgl2")); } catch { return false; }
  }

  constructor(box) {
    this.box = box;
    this.canvas = document.createElement("canvas");
    this.canvas.className = "glview";
    box.prepend(this.canvas);
    const gl = this.canvas.getContext("webgl2", { antialias: true, premultipliedAlpha: true, alpha: true, depth: true,
      stencil: false });
    this.gl = gl;
    this.tieStep = TIE_STEPS * 2 / 2 ** (gl.getParameter(gl.DEPTH_BITS) || 16);   // in clip depth
    this.model = compile(gl, VERTEX, FRAGMENT);
    this.ground = compile(gl, GROUND_VERTEX, GROUND_FRAGMENT);
    this.scene = null;
    this.cubes = [];
    this.pose = null;                 // per cube matrices of the shown frame, or null at rest
    this.texture = null;
    this.hidden = null;               // (scene cube) -> true for a cube not to draw (the part tree), or null
    this.overlay = null;              // (viewer, view matrix, framing, options) -> draws over the model (the sketch), or null
    this.groundBuffer = gl.createBuffer();
    this.size = [1, 1];
    new ResizeObserver(() => this.onResize()).observe(box);
    this.onResize();
  }

  // A new size clears the canvas, so onresize should draw at once (a ResizeObserver runs before the paint):
  // waiting for the next frame shows the empty canvas for one frame, a flicker while the pane is dragged.
  onResize() {
    const r = this.box.getBoundingClientRect();
    const dpr = window.devicePixelRatio || 1;
    this.size = [Math.max(1, Math.round(r.width)), Math.max(1, Math.round(r.height))];
    const width = Math.round(this.size[0] * dpr), height = Math.round(this.size[1] * dpr);
    if (width === this.canvas.width && height === this.canvas.height) return;
    this.canvas.width = width;
    this.canvas.height = height;
    if (this.onresize) this.onresize();
  }

  // The scene of /api/scene and its texture (an ImageBitmap, or null for none).
  setScene(scene, image) {
    const gl = this.gl;
    for (const c of this.cubes) { gl.deleteBuffer(c.vertices); gl.deleteBuffer(c.indices); }
    this.scene = scene;
    this.pose = null;
    this.cubes = scene.cubes.map((cube) => {
      const data = [], index = [];
      cube.faces.forEach((f, i) => {
        for (let k = 0; k < 4; k++) {
          data.push(f.corners[3 * k], f.corners[3 * k + 1], f.corners[3 * k + 2], f.uvs[2 * k], f.uvs[2 * k + 1],
            ...f.rect, ...f.normal);
        }
        index.push(4 * i, 4 * i + 1, 4 * i + 2, 4 * i, 4 * i + 2, 4 * i + 3);
      });
      const vertices = gl.createBuffer();
      gl.bindBuffer(gl.ARRAY_BUFFER, vertices);
      gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(data), gl.STATIC_DRAW);
      const indices = gl.createBuffer();
      gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, indices);
      gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, new Uint16Array(index), gl.STATIC_DRAW);
      return { vertices, indices, count: index.length, matrix: new Float32Array(cube.matrix) };
    });
    if (this.texture) gl.deleteTexture(this.texture);
    this.texture = null;
    if (image) {
      this.texture = gl.createTexture();
      gl.bindTexture(gl.TEXTURE_2D, this.texture);
      gl.pixelStorei(gl.UNPACK_FLIP_Y_WEBGL, false);
      gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, false);
      gl.pixelStorei(gl.UNPACK_COLORSPACE_CONVERSION_WEBGL, gl.NONE);
      gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, image);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.NEAREST);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.NEAREST);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
    }
    const { min, max } = scene.bounds;
    this.box2d = [Math.floor((min[0] - GROUND_PAD) / 16) * 16, Math.floor((min[2] - GROUND_PAD) / 16) * 16,
      Math.ceil((max[0] + GROUND_PAD) / 16) * 16, Math.ceil((max[2] + GROUND_PAD) / 16) * 16];
    const [x0, z0, x1, z1] = this.box2d;
    gl.bindBuffer(gl.ARRAY_BUFFER, this.groundBuffer);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([x0, z0, x1, z0, x1, z1, x0, z0, x1, z1, x0, z1]), gl.STATIC_DRAW);
  }

  // The cubes' matrices of one animation frame (flat, 16 per cube, the scene's cube order), or null.
  setPose(matrices) { this.pose = matrices; }

  // Where the ground's front arrow is, for its label.
  frontPoint() { return frontPoint(this.scene); }

  // Whether the model, as shown, covers a point from the camera looking along -toward.
  covers(point, toward) { return covers(this.scene, this.pose, point, toward); }

  // Where a cube's part turns about in the shown frame (pivotOf).
  pivotOf(index) { return pivotOf(this.scene, this.pose, index); }

  draw(camera, options) {
    const gl = this.gl;
    const [w, h] = this.size;
    gl.viewport(0, 0, this.canvas.width, this.canvas.height);
    gl.clearColor(0, 0, 0, 0);
    gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
    if (!this.scene) return null;
    // frame: another scene's framing, for two models drawn to line up (a choice's options); tight: a small view (the
    // reference inset) without the room the full view keeps for its header and label
    const frame = options.frame || this.scene.frame;
    const fr = framing({ frame: options.tight ? { ...frame, header: 0, label: 0, margin: 4 } : frame }, camera, w, h);
    const { right, up, toward } = fr.basis;
    const c = dot(this.scene.frame.centre, toward);
    const sx = 2 * fr.ppu / w, sy = 2 * fr.ppu / h;
    // world -> clip, column-major; depth: the half depth the clip space covers around the centre
    const viewMatrix = (depth) => new Float32Array([
      sx * right[0], sy * up[0], -toward[0] / depth, 0,
      sx * right[1], sy * up[1], -toward[1] / depth, 0,
      sx * right[2], sy * up[2], -toward[2] / depth, 0,
      2 * fr.ox / w - 1, 1 - 2 * fr.oy / h, c / depth, 1]);
    const view = viewMatrix(this.scene.frame.radius * MODEL_DEPTH);

    const m = this.model;
    gl.useProgram(m.program);
    gl.disable(gl.BLEND);
    gl.enable(gl.DEPTH_TEST);
    gl.depthMask(true);
    gl.depthFunc(gl.LESS);
    gl.uniformMatrix4fv(m.at.uView, false, view);
    gl.uniform3fv(m.at.uToward, toward);
    const s = this.scene.shade;
    gl.uniform4fv(m.at.uShade, [s.top, s.front_back, s.left_right, s.bottom]);
    gl.uniform3fv(m.at.uGrey, s.untextured.map((v) => v / 255));
    gl.uniform1f(m.at.uCutout, s.cutout);
    gl.uniform1f(m.at.uEdge, s.edge);
    const textured = Boolean(this.texture) && !options.flat;
    gl.uniform1i(m.at.uTextured, textured ? 1 : 0);
    gl.uniform1i(m.at.uGrid, options.grid ? 1 : 0);
    gl.activeTexture(gl.TEXTURE0);
    gl.bindTexture(gl.TEXTURE_2D, textured ? this.texture : null);
    gl.uniform1i(m.at.uTex, 0);
    const attrs = [["aPos", 3, 0], ["aUv", 2, 3], ["aRect", 4, 5], ["aNormal", 3, 9]]
      .map(([name, n, offset]) => [gl.getAttribLocation(m.program, name), n, offset]);
    this.cubes.forEach((cube, i) => {
      if (this.hidden && this.hidden(this.scene.cubes[i])) return;
      const matrix = this.pose ? this.pose.subarray(16 * i, 16 * i + 16) : cube.matrix;
      gl.uniformMatrix4fv(m.at.uModel, false, matrix);
      gl.uniform1f(m.at.uBias, i * this.tieStep);
      gl.bindBuffer(gl.ARRAY_BUFFER, cube.vertices);
      for (const [loc, n, offset] of attrs) {
        gl.enableVertexAttribArray(loc);
        gl.vertexAttribPointer(loc, n, gl.FLOAT, false, 12 * 4, offset * 4);
      }
      gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, cube.indices);
      gl.drawElements(gl.TRIANGLES, cube.count, gl.UNSIGNED_SHORT, 0);
    });
    for (const [loc] of attrs) gl.disableVertexAttribArray(loc);

    // the ground after the model, translucent: tested against the model's depth, writing none (see the top)
    const g = this.ground;
    gl.useProgram(g.program);
    gl.depthFunc(gl.LEQUAL);
    gl.depthMask(false);
    gl.enable(gl.BLEND);
    gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    gl.uniformMatrix4fv(g.at.uView, false, viewMatrix(this.scene.frame.radius * GROUND_DEPTH));
    const colors = options.colors;
    gl.uniform4fv(g.at.uPlate, colors.plate);
    gl.uniform4fv(g.at.uLine, colors.line);
    gl.uniform4fv(g.at.uArrow, colors.arrow);
    gl.uniform4fv(g.at.uBox, this.box2d);
    const { min, max } = this.scene.bounds;
    gl.uniform3fv(g.at.uFront, [(min[0] + max[0]) / 2, 4, min[2] - 3]);
    gl.uniform3fv(g.at.uToward, toward);
    const ties = (this.cubes.length + 2) * this.tieStep;              // past every cube's own tie offset
    gl.uniform3fv(g.at.uDepth, [c, this.scene.frame.radius * MODEL_DEPTH, toward[1] >= 0 ? ties : -ties]);
    gl.bindBuffer(gl.ARRAY_BUFFER, this.groundBuffer);
    const xz = gl.getAttribLocation(g.program, "aXz");
    gl.enableVertexAttribArray(xz);
    gl.vertexAttribPointer(xz, 2, gl.FLOAT, false, 0, 0);
    gl.drawArrays(gl.TRIANGLES, 0, 6);
    gl.disableVertexAttribArray(xz);

    gl.depthMask(true);
    gl.disable(gl.BLEND);
    gl.depthFunc(gl.LESS);
    if (this.overlay) this.overlay(this, view, fr, options);   // the sketch and selection, over model and ground
    return fr;
  }
}

// Without WebGL 2: the server's image of the same camera at the viewer's full size in CSS pixels.
class ImageViewer {
  constructor(box, url) {
    this.box = box;
    this.url = url;                   // (camera, options, width, height) -> the /api/render address
    this.img = document.createElement("img");
    this.img.className = "glview";
    this.img.draggable = false;
    this.img.alt = "";
    box.prepend(this.img);
    this.scene = null;
    this.pose = null;
    this.size = [1, 1];
    this.wanted = null;
    this.loading = false;
    this.img.addEventListener("load", () => this.next());
    this.img.addEventListener("error", () => this.next());
    new ResizeObserver(() => {
      const r = box.getBoundingClientRect();
      this.size = [Math.max(64, Math.min(2000, Math.round(r.width))), Math.max(64, Math.min(2000, Math.round(r.height)))];
      if (this.onresize) this.onresize();
    }).observe(box);
  }

  setScene(scene) { this.scene = scene; }
  setPose(matrices) { this.pose = matrices; }
  frontPoint() { return frontPoint(this.scene); }
  covers(point, toward) { return covers(this.scene, this.pose, point, toward); }
  pivotOf(index) { return pivotOf(this.scene, this.pose, index); }

  draw(camera, options) {
    if (!this.scene) return null;
    const [w, h] = this.size;
    this.request(this.url(camera, options, w, h));
    return framing(this.scene, camera, w, h);
  }

  request(url) {
    if (url === this.shown) return;
    if (this.loading) { this.wanted = url; return; }
    this.loading = true;
    this.shown = url;
    this.img.src = url;
  }

  next() {
    this.loading = false;
    if (this.wanted) { const url = this.wanted; this.wanted = null; this.request(url); }
  }
}

export { GLViewer, ImageViewer, cameraBasis, framing, project, cssColor, GRID_DARKEN };
