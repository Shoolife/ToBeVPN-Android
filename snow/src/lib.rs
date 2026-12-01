//! Snow for the New Year decor: falling flakes and the drifts they build,
//! simulated here and drawn by the page (src/components/Snowfall.tsx).
//!
//! Built to WebAssembly with no dependencies (scripts/build-snow.sh). The
//! page tells the simulation its size, the surfaces snow can settle on (the
//! tops of cards, the top of the power button, the bottom of the window) and
//! where the pointer is; each frame it calls `snow_step` and reads two flat
//! float buffers straight out of this module's memory, without copying:
//!   particles: x, y, size, alpha, rotation, sprite, layer   (7 per flake)
//!   piles:     x, top, base                                 (3 per cell)
//!
//! All units are CSS pixels and seconds.

use core::f32::consts::TAU;

const PARTICLE_STRIDE: usize = 7;
const PILE_STRIDE: usize = 3;
/// Width of one drift cell.
const CELL: f32 = 2.0;
const MAX_SURFACES: usize = 24;
const MAX_POWDER: usize = 260;
/// Tilting: below this (tan of the tilt) the snow grips the card. Past the
/// static angle of repose (height step per cell against the real ground)
/// it gives way and slides, at most this fast (height per second at a
/// spot), until it lies at the lower dynamic angle.
const TILT_GRIP: f32 = 0.22;
/// Whether tilting left or right makes the drifts slide (it does not).
const DRIFTS_SLIDE: bool = false;
const TILT_STATIC: f32 = 1.4;
const TILT_DYNAMIC: f32 = 0.9;
const TILT_FLOW: f32 = 28.0;

/// A number for a surface (from where it is), to vary its rolls.
fn index_seed(left: f32) -> u32 {
    left.to_bits()
}
/// Face down: past this the snow falls off, this fast at full tilt (1/s).
const FACE_DOWN_FROM: f32 = 0.15;
const FACE_DOWN_RATE: f32 = 2.2;

/// A steady pseudo-random 0…1 for a spot and a moment.
fn hash01(a: u32, b: u32) -> f32 {
    let mut h = a.wrapping_mul(0x9E37_79B1) ^ b.wrapping_mul(0x85EB_CA77);
    h ^= h >> 15;
    h = h.wrapping_mul(0x2C1B_3C6D);
    h ^= h >> 12;
    (h & 0xFFFF) as f32 / 65535.0
}
/// Air from someone blowing: its speed (px/s) at full strength near them,
/// how fast that falls off with distance, and the speed that lifts snow.
const BREATH_SPEED: f32 = 900.0;
const BREATH_REACH: f32 = 160.0;
const BREATH_LIFTS: f32 = 140.0;
/// Highest a drift side may climb per cell before it slides.
const MAX_SLOPE: f32 = 0.9;
/// How fast settled snow thaws, px per second: drifts level off instead of
/// growing for ever.
const MELT: f32 = 0.0006;
/// How much one settled flake adds, relative to its area.
const VOLUME: f32 = 0.9;
/// Chance a flake settles on a surface it crosses; the rest fall past,
/// as if a little nearer or farther, so lower cards get snow too.
const CATCH: f32 = 0.3;

// ---------------------------------------------------------------- random ---

struct Rng(u32);

impl Rng {
    fn next(&mut self) -> f32 {
        // xorshift32
        let mut x = self.0;
        x ^= x << 13;
        x ^= x >> 17;
        x ^= x << 5;
        self.0 = x;
        (x >> 8) as f32 / 16_777_216.0
    }

    fn range(&mut self, low: f32, high: f32) -> f32 {
        low + (high - low) * self.next()
    }
}

/// Smooth 1-D value noise in [-1, 1]: the gusts of the wind.
fn noise(t: f32, seed: u32) -> f32 {
    let i = t.floor();
    let f = t - i;
    let hash = |n: i32| -> f32 {
        let mut x = (n as u32).wrapping_mul(0x9E37_79B9) ^ seed;
        x ^= x >> 15;
        x = x.wrapping_mul(0x85EB_CA6B);
        x ^= x >> 13;
        (x & 0xFFFF) as f32 / 32_767.5 - 1.0
    };
    let a = hash(i as i32);
    let b = hash(i as i32 + 1);
    let s = f * f * (3.0 - 2.0 * f);
    a + (b - a) * s
}

// --------------------------------------------------------------- flakes ---

#[derive(Clone, Copy)]
struct Flake {
    x: f32,
    y: f32,
    vx: f32,
    vy: f32,
    size: f32,
    alpha: f32,
    /// 0 far (passes behind the content), 1 middle, 2 near.
    layer: u8,
    /// 0 a soft dot, 1..=3 a six-pointed crystal.
    sprite: u8,
    fall: f32,
    sway: f32,
    phase: f32,
    rot: f32,
    spin: f32,
    /// Powder thrown up from a drift: seconds left, or negative for snow.
    life: f32,
    /// A lump knocked off a drift: heavier, it settles on what it hits.
    heavy: bool,
}

// ------------------------------------------------------------- surfaces ---

#[derive(Clone, Copy, PartialEq)]
enum Shape {
    /// The flat top of a card, with rounded corners at both ends.
    Ledge,
    /// The top of a round button.
    Dome,
    /// The bottom of the window.
    Floor,
}

struct Surface {
    shape: Shape,
    /// Ledge/Floor: left, top, width. Dome: centre x, centre y, radius.
    a: f32,
    b: f32,
    c: f32,
    max_height: f32,
    /// A card's corner radius: its top curves down over this at both ends.
    radius: f32,
    /// Where the cells start and how many there are.
    left: f32,
    heights: Vec<f32>,
    /// How much crumbled snow breaks off as the next chunk.
    spill_at: f32,
    /// A slab of the drift sliding off: towards which end (-1 left, +1
    /// right, 0 none), how many cells from that end it spans, its speed
    /// (px/s), how long it has gone and snow over the edge not yet dropped.
    slide_dir: f32,
    slide_cells: usize,
    slide_speed: f32,
    slide_time: f32,
    slide_out: f32,
    /// The part of the drift breaking away: its first and last cell.
    slide_end: usize,
    /// Snow about to drop off the card's front, gathered per 4 cells.
    crumbs: [f32; 64],
    /// Snow blown off its top, gathered per 4 cells until it flies as a clump.
    blown: [f32; 64],
    /// Tilted: how long the drift is still giving way (it holds, then slips
    /// in a burst, then holds again, like sand).
    slip: f32,
    live: bool,
    out: Vec<f32>,
}

impl Surface {
    /// The surface's own height under cell `i` (where snow lies on it).
    fn base(&self, i: usize) -> f32 {
        self.base_at(self.left + (i as f32 + 0.5) * CELL)
    }

    fn base_at(&self, x: f32) -> f32 {
        match self.shape {
            Shape::Floor => self.b,
            Shape::Ledge => {
                // Flat in the middle, curving down over the rounded corners.
                let r = self.radius.min(self.c * 0.5);
                let from_edge = (x - self.a).min(self.a + self.c - x);
                if r > 0.5 && from_edge < r {
                    let d = r - from_edge.max(0.0);
                    self.b + r - (r * r - d * d).max(0.0).sqrt()
                } else {
                    self.b
                }
            }
            Shape::Dome => {
                let dx = x - self.a;
                self.b - (self.c * self.c - dx * dx).max(0.0).sqrt()
            }
        }
    }

    /// The most snow cell `i` can hold: snow stays where the surface is
    /// level and slides off where it slopes, so a drift thins out over a
    /// card's rounded corners and down the sides of the dome, and nothing
    /// stays where the surface turns steep.
    fn capacity(&self, i: usize) -> f32 {
        if self.shape == Shape::Floor {
            // The ground has no real limit: the truck clears it long before
            // this (a hard limit near the usual depth showed as a flat top).
            return self.max_height * 4.0;
        }
        let x = self.left + (i as f32 + 0.5) * CELL;
        let slope = (self.base_at(x + CELL) - self.base_at(x - CELL)).abs() / (2.0 * CELL);
        // Level holds it all; about 40 degrees and steeper holds none.
        let hold = (1.0 - slope / 0.85).clamp(0.0, 1.0);
        self.max_height * hold * hold * (3.0 - 2.0 * hold)
    }

    fn cell_x(&self, i: usize) -> f32 {
        self.left + (i as f32 + 0.5) * CELL
    }
}

// ----------------------------------------------------------- simulation ---

/// The snowplough that clears the drift along the window's bottom.
#[derive(Default)]
struct Truck {
    active: bool,
    /// The middle of the truck, px; it drives along the bottom.
    x: f32,
    /// +1 drives right, -1 left.
    dir: f32,
    /// Snow scraped up in front of the blade, in the drift's units.
    load: f32,
    /// Wheel turn, radians.
    wheel: f32,
    /// Seconds until it may come again.
    cooldown: f32,
    /// Seconds to wait once the drift is deep enough.
    delay: f32,
    /// Snow that has fallen on its box and on its cab, in drift units.
    box_snow: f32,
    cab_snow: f32,
    /// The bottom drift's cells ahead of the blade (the heap it pushes),
    /// first and last; settle leaves them to the blade.
    zone: (usize, usize),
    /// Its speed (px/s), how hard the engine works (0..1) and how hard the
    /// heap pushes back (px/s²).
    speed: f32,
    /// Snow cast off the blade's end not yet shown as spray.
    casting: f32,
    /// Which way it went last time (it comes back the other way).
    last_dir: f32,
    /// The bottom was still deep when it left: back without dawdling.
    hurry: bool,
    /// The loader: snow in the hopper, on the belt, in the body.
    hopper: f32,
    belt: f32,
    body: f32,
    throttle: f32,
    resist: f32,
    /// The body on its springs: pitch (radians, nose up positive) and lift
    /// (px, up positive), with their rates.
    pitch: f32,
    pitch_v: f32,
    lift: f32,
    lift_v: f32,
}

const TRUCK_SPEED: f32 = 58.0;
const TRUCK_WHEEL: f32 = 7.5;
/// The floor drift's average depth, as a share of its limit, that calls it.
const TRUCK_CALL: f32 = 0.08;
/// Above this many particles in the air, knocked-off snow comes in fewer,
/// bigger pieces, so a heavy snowfall never chokes the frame.
const PARTICLE_BUDGET: usize = 700;
/// The blade's front face, from the truck's middle, and its height.
const BLADE_FRONT: f32 = 54.0;
/// From the loader's middle back to the dump truck's tail.
const CONVOY_REAR: f32 = 150.0;
const BLADE_HEIGHT: f32 = 13.0;
/// Pushed snow packs and holds a steeper slope than fresh powder: the most
/// two neighbouring cells may differ, px (about 40 degrees).
const PACKED_REPOSE: f32 = 1.7;
/// The loader: snow its gathering arms take at the front waits in the
/// hopper (at most this much), the conveyor lifts this much a second up to
/// the body, a load rides the belt this long, and the body holds this much
/// (in drift units; packed down, it looks a lot smaller there).
const HOPPER_MAX: f32 = 40.0;
const CONVEYOR: f32 = 260.0;
const BELT_TIME: f32 = 1.1;
const BODY_CAPACITY: f32 = 2600.0;
/// A block's average depth, as a share of its limit, past which part of
/// its snow may slide off.
const AVALANCHE_AT: f32 = 0.7;

struct Sim {
    width: f32,
    height: f32,
    flakes: Vec<Flake>,
    target: usize,
    powder: usize,
    surfaces: Vec<Surface>,
    rng: Rng,
    time: f32,
    seed: u32,
    pointer: (f32, f32, f32, f32, bool),
    /// Where the pointer was at the previous step, if it was over the page.
    last_pointer: Option<(f32, f32)>,
    /// Until this time surfaces that move carry their snow without shaking
    /// any off (the screen sliding in when it is shown again).
    calm_until: f32,
    particles: Vec<f32>,
    truck: Truck,
    truck_out: [f32; 15],
    /// Where "down" is on the screen (the phone's gravity, from its
    /// sensors): across and down, each about −1…1. (0, 1) held upright.
    tilt: (f32, f32),
    /// How much the screen faces up (1 lying face up, −1 face down): face
    /// down, the snow falls off everything.
    face: f32,
    /// Someone blowing at the screen: where from (screen units, may be off
    /// the screen) and how hard (0…1).
    blow: (f32, f32, f32),
}

impl Sim {
    fn new(width: f32, height: f32, seed: u32) -> Self {
        let mut sim = Sim {
            width,
            height,
            flakes: Vec::new(),
            target: 0,
            powder: 0,
            surfaces: Vec::new(),
            rng: Rng(seed.max(1)),
            time: 0.0,
            seed,
            pointer: (0.0, 0.0, 0.0, 0.0, false),
            last_pointer: None,
            calm_until: 0.0,
            particles: Vec::new(),
            truck: Truck { cooldown: 20.0, delay: -1.0, ..Truck::default() },
            truck_out: [0.0; 15],
            tilt: (0.0, 1.0),
            face: 0.0,
            blow: (0.0, 0.0, 0.0),
        };
        sim.surfaces.reserve(MAX_SURFACES);
        sim
    }

    fn new_flake(&mut self, anywhere: bool) -> Flake {
        let roll = self.rng.next();
        // About half far away, a third in the middle, the rest near.
        let layer = if roll < 0.48 { 0 } else if roll < 0.82 { 1 } else { 2 };
        let (size, fall, alpha) = match layer {
            0 => (self.rng.range(0.9, 1.7), self.rng.range(16.0, 26.0), self.rng.range(0.28, 0.45)),
            1 => (self.rng.range(1.8, 2.9), self.rng.range(28.0, 42.0), self.rng.range(0.55, 0.78)),
            _ => (self.rng.range(3.2, 6.2), self.rng.range(42.0, 66.0), self.rng.range(0.8, 0.98)),
        };
        // Only soft round flakes: crystal shapes looked artificial.
        let sprite = 0;
        let margin = self.width * 0.25;
        // Falling slanted, it comes in from further upwind.
        let upwind = -self.fall_dir().0 * self.width * 0.6;
        Flake {
            x: self.rng.range(-margin, self.width + margin) + upwind,
            // At the start the first flakes are spread out above the window,
            // so the snow comes in from the top and reaches the bottom only
            // when it really has fallen that far (none appear mid-air).
            y: if anywhere { self.rng.range(-self.height * 0.9, -8.0) } else { self.rng.range(-40.0, -8.0) },
            vx: 0.0,
            vy: fall,
            size,
            alpha,
            layer,
            sprite,
            fall,
            sway: self.rng.range(6.0, 18.0) * (0.6 + layer as f32 * 0.25),
            phase: self.rng.range(0.0, TAU),
            rot: self.rng.range(0.0, TAU),
            spin: self.rng.range(-0.9, 0.9),
            life: -1.0,
            heavy: false,
        }
    }

    fn powder(&mut self, x: f32, y: f32, vx: f32, vy: f32, size: f32) {
        if self.powder >= MAX_POWDER {
            return;
        }
        self.powder += 1;
        let life = self.rng.range(0.6, 1.4);
        self.flakes.push(Flake {
            x,
            y,
            vx,
            vy,
            size,
            alpha: self.rng.range(0.7, 0.95),
            layer: 2,
            sprite: 0,
            fall: 0.0,
            sway: 0.0,
            phase: 0.0,
            rot: 0.0,
            spin: 0.0,
            life,
            heavy: false,
        });
    }

    /// Snow knocked off a drift: a lump that falls like any flake and, where
    /// it lands, adds back what it carried (its size is chosen so that it
    /// does), so swept or shaken snow lands lower down instead of vanishing.
    fn lump(&mut self, x: f32, y: f32, vx: f32, vy: f32, amount: f32) {
        let mut left = amount;
        let crowded = self.flakes.len() > PARTICLE_BUDGET;
        while left > 0.05 {
            let part = left.min(if crowded { 5.0 } else { 1.6 });
            left -= part;
            let size = (part / VOLUME).sqrt().clamp(0.7, if crowded { 2.6 } else { 1.9 });
            let mut lump = self.new_flake(false);
            lump.x = x + self.rng.range(-1.5, 1.5);
            lump.y = y;
            lump.layer = 1;
            lump.size = size;
            lump.alpha = 0.95;
            lump.vx = vx + self.rng.range(-8.0, 8.0);
            lump.vy = vy;
            lump.fall = self.rng.range(40.0, 56.0);
            lump.sway = self.rng.range(2.0, 6.0);
            lump.heavy = true;
            self.flakes.push(lump);
        }
    }

    /// The direction snow falls on the screen: towards the real ground,
    /// but always somewhat down the screen (held upside down it would
    /// otherwise fly off the top, where new snow comes in).
    fn fall_dir(&self) -> (f32, f32) {
        let (gx, gy) = self.tilt;
        let gy = gy.max(0.35);
        let len = (gx * gx + gy * gy).sqrt().max(1e-3);
        (gx / len, gy / len)
    }

    /// How steep the cards effectively are (tan of the tilt, + downhill to
    /// the right), less a little friction so a slight tilt moves nothing.
    fn card_slope(&self) -> f32 {
        // Turning the phone left or right moves only the falling snow: the
        // drifts stay put (they come off only with the screen turned down).
        if !DRIFTS_SLIDE {
            return 0.0;
        }
        let (gx, gy) = self.tilt;
        let t = gx / gy.max(0.5);
        // Snow holds together and grips the card: a slight tilt moves none.
        if t.abs() <= TILT_GRIP { 0.0 } else { t - TILT_GRIP * t.signum() }
    }

    /// The air from someone blowing, at a point: away from where they blow,
    /// weaker with distance. (0, 0) when nobody blows.
    fn breath(&self, x: f32, y: f32) -> (f32, f32) {
        let (bx, by, k) = self.blow;
        if k < 0.02 {
            return (0.0, 0.0);
        }
        let dx = x - bx;
        let dy = y - by;
        let d = (dx * dx + dy * dy).sqrt().max(1.0);
        let w = k * BREATH_SPEED / (1.0 + d / BREATH_REACH);
        (dx / d * w, dy / d * w)
    }

    /// Blowing takes snow off the drifts it reaches: it flies off as clumps
    /// along the air (landing lower down, so none is lost), with a puff of
    /// powder where it blows hard.
    fn blow_drifts(&mut self, dt: f32) {
        if self.blow.2 < 0.02 {
            return;
        }
        let mut clumps: Vec<(f32, f32, f32, f32, f32)> = Vec::new();
        let mut puffs: Vec<(f32, f32, f32, f32)> = Vec::new();
        for index in 0..self.surfaces.len() {
            if !self.surfaces[index].live {
                continue;
            }
            let n = self.surfaces[index].heights.len();
            for i in 0..n {
                let s = &self.surfaces[index];
                if s.heights[i] <= 0.01 {
                    continue;
                }
                let x = s.cell_x(i);
                let y = s.base(i) - s.heights[i];
                let (wx, wy) = self.breath(x, y);
                let speed = (wx * wx + wy * wy).sqrt();
                if speed <= BREATH_LIFTS {
                    continue;
                }
                let rate = ((speed - BREATH_LIFTS) / 260.0).min(4.0);
                let s = &mut self.surfaces[index];
                let take = s.heights[i] * (1.0 - (-rate * dt).exp());
                s.heights[i] -= take;
                let bucket = (i / 4).min(63);
                s.blown[bucket] += take;
                if s.blown[bucket] > 0.9 {
                    // Lifted a little as it goes.
                    clumps.push((x, y - 1.5, wx * 0.45, wy * 0.45 - 25.0, s.blown[bucket]));
                    s.blown[bucket] = 0.0;
                    if speed > BREATH_LIFTS * 1.6 {
                        puffs.push((x, y - 1.0, wx * 0.6, wy * 0.6 - 30.0));
                    }
                }
            }
        }
        for (x, y, vx, vy, amount) in clumps {
            self.lump(x, y, vx, vy, amount);
        }
        for (x, y, vx, vy) in puffs {
            for _ in 0..3 {
                let size = self.rng.range(0.5, 1.1);
                let jx = self.rng.range(-20.0, 20.0);
                let jy = self.rng.range(-20.0, 10.0);
                self.powder(x, y, vx + jx, vy + jy, size);
            }
        }
    }

    /// A surface jolted (the power button pressed): most of its snow jumps
    /// off, up and outwards from its middle, as clumps that land lower down
    /// (none is lost), with a puff of powder.
    fn shake(&mut self, index: usize, share: f32) {
        let Some(s) = self.surfaces.get(index) else { return };
        if !s.live {
            return;
        }
        let n = s.heights.len();
        let middle = s.cell_x(n / 2);
        let mut clumps: Vec<(f32, f32, f32, f32)> = Vec::new();
        for bucket in 0..(n + 3) / 4 {
            let mut amount = 0.0;
            let mut top = 0.0;
            let lo = bucket * 4;
            let hi = (lo + 4).min(n);
            for i in lo..hi {
                let roll = 0.75 + 0.25 * hash01(i as u32, (self.time * 60.0) as u32);
                let s = &mut self.surfaces[index];
                let take = s.heights[i] * (share * roll).min(1.0);
                top = s.base(i) - s.heights[i];
                s.heights[i] -= take;
                amount += take;
            }
            if amount > 0.02 {
                let x = self.surfaces[index].cell_x((lo + hi) / 2);
                clumps.push((x, top - 1.0, amount, x - middle));
            }
        }
        for (x, y, amount, off) in clumps {
            let out = off * self.rng.range(1.6, 2.6);
            let up = -self.rng.range(70.0, 120.0);
            self.lump(x, y, out, up, amount);
            for _ in 0..2 {
                let size = self.rng.range(0.5, 1.0);
                let jx = self.rng.range(-25.0, 25.0);
                let jy = self.rng.range(-40.0, 0.0);
                self.powder(x, y, out * 0.7 + jx, up * 0.7 + jy, size);
            }
        }
    }

    /// The wind at a point: a slow drift with gusts that roll across the
    /// window, plus eddies that differ from place to place, so neighbouring
    /// flakes do not all move alike. Returns (across, up-or-down).
    fn wind(&self, x: f32, y: f32) -> (f32, f32) {
        let t = self.time;
        let gust = noise(t * 0.07, self.seed) * 22.0
            + noise(t * 0.31 + y * 0.004, self.seed ^ 0xA5A5) * 9.0;
        let eddy_x = noise(x * 0.011 + t * 0.23, self.seed ^ 0x1234) * 10.0;
        let eddy_y = noise(y * 0.013 + x * 0.007 + t * 0.19, self.seed ^ 0x5151) * 7.0;
        (6.0 + gust + eddy_x, eddy_y)
    }

    fn set_surface(&mut self, index: usize, shape: u32, a: f32, b: f32, c: f32, max_height: f32, radius: f32) {
        let shape = match shape {
            1 => Shape::Dome,
            2 => Shape::Floor,
            _ => Shape::Ledge,
        };
        let (left, span) = match shape {
            Shape::Ledge | Shape::Floor => (a, c),
            // Snow lies only on the upper part of a dome.
            Shape::Dome => (a - c * 0.86, c * 1.72),
        };
        let count = ((span / CELL).floor() as usize).clamp(1, 4096);
        while self.surfaces.len() <= index {
            self.surfaces.push(Surface {
                shape,
                a,
                b,
                c,
                max_height,
                radius,
                left,
                heights: Vec::new(),
                spill_at: 4.0,
                slide_dir: 0.0,
                slide_cells: 0,
                slide_speed: 0.0,
                slide_time: 0.0,
                slide_out: 0.0,
                slide_end: 0,
                crumbs: [0.0; 64],
                blown: [0.0; 64],
                slip: 0.0,
                live: false,
                out: Vec::new(),
            });
        }
        // The snow rides along when its card moves (scrolling, layout); a
        // quick jerk shakes a little of it off as powder, the faster the
        // more, as snow off a shaken branch.
        let jump = {
            let s = &self.surfaces[index];
            if s.live && s.shape == shape { ((s.a - a).abs()).max((s.b - b).abs()) } else { 0.0 }
        };
        // A jump of more than 40 px in one frame is the screen laying itself
        // out again (a list loaded, a banner shown), not motion: the snow
        // just moves with the card.
        if jump > 3.0 && jump < 40.0 && self.time >= self.calm_until {
            let shake = ((jump - 3.0) * 0.008).min(0.2);
            let s = &mut self.surfaces[index];
            let mut lumps = Vec::new();
            for i in 0..s.heights.len() {
                let loss = s.heights[i] * shake;
                if loss > 0.05 {
                    s.heights[i] -= loss;
                    lumps.push((s.cell_x(i), s.base(i) - s.heights[i], loss));
                }
            }
            let dy = b - self.surfaces[index].b;
            let dx = a - self.surfaces[index].a;
            // What came off falls on as lumps, thrown from where the drift
            // now is, so it lands lower down.
            let mut bucket = 0.0;
            for (x, y, loss) in lumps {
                bucket += loss;
                if bucket < 1.5 {
                    continue;
                }
                let vx = self.rng.range(-25.0, 25.0);
                let vy = self.rng.range(-30.0, 10.0);
                self.lump(x + dx, y + dy, vx, vy, bucket);
                bucket = 0.0;
            }
        }
        let mut spilled: Vec<(f32, f32, f32)> = Vec::new();
        let s = &mut self.surfaces[index];
        if s.shape != shape {
            // Another kind of surface in this slot: not its snow.
            s.heights.clear();
        }
        if s.heights.len() != count {
            let old = core::mem::take(&mut s.heights);
            s.heights = vec![0.0; count];
            if !old.is_empty() && shape == Shape::Dome {
                // The button grows and shrinks as it is pressed: its cap
                // follows it.
                for (i, h) in s.heights.iter_mut().enumerate() {
                    let j = i * old.len() / count;
                    *h = old[j.min(old.len() - 1)];
                }
            } else if !old.is_empty() {
                // A card made wider or narrower (the window resized): the
                // snow stays where it lies, riding with the card's edge that
                // moved least; what is no longer over the card drops off
                // its end, and new width starts bare.
                let old_left = s.left;
                let old_right = old_left + old.len() as f32 * CELL;
                let new_right = left + count as f32 * CELL;
                let (dl, dr) = (left - old_left, new_right - old_right);
                let shift = if dl.abs() <= dr.abs() { dl } else { dr };
                let mut gathered = 0.0;
                let mut gathered_x = 0.0;
                for (i, &h) in old.iter().enumerate() {
                    if h <= 0.0 {
                        continue;
                    }
                    let x = old_left + (i as f32 + 0.5) * CELL + shift;
                    let j = ((x - left) / CELL).floor();
                    if j >= 0.0 && (j as usize) < count {
                        let cell = &mut s.heights[j as usize];
                        *cell = cell.max(h);
                    } else {
                        gathered += h;
                        gathered_x = x;
                        if gathered > 1.0 {
                            spilled.push((gathered_x, b, gathered));
                            gathered = 0.0;
                        }
                    }
                }
                if gathered > 0.05 {
                    spilled.push((gathered_x, b, gathered));
                }
            }
        }
        s.shape = shape;
        s.a = a;
        s.b = b;
        s.c = c;
        s.left = left;
        s.max_height = max_height;
        s.radius = radius;
        s.live = true;
        // What hung over the end falls.
        for (x, y, amount) in spilled {
            self.drop_off_front(x, y, amount);
        }
    }

    fn step(&mut self, dt: f32) {
        let dt = dt.clamp(0.0, 0.05);
        self.time += dt;

        // Keep the number of falling flakes where the page asked.
        let falling = self.flakes.len() - self.powder;
        if falling < self.target {
            for _ in 0..(self.target - falling).min(8) {
                let anywhere = self.time < 0.2;
                let flake = self.new_flake(anywhere);
                self.flakes.push(flake);
            }
        }

        let (px, py, pvx, pvy, pointer_on) = self.pointer;
        let pointer_speed = (pvx * pvx + pvy * pvy).sqrt();
        // The pointer's path this step: a fast pointer jumps further than
        // its own size between frames, so collisions are tested along the
        // whole path, not just where it ended up.
        let (lx, ly) = match self.last_pointer {
            Some(p) if pointer_on && ((p.0 - px).abs() + (p.1 - py).abs()) < 400.0 => p,
            _ => (px, py),
        };
        let (move_x, move_y) = (px - lx, py - ly);
        let (cursor_vx, cursor_vy) = if dt > 0.0 { (move_x / dt, move_y / dt) } else { (0.0, 0.0) };
        let swept = (
            lx.min(px) - 3.0,
            ly.min(py) - 3.0,
            lx.max(px) + 15.0,
            ly.max(py) + 22.0,
        );
        let width = self.width;
        let height = self.height;

        // The truck is solid too: snow lands on it and slides off its blade.
        let truck_body = if self.truck.active {
            let floor_y = self
                .surfaces
                .iter()
                .find(|s| s.live && s.shape == Shape::Floor)
                .map_or(self.height, |s| s.b);
            Some((self.truck.x, self.truck.dir, floor_y, self.truck.speed))
        } else {
            None
        };
        let mut on_box = 0.0;
        let mut on_cab = 0.0;

        let mut i = 0;
        while i < self.flakes.len() {
            let mut f = self.flakes[i];
            let mut remove = false;
            if f.life >= 0.0 {
                // Powder: thrown, then settling under gravity with drag.
                let (old_x, old_y) = (f.x, f.y);
                f.life -= dt;
                let (dx, dy) = self.fall_dir();
                f.vy += 140.0 * dy * dt;
                f.vx += 140.0 * dx * dt;
                let (breath_x, breath_y) = self.breath(f.x, f.y);
                f.vx += breath_x * 2.0 * dt;
                f.vy += breath_y * 2.0 * dt;
                f.vx *= 1.0 - 1.6 * dt;
                f.x += f.vx * dt;
                f.y += f.vy * dt;
                if pointer_on {
                    let path = PointerPath { lx, ly, px, py, vx: cursor_vx, vy: cursor_vy, swept };
                    path.collide(&mut f, old_x, old_y, dt);
                }
                f.alpha = (f.life * 1.6).min(0.95).max(0.0);
                remove = f.life <= 0.0 || f.y > height + 10.0;
                if remove {
                    self.powder -= 1;
                }
            } else {
                let depth = 0.55 + f.layer as f32 * 0.25;
                let (wind_x, wind_y) = self.wind(f.x, f.y);
                // Each flake flutters its own way: a smooth random wobble
                // (its own noise track), not an even swing, so it hangs,
                // drifts, dips and now and then is lifted for a moment.
                f.phase += dt * (0.55 + f.size * 0.06);
                let track = (f.sway * 7.3) as u32 ^ self.seed;
                let flutter_x = noise(f.phase, track) * f.sway * 1.4;
                let flutter_y = noise(f.phase * 0.8 + 17.0, track ^ 0x77) * f.fall * 0.45;
                // Air drag pulls each flake towards the air's motion and its
                // own fall.
                let (dir_x, dir_y) = self.fall_dir();
                let (breath_x, breath_y) = self.breath(f.x, f.y);
                let target_vx = f.fall * dir_x + wind_x * depth + flutter_x + breath_x * depth;
                let target_vy = f.fall * dir_y + wind_y * depth + flutter_y + breath_y * depth;
                // Drag grows with speed (as the square of it, for a flake):
                // a flake knocked fast loses that speed within a few pixels
                // instead of flying off; a lump, heavier, carries further.
                let excess = ((f.vx - target_vx).powi(2) + (f.vy - target_vy).powi(2)).sqrt();
                let quad = (excess - 50.0).max(0.0) / if f.heavy { 70.0 } else { 10.0 };
                f.vx += (target_vx - f.vx) * (1.0 - (-(2.2 + quad) * dt).exp());
                f.vy += (target_vy - f.vy) * (1.0 - (-(1.6 + quad) * dt).exp());
                // The pointer's wake: flakes near a moving pointer are
                // carried along with the air it pushes.
                if pointer_on && pointer_speed > 60.0 {
                    let dx = f.x - px;
                    let dy = f.y - py;
                    let reach = 40.0 + f.layer as f32 * 7.0;
                    let d2 = dx * dx + dy * dy;
                    if d2 < reach * reach {
                        let k = 1.0 - d2.sqrt() / reach;
                        // Lumps are heavy: the air barely moves them.
                        let push = k * k * dt * 2.6 * depth * if f.heavy { 0.25 } else { 1.0 };
                        // The air behind a pointer moves far slower than it.
                        let air = (pvx * pvx + pvy * pvy).sqrt();
                        let cap = if air > 0.0 { (0.4 * air).min(160.0) / air } else { 0.0 };
                        f.vx += (pvx * cap - f.vx) * push.min(1.0);
                        f.vy += (pvy * cap - f.vy) * push.min(1.0);
                    }
                }
                let (old_x, old_y) = (f.x, f.y);
                f.x += f.vx * dt;
                f.y += f.vy * dt;
                f.rot += f.spin * dt;
                if pointer_on {
                    let path = PointerPath { lx, ly, px, py, vx: cursor_vx, vy: cursor_vy, swept };
                    path.collide(&mut f, old_x, old_y, dt);
                }

                // Middle and near flakes settle on what they fall onto; far
                // ones pass behind it.
                if f.layer > 0 && f.vy > 0.0 {
                    let volume = f.size * f.size * VOLUME;
                    // One roll per flake and frame: a flake that passes a
                    // card keeps falling and may settle on the next one.
                    let catch_roll = self.rng.next();
                    for s in self.surfaces.iter_mut() {
                        if !s.live || f.x < s.left || f.x >= s.left + s.heights.len() as f32 * CELL {
                            continue;
                        }
                        let cell = ((f.x - s.left) / CELL) as usize;
                        let top = s.base(cell) - s.heights[cell];
                        // The bottom catches everything; a card a share of
                        // the flakes (most of the lumps).
                        let catches = s.shape == Shape::Floor
                            || catch_roll < if f.heavy { 0.75 } else { CATCH };
                        if old_y <= top && f.y >= top && catches {
                            // Spread over a few cells, more the bigger it is
                            // (a clump breaks and spreads as it lands): no
                            // one-cell spikes that would show as stripes.
                            let n = s.heights.len() as isize;
                            let reach = (1.5 + f.size * 1.2) as isize;
                            let mut total = 0.0;
                            for k in -reach..=reach {
                                let j = cell as isize + k;
                                if j >= 0 && j < n {
                                    total += (reach + 1 - k.abs()) as f32;
                                }
                            }
                            for k in -reach..=reach {
                                let j = cell as isize + k;
                                if j >= 0 && j < n {
                                    s.heights[j as usize] += volume * (reach + 1 - k.abs()) as f32 / total;
                                }
                            }
                            remove = true;
                            break;
                        }
                    }
                }
                if !remove && (f.y > height + 12.0 || f.y < -height * 0.6 || f.x < -width * 0.4 || f.x > width * 1.4) {
                    if f.heavy {
                        // Snow knocked off something that left the window:
                        // gone from view, not a new flake.
                        remove = true;
                    } else {
                        let flake = self.new_flake(false);
                        f = flake;
                    }
                }
            }
            if !remove {
                if let Some((tx, dir, floor_y, truck_speed)) = truck_body {
                    match truck_part((f.x - tx) * dir, f.y - floor_y) {
                        Some(TruckPart::Blade) => {
                            // Off the blade's face, moving with it, it drops
                            // onto the heap.
                            f.x = tx + dir * (BLADE_FRONT + 1.0);
                            f.vx = dir * truck_speed;
                        }
                        Some(part) => {
                            // Settles on the truck (powder just vanishes).
                            if f.life < 0.0 {
                                let volume = f.size * f.size * VOLUME;
                                if part == TruckPart::Cab { on_cab += volume } else { on_box += volume }
                            }
                            remove = true;
                            if f.life >= 0.0 {
                                self.powder -= 1;
                            }
                        }
                        None => {}
                    }
                }
            }
            if remove {
                self.flakes.swap_remove(i);
            } else {
                self.flakes[i] = f;
                i += 1;
            }
        }

        // Most of what lands on the roofs blows or slides off at once; a
        // little stays and builds up.
        self.truck.box_snow = (self.truck.box_snow + on_box * 0.35).min(30.0);
        self.truck.cab_snow = (self.truck.cab_snow + on_cab * 0.35).min(18.0);
        self.shed_roof_snow(dt);
        self.settle(dt);
        self.blow_drifts(dt);
        self.avalanches(dt);
        self.drive_truck(dt);
        if pointer_on {
            // Along the whole path, a few pixels at a time, so a fast
            // pointer cuts through the drift instead of jumping over it.
            let span = move_x.abs().max(move_y.abs());
            let steps = ((span / 4.0).ceil() as usize).clamp(1, 100);
            for k in 1..=steps {
                let t = k as f32 / steps as f32;
                self.plough(lx + move_x * t, ly + move_y * t, pvx, pvy, pointer_speed, dt / steps as f32);
            }
        }
        self.last_pointer = if pointer_on { Some((px, py)) } else { None };
        self.write_particles();
    }

    /// Drifts slide where they are too steep, spill over edges and thaw.
    fn settle(&mut self, dt: f32) {
        let mut lumps: Vec<(f32, f32, f32)> = Vec::new();
        // Tilted, a card is a slope: its snow keeps to the angle of repose
        // measured against the real ground, so it creeps downhill and, past
        // that angle, flows off the lower end.
        let bias = self.card_slope() * CELL;
        // Tilted, it moves like sand, not water: only where it stands past
        // its (steeper) angle of repose, a limited amount per moment, in
        // uneven clumps; and it no longer evens out.
        let tilted = bias != 0.0;
        let tick = (self.time * 9.0) as u32;
        // Face down, it falls off everything, the more the further over.
        let shed = if self.face < -FACE_DOWN_FROM { (-self.face - FACE_DOWN_FROM) * FACE_DOWN_RATE } else { 0.0 };
        let ploughing = self.truck.active;
        let zone = self.truck.zone;
        for s in self.surfaces.iter_mut() {
            if !s.live {
                continue;
            }
            let n = s.heights.len();
            // While the truck works the bottom drift, the heap ahead of its
            // blade follows the blade's rules (see plough_floor).
            let (zone_lo, zone_hi) = if ploughing && s.shape == Shape::Floor { zone } else { (0, 0) };
            let free = |i: usize| i < zone_lo || i >= zone_hi;
            // Tilted (a card or the bottom drift; not the dome): stick and
            // slip, as sand does. It holds until somewhere the slope,
            // against the real ground, passes the angle of repose; then it
            // gives way for a moment and slides in a burst until it lies
            // at the lower angle of a slide, and holds again. The flows are
            // worked out from one snapshot, the same both ways (no running
            // through the whole drift in one go).
            if tilted && s.shape != Shape::Dome {
                let top = |s: &Surface, i: usize| s.base(i) - s.heights[i];
                if s.slip <= 0.0 {
                    let mut steepest = 0.0f32;
                    for i in 0..n.saturating_sub(1) {
                        if free(i) && free(i + 1) {
                            steepest = steepest.max((top(s, i + 1) - top(s, i) + bias).abs());
                        }
                    }
                    // Past the lower end nothing holds it.
                    if s.shape == Shape::Ledge && n > 1 {
                        let end = if bias > 0.0 { n - 1 } else { 0 };
                        steepest = steepest.max(s.heights[end] + bias.abs());
                    }
                    if steepest > TILT_STATIC {
                        s.slip = 0.25 + 0.35 * hash01(index_seed(s.left), tick);
                    }
                }
                if s.slip > 0.0 {
                    s.slip -= dt;
                    let mut flow = vec![0.0f32; n];
                    for i in 0..n.saturating_sub(1) {
                        if !free(i) || !free(i + 1) {
                            continue;
                        }
                        let d = top(s, i + 1) - top(s, i) + bias; // > 0: i stands higher
                        if d.abs() <= TILT_DYNAMIC {
                            continue;
                        }
                        // Grains do not all go at once: each spot its own way.
                        let clump = 0.3 + 1.4 * hash01(i as u32 / 3, tick);
                        let want = (d.abs() - TILT_DYNAMIC) * 0.5;
                        let from = if d > 0.0 { i } else { i + 1 };
                        let moved = want.min(s.heights[from] * 0.5).min(TILT_FLOW * clump * dt);
                        flow[i] += if d > 0.0 { moved } else { -moved }; // + : i → i+1
                    }
                    for i in 0..n.saturating_sub(1) {
                        s.heights[i] -= flow[i];
                        s.heights[i + 1] += flow[i];
                    }
                    // Over the lower end of a card it pours off as crumbs.
                    if s.shape == Shape::Ledge && n > 1 {
                        let end = if bias > 0.0 { n - 1 } else { 0 };
                        let over = s.heights[end] + bias.abs() - TILT_DYNAMIC;
                        if over > 0.0 {
                            let moved = (over * 0.5).min(s.heights[end]).min(TILT_FLOW * dt * 1.5);
                            s.heights[end] -= moved;
                            s.crumbs[(end / 4).min(63)] += moved;
                        }
                    }
                    for h in s.heights.iter_mut() {
                        *h = h.max(0.0);
                    }
                }
            } else {
                s.slip = 0.0;
                for _ in 0..2 {
                    for i in 0..n.saturating_sub(1) {
                        if !free(i) || !free(i + 1) {
                            continue;
                        }
                        // On a flat card compare the snow's tops; on the dome its
                        // depth (its capacity already thins it down the sides,
                        // and comparing tops there would slide it all off).
                        let diff = if s.shape == Shape::Dome {
                            s.heights[i] - s.heights[i + 1]
                        } else {
                            (s.base(i + 1) - s.heights[i + 1]) - (s.base(i) - s.heights[i])
                        }; // > 0: cell i stands higher
                        if diff > MAX_SLOPE && s.heights[i] > 0.0 {
                            let moved = ((diff - MAX_SLOPE) * 0.5).min(s.heights[i]);
                            s.heights[i] -= moved;
                            s.heights[i + 1] += moved;
                        } else if -diff > MAX_SLOPE && s.heights[i + 1] > 0.0 {
                            let moved = ((-diff - MAX_SLOPE) * 0.5).min(s.heights[i + 1]);
                            s.heights[i + 1] -= moved;
                            s.heights[i] += moved;
                        }
                    }
                }
            }
            // Face down: it comes off, here more, there less, crumbling.
            if shed > 0.0 {
                for i in 0..n {
                    if s.heights[i] <= 0.0 {
                        continue;
                    }
                    let rate = shed * (0.3 + 1.4 * hash01(i as u32 / 5, tick / 2));
                    let take = s.heights[i] * (1.0 - (-rate * dt).exp());
                    s.heights[i] -= take;
                    s.crumbs[(i / 4).min(63)] += take;
                }
            }
            // Fresh snow is soft: it evens out between neighbours (the total
            // stays the same), so drifts are rounded hills, not sharp peaks.
            // Not while tilted: then it would run like water.
            let k = if tilted { 0.0 } else { (dt * if s.shape == Shape::Dome { 0.35 } else { 1.2 }).min(0.05) };
            if n > 2 {
                let mut previous = s.heights[0];
                for i in 1..n - 1 {
                    if !free(i - 1) || !free(i) || !free(i + 1) {
                        previous = s.heights[i];
                        continue;
                    }
                    let current = s.heights[i];
                    let next = s.heights[i + 1];
                    let flow_left = (current - previous) * k * 0.5;
                    let flow_right = (current - next) * k * 0.5;
                    let new_current = current - flow_left - flow_right;
                    s.heights[i - 1] += flow_left;
                    s.heights[i + 1] += flow_right;
                    s.heights[i] = new_current;
                    previous = new_current;
                }
            }
            for i in 0..n {
                if !free(i) {
                    continue;
                }
                let cap = s.capacity(i);
                if s.heights[i] > cap {
                    let extra = s.heights[i] - cap;
                    s.heights[i] = cap;
                    if s.shape != Shape::Floor {
                        // More than it holds: it crumbles off the card's
                        // front edge right there and drops.
                        s.crumbs[(i / 4).min(63)] += extra;
                    }
                }
                s.heights[i] = (s.heights[i] - MELT * dt).max(0.0);
            }
            // Crumbs off the front edge drop once enough has gathered.
            for bucket in 0..((n + 3) / 4).min(64) {
                if s.crumbs[bucket] > s.spill_at {
                    let i = (bucket * 4 + 2).min(n - 1);
                    lumps.push((s.cell_x(i), s.base(i), s.crumbs[bucket]));
                    s.crumbs[bucket] = 0.0;
                }
            }
        }
        for (x, y, amount) in lumps {
            self.drop_off_front(x, y, amount);
        }
        // The next lump needs a different amount, so they come irregularly.
        for s in self.surfaces.iter_mut() {
            s.spill_at = self.rng.range(1.2, 3.0);
        }
    }

    /// Snow that breaks off a card falls off its front edge, the side
    /// facing us, right where it was: chunks start just below the card's top
    /// (so they don't land back on it), barely moving sideways, and drop
    /// fast, heavy as they are, onto what lies below; a little powder
    /// comes off with them.
    fn drop_off_front(&mut self, x: f32, y: f32, amount: f32) {
        if self.flakes.len() > PARTICLE_BUDGET {
            self.lump(x, y + 1.0, 0.0, 15.0, amount);
            return;
        }
        // It pours: fine grains, each a little apart and a little later
        // (started a little lower), not a few balls.
        let mut left = amount;
        let mut k = 0;
        while left > 0.02 && k < 24 {
            let size = self.rng.range(0.6, 1.25);
            let part = (size * size * VOLUME).min(left);
            left -= part;
            k += 1;
            let mut grain = self.new_flake(false);
            grain.x = x + self.rng.range(-3.5, 3.5);
            grain.y = y + 0.5 + self.rng.range(0.0, 5.0);
            grain.layer = 1;
            grain.size = (part / VOLUME).sqrt().max(0.5);
            grain.alpha = self.rng.range(0.8, 0.97);
            grain.vx = self.rng.range(-4.0, 4.0);
            grain.vy = self.rng.range(10.0, 35.0);
            grain.fall = self.rng.range(70.0, 105.0);
            grain.sway = self.rng.range(0.5, 2.0);
            grain.heavy = true;
            self.flakes.push(grain);
        }
        if left > 0.02 {
            // A very big break: the rest comes as a couple of soft clumps.
            self.lump(x, y + 1.0, 0.0, 15.0, left);
        }
    }

    /// A card that holds a lot of snow now and then lets part of it go: the
    /// drift's front over a stretch of a fifth to two fifths of the card,
    /// around a heavy spot, breaks away and crumbles off the card's front
    /// edge over half a second to a second, losing about half its depth
    /// there (more in the middle of the stretch). The chunks drop straight
    /// down in front of the card, not off its ends.
    fn avalanches(&mut self, dt: f32) {
        let mut drops: Vec<(f32, f32, f32)> = Vec::new();
        for index in 0..self.surfaces.len() {
            let roll = self.rng.next();
            let share = self.rng.range(0.2, 0.4);
            let spot = self.rng.next();
            let duration = self.rng.range(0.5, 1.1);
            let break_at = self.rng.range(0.4, 1.1);
            let s = &mut self.surfaces[index];
            if !s.live || s.shape == Shape::Floor || s.heights.len() < 8 {
                s.slide_dir = 0.0;
                continue;
            }
            let n = s.heights.len();
            if s.slide_dir == 0.0 {
                let mean = s.heights.iter().sum::<f32>() / n as f32;
                // About once in three seconds while it is this heavy.
                if mean < s.max_height * AVALANCHE_AT || roll > dt * 0.33 {
                    continue;
                }
                // Around a heavy spot: of the deeper cells, one at random.
                let deep: Vec<usize> = (0..n).filter(|&i| s.heights[i] > mean).collect();
                let centre = if deep.is_empty() { n / 2 } else { deep[((spot * deep.len() as f32) as usize).min(deep.len() - 1)] };
                let half = ((n as f32 * share) as usize / 2).max(2);
                s.slide_cells = centre.saturating_sub(half);
                s.slide_end = (centre + half).min(n - 1);
                s.slide_dir = 1.0;
                s.slide_time = 0.0;
                // Rate that leaves about 40% after the whole time.
                s.slide_speed = (2.5f32).ln() / duration;
                s.slide_out = duration;
            }
            s.slide_time += dt;
            let (lo, hi) = (s.slide_cells, s.slide_end);
            let span = (hi - lo).max(1) as f32;
            for i in lo..=hi {
                // Bell-shaped: the middle of the stretch goes most.
                let t = (i - lo) as f32 / span;
                let weight = (t * std::f32::consts::PI).sin().max(0.15);
                let take = s.heights[i] * (1.0 - (-s.slide_speed * weight * dt).exp());
                s.heights[i] -= take;
                s.crumbs[(i / 4).min(63)] += take;
            }
            for bucket in (lo / 4)..=((hi / 4).min(63)) {
                if s.crumbs[bucket] > break_at {
                    let i = (bucket * 4 + 2).min(n - 1);
                    drops.push((s.cell_x(i), s.base(i), s.crumbs[bucket]));
                    s.crumbs[bucket] = 0.0;
                }
            }
            if s.slide_time >= s.slide_out {
                s.slide_dir = 0.0;
            }
        }
        for (x, y, amount) in drops {
            self.drop_off_front(x, y, amount);
        }
    }

    /// The snowplough: called when the drift along the bottom is deep, it
    /// drives across, scrapes the snow up in front of its blade and takes
    /// it away past the other edge.
    fn drive_truck(&mut self, dt: f32) {
        let floor = self.surfaces.iter().position(|s| s.live && s.shape == Shape::Floor);
        let width = self.width;
        let truck = &mut self.truck;
        truck.cooldown -= dt;
        if !truck.active {
            let Some(index) = floor else { return };
            let s = &self.surfaces[index];
            let mean = s.heights.iter().sum::<f32>() / s.heights.len().max(1) as f32;
            if truck.cooldown > 0.0 || mean < s.max_height * TRUCK_CALL {
                truck.delay = -1.0;
                return;
            }
            if truck.delay < 0.0 {
                truck.delay = if truck.hurry { 0.8 } else { 3.0 + (self.rng.next() * 7.0) };
            }
            truck.delay -= dt;
            if truck.delay > 0.0 {
                return;
            }
            truck.active = true;
            truck.dir = if truck.last_dir != 0.0 {
                -truck.last_dir
            } else if self.rng.next() < 0.5 {
                1.0
            } else {
                -1.0
            };
            truck.x = if truck.dir > 0.0 { -(BLADE_FRONT + 6.0) } else { width + BLADE_FRONT + 6.0 };
            truck.load = 0.0;
            truck.delay = -1.0;
            truck.box_snow = 0.0;
            truck.cab_snow = 0.0;
            truck.speed = TRUCK_SPEED;
            truck.body = 0.0;
            truck.belt = 0.0;
            truck.hopper = 0.0;
        }
        // The engine pulls it towards its working speed; the heap on the
        // blade holds it back, so a big heap slows it and makes it labour.
        let resist_before = truck.resist;
        // Loading, it drives only as fast as the conveyor takes the snow:
        // a full hopper (deep snow) slows it down.
        let loading = truck.body < BODY_CAPACITY;
        let target = if loading {
            TRUCK_SPEED * (1.15 - truck.hopper / HOPPER_MAX).clamp(0.25, 1.0)
        } else {
            TRUCK_SPEED
        };
        let pull = ((target - truck.speed) * 1.5).clamp(-30.0, 45.0);
        let accel = pull - truck.resist;
        truck.speed = (truck.speed + accel * dt).clamp(10.0, 75.0);
        truck.throttle = ((TRUCK_SPEED - truck.speed) / 20.0
            + truck.resist / 40.0
            + truck.hopper / HOPPER_MAX * 0.5)
            .clamp(0.15, 1.0);
        truck.x += truck.dir * truck.speed * dt;
        // In the truck's own frame (drawn facing right, mirrored when it
        // drives left) the wheels always turn forwards.
        truck.wheel += truck.speed * dt / TRUCK_WHEEL;
        // The body on its springs: it squats when it speeds up, dips its
        // nose when the heap bites harder, and the road shakes it a little.
        let bite = if dt > 0.0 { (truck.resist - resist_before) / dt } else { 0.0 };
        let kick_roll = self.rng.next();
        let kick = self.rng.range(-1.0, 1.0);
        // The load on the blade presses its nose down a little.
        let pitch_acc = -90.0 * (truck.pitch + truck.resist * 0.0018) - 9.0 * truck.pitch_v - bite * 0.0012 + accel * 0.0005;
        truck.pitch_v += pitch_acc * dt;
        if kick_roll < dt * 2.5 {
            truck.pitch_v += kick * 0.05;
            truck.lift_v += kick.abs() * 6.0;
        }
        truck.pitch = (truck.pitch + truck.pitch_v * dt).clamp(-0.06, 0.06);
        let lift_acc = -160.0 * truck.lift - 11.0 * truck.lift_v;
        truck.lift_v += lift_acc * dt;
        truck.lift = (truck.lift + truck.lift_v * dt).clamp(-2.0, 2.0);
        let dir = truck.dir;
        let face = truck.x + dir * BLADE_FRONT;
        let back = truck.x - dir * CONVOY_REAR;
        if let Some(index) = floor {
            self.plough_floor(index, face, back, dir, dt);
        }
        let still_deep = floor.is_some_and(|index| {
            let s = &self.surfaces[index];
            let mean = s.heights.iter().sum::<f32>() / s.heights.len().max(1) as f32;
            mean > s.max_height * TRUCK_CALL
        });
        let truck = &mut self.truck;
        if (truck.dir > 0.0 && truck.x > width + CONVOY_REAR + 4.0)
            || (truck.dir < 0.0 && truck.x < -CONVOY_REAR - 4.0)
        {
            truck.active = false;
            truck.last_dir = truck.dir;
            // Gone with its load.
            truck.load += truck.body + truck.belt + truck.hopper;
            truck.body = 0.0;
            truck.belt = 0.0;
            truck.hopper = 0.0;
            // Deep snow takes more than one pass: what spilled behind the
            // blade is still there, so it turns round and comes back soon,
            // from the other side.
            truck.cooldown = if still_deep { 1.5 } else { 40.0 };
            truck.hurry = still_deep;
        }
    }

    /// Snow on the moving truck now and then slides off its roofs: off the
    /// back of the box and the front of the cab, and drops to the ground.
    fn shed_roof_snow(&mut self, dt: f32) {
        if !self.truck.active {
            return;
        }
        let floor_y = self
            .surfaces
            .iter()
            .find(|s| s.live && s.shape == Shape::Floor)
            .map_or(self.height, |s| s.b);
        let (tx, dir) = (self.truck.x, self.truck.dir);
        if self.truck.box_snow > 6.0 && self.rng.next() < dt * 0.8 {
            let amount = self.rng.range(1.0, 2.5).min(self.truck.box_snow);
            self.truck.box_snow -= amount;
            let vx = dir * self.truck.speed * 0.6 - dir * self.rng.range(5.0, 15.0);
            self.lump(tx - dir * 146.0, floor_y - 40.0, vx, -4.0, amount);
        }
        if self.truck.cab_snow > 4.0 && self.rng.next() < dt * 0.6 {
            let amount = self.rng.range(0.8, 1.8).min(self.truck.cab_snow);
            self.truck.cab_snow -= amount;
            let vx = dir * (self.truck.speed + self.rng.range(5.0, 15.0));
            self.lump(tx + dir * 26.0, floor_y - 47.0, vx, -6.0, amount);
        }
    }

    /// The blade works the bottom drift like a granular material. The
    /// blade is a wall from the floor up: the snow it passes is scraped off
    /// the floor and packed against its face. There it piles up and topples
    /// forward wherever the heap is steeper than packed snow holds (a
    /// sandpile rule that keeps every bit of snow), so a rolling mound grows
    /// ahead of the truck, its front slope shedding clumps that tumble down
    /// and land ahead again; above the blade's top it rolls over forward.
    /// What the mound pushes past the window's edge has been carried away.
    fn plough_floor(&mut self, index: usize, face: f32, back: f32, dir: f32, dt: f32) {
        let speed = self.truck.speed;
        let mut hopper = self.truck.hopper;
        let loading = self.truck.body < BODY_CAPACITY;
        let mut tumbling: Vec<(f32, f32, f32)> = Vec::new(); // x, y, amount
        let mut carried = 0.0;
        let mut spray: Option<(f32, f32)> = None;
        let cast_off = 0.0;
        let mut resist = 0.0;
        let mut curl: Option<(f32, f32)> = None;
        let mut spill_behind: Option<(f32, f32)> = None;
        let curl_amount: f32;
        let zone: (usize, usize);
        {
            let s = &mut self.surfaces[index];
            let n = s.heights.len();
            if n == 0 {
                return;
            }
            let cell_of = |x: f32| ((x - s.left) / CELL).floor() as isize;
            // The first cell ahead of the face.
            // The first cell not yet under the blade at all.
            let front = if dir > 0.0 { cell_of(face) + 1 } else { cell_of(face) - 1 };
            let ahead = |i: isize| (0..70).contains(&((i - front) * dir as isize));
            // The heap: from the blade 140 px ahead. Further on, the drift
            // is just snow lying there and settles as usual.
            const HEAP_CELLS: isize = 70;
            // Settling leaves alone the heap and everything under the truck
            // (else snow at the blade would seep back under it, behind the
            // edge that has already passed).
            let rear = cell_of(back);
            zone = if dir > 0.0 {
                (rear.clamp(0, n as isize) as usize, (front + HEAP_CELLS).clamp(0, n as isize) as usize)
            } else {
                ((front - HEAP_CELLS + 1).clamp(0, n as isize) as usize, (rear + 1).clamp(0, n as isize) as usize)
            };
            // Scrape, smoothly: the blade's bottom edge passes over each cell
            // gradually, so each step takes from a cell only the part the
            // edge has just passed (cells further back are already bare).
            // It goes against the face. The heap ahead is not touched here.
            let face_before = face - dir * speed * dt;
            let passed = |left: f32, at: f32| {
                if dir > 0.0 {
                    ((at - left) / CELL).clamp(0.0, 1.0)
                } else {
                    ((left + CELL - at) / CELL).clamp(0.0, 1.0)
                }
            };
            let mut pushed = 0.0;
            for i in 0..n {
                let left = s.left + i as f32 * CELL;
                let middle = left + CELL * 0.5;
                // Only under the truck: between its rear and the blade.
                if (middle - back) * dir < 0.0 {
                    continue;
                }
                let now = passed(left, face);
                if now <= 0.0 || s.heights[i] <= 0.0 {
                    continue;
                }
                let before = passed(left, face_before);
                if before >= 1.0 {
                    // Passed already: what lies here now fell or spilled
                    // behind the blade and stays.
                    continue;
                }
                let take = if now >= 1.0 {
                    s.heights[i]
                } else {
                    s.heights[i] * ((now - before).max(0.0) / (1.0 - before))
                };
                s.heights[i] -= take;
                pushed += take;
            }
            // The loader's arms sweep what the intake passes into the
            // hopper, and take from any heap lying at the intake as far as
            // the hopper has room; what the hopper can't hold stays heaped
            // at the front (and is pushed). Once the body is full the
            // intake is raised and it only pushes.
            if loading {
                hopper += pushed;
                pushed = 0.0;
                if front >= 0 && (front as usize) < n {
                    let f = front as usize;
                    let eat = s.heights[f].min((HOPPER_MAX - hopper).max(0.0));
                    s.heights[f] -= eat;
                    hopper += eat;
                }
                if hopper > HOPPER_MAX {
                    pushed = hopper - HOPPER_MAX;
                    hopper = HOPPER_MAX;
                }
            }
            if front >= 0 && (front as usize) < n {
                s.heights[front as usize] += pushed;
            } else if (front < 0 && dir < 0.0) || (front >= n as isize && dir > 0.0) {
                carried += pushed;
            } else {
                // The blade hasn't reached the window yet.
            }
            // Topple: several passes a step so the heap keeps its shape
            // while it moves. Only cells ahead of the face take part (the
            // blade is a wall), and the mound's far side, where it meets
            // the fresh drift, too.
            let rng_seed = (self.time * 1000.0) as u32;
            let mut roll = rng_seed;
            let mut over_top = 0.0;
            for _ in 0..20 {
                let range: Box<dyn Iterator<Item = usize>> = if dir > 0.0 {
                    Box::new(0..n.saturating_sub(1))
                } else {
                    Box::new((0..n.saturating_sub(1)).rev())
                };
                for i in range {
                    let (a, b) = (i as isize, i as isize + 1);
                    if !ahead(a) || !ahead(b) {
                        continue;
                    }
                    let diff = s.heights[i] - s.heights[i + 1]; // floor is level
                    // Clumpy snow: each time, each spot holds a slightly
                    // different slope, so the surface stays rough and
                    // shifts as the heap moves.
                    // Fixed for each spot (not re-rolled every frame, which
                    // would make the surface flicker).
                    let spot = (i as u32).wrapping_mul(2654435761) >> 22;
                    let repose = PACKED_REPOSE * (0.9 + (spot % 1000) as f32 * 0.0002);
                    if diff.abs() <= repose {
                        continue;
                    }
                    let (from, to) = if diff > 0.0 { (i, i + 1) } else { (i + 1, i) };
                    let moved = ((diff.abs() - repose) * 0.5).min(s.heights[from]);
                    s.heights[from] -= moved;
                    s.heights[to] += moved;
                    // On the mound's front slope, now and then a clump
                    // breaks away and tumbles down instead of sliding.
                    let downhill_forward = ((to as isize - from as isize) as f32) * dir > 0.0;
                    roll = roll.wrapping_mul(1664525).wrapping_add(1013904223);
                    // Only on the heap's front slope, well ahead of the blade
                    // (near the blade a clump would fly back over it).
                    let well_ahead = (s.cell_x(from) - face) * dir > 30.0;
                    if downhill_forward && well_ahead && moved > 0.8 && (roll >> 8) % 1000 < 4 {
                        let clump = (moved * 0.8).min(s.heights[to]).min(1.5);
                        s.heights[to] -= clump;
                        tumbling.push((s.cell_x(from), s.base(from) - s.heights[from], clump));
                    }
                }
            }
            // (After the heap has settled this step, so what was just pushed
            // against the blade has had its chance to roll forward first.)
            // Nothing vanishes: everything the blade takes stays in view.
            // It heaps up ahead of the blade; where the heap stands above the
            // blade's top, snow rides over it: most of it curls forward off
            // the moldboard onto the heap, some spills over the back and drops
            // to the road right behind the blade, under the truck, where it
            // stays (the blade has passed) and is left behind as a trail.
            if front >= 0 && (front as usize) < n {
                let f = front as usize;
                // Loose as sand, the snow against the intake stands no higher
                // than its top: whatever comes on top goes over at once.
                let above = s.heights[f] - BLADE_HEIGHT;
                if above > 0.0 {
                    let roll_over = above;
                    s.heights[f] -= roll_over;
                    // The higher the heap stands over the blade, the more of
                    // what rides over goes down its back: a heap can't grow
                    // much above the blade, and what the truck can't push
                    // stays behind for its next pass.
                    let pressure = (s.heights[f] - BLADE_HEIGHT + roll_over) / BLADE_HEIGHT;
                    let share = (0.45 + pressure * 2.0).min(0.9);
                    let back_spill = roll_over * share;
                    over_top += roll_over - back_spill;
                    curl = Some((s.cell_x(f), s.base(f) - s.heights[f]));
                    // Behind the blade: 4 to 10 px back from its face.
                    let behind = [(4.0, 0.4), (7.0, 0.35), (10.0, 0.25)];
                    for (distance, share) in behind {
                        let x = face - dir * distance;
                        let i = cell_of(x);
                        if i >= 0 && (i as usize) < n {
                            s.heights[i as usize] += back_spill * share;
                        } else {
                            carried += back_spill * share;
                        }
                    }
                    if back_spill > 0.05 {
                        spill_behind = Some((face - dir * 6.0, s.base(f) - BLADE_HEIGHT));
                    }
                }
            }
            curl_amount = over_top;
            // Right at the blade the snow is churned: even it out over the
            // few cells there (keeping the total), so it doesn't jitter.
            for k in 0..3isize {
                let a = front + dir as isize * k;
                let b = a + dir as isize;
                if a < 0 || b < 0 || a as usize >= n || b as usize >= n {
                    break;
                }
                let (a, b) = (a as usize, b as usize);
                let flow = (s.heights[a] - s.heights[b]) * 0.25;
                s.heights[a] -= flow;
                s.heights[b] += flow;
            }
            if front >= 0 && (front as usize) < n {
                let f = front as usize;
                if s.heights[f] > BLADE_HEIGHT * 0.7 {
                    spray = Some((s.cell_x(f), s.base(f) - s.heights[f]));
                }
            }
            // How hard the heap pushes back: the snow it shoves along, up to
            // 90 px ahead of the blade.
            for i in 0..n {
                let d = (s.cell_x(i) - face) * dir;
                if d > 0.0 && d < 90.0 {
                    resist += s.heights[i];
                }
            }
            // The mound's front reaching the window's edge goes out with it.
            let edge = if dir > 0.0 { n - 1 } else { 0 };
            if ahead(edge as isize) && s.heights[edge] > PACKED_REPOSE {
                let out = s.heights[edge] - PACKED_REPOSE;
                s.heights[edge] -= out;
                carried += out;
            }
        }
        self.truck.load += carried;
        self.truck.zone = zone;
        // Up the conveyor and into the body.
        let lifted = hopper.min(CONVEYOR * dt);
        hopper -= lifted;
        self.truck.belt += lifted;
        let tipped = self.truck.belt * (dt / BELT_TIME).min(1.0);
        self.truck.belt -= tipped;
        self.truck.body = (self.truck.body + tipped).min(BODY_CAPACITY * 1.05);
        self.truck.hopper = hopper;
        self.truck.resist = resist * 0.008;
        // The curl of snow off the blade's end: thrown up and forward, it
        // flies and fades (it lands off the road, out of this view).
        // A steady stream, not bursts: what was cast is let out evenly.
        self.truck.casting += cast_off;
        let stream = (self.truck.casting / 0.3).floor();
        if stream >= 1.0 {
            self.truck.casting -= stream * 0.3;
            let top = self.surfaces[index].b - BLADE_HEIGHT;
            let count = (stream as usize).min(4);
            for _ in 0..count {
                let vx = dir * (speed + self.rng.range(25.0, 60.0));
                let vy = -self.rng.range(55.0, 95.0);
                let size = self.rng.range(0.6, 1.1);
                let y = top - self.rng.range(0.0, 4.0);
                let x = face + dir * self.rng.range(-2.0, 2.0);
                self.powder(x, y, vx, vy, size);
            }
        }
        if let Some((x, y)) = spill_behind {
            if self.rng.next() < dt * 10.0 {
                let vx = dir * speed * self.rng.range(0.6, 0.9);
                let vy = self.rng.range(-10.0, 15.0);
                let size = self.rng.range(0.7, 1.2);
                self.powder(x, y, vx, vy, size);
            }
        }
        if let Some((x, y)) = curl {
            // Loose grains over the top, thrown a little ahead: they land on
            // the heap and the snow they carry with them.
            let mut left = curl_amount;
            if self.flakes.len() > PARTICLE_BUDGET && left > 0.02 {
                let vx = dir * (speed + 15.0);
                self.lump(x, y, vx, -15.0, left);
                left = 0.0;
            }
            while left > 0.02 {
                let size = self.rng.range(0.6, 1.2);
                let part = (size * size * VOLUME).min(left);
                left -= part;
                let mut grain = self.new_flake(false);
                grain.x = x + self.rng.range(-1.5, 1.5);
                grain.y = y - self.rng.range(0.0, 2.0);
                grain.layer = 1;
                grain.size = (part / VOLUME).sqrt().max(0.5);
                grain.alpha = 0.95;
                grain.vx = dir * (speed + self.rng.range(8.0, 30.0));
                grain.vy = -self.rng.range(10.0, 35.0);
                grain.fall = self.rng.range(70.0, 100.0);
                grain.sway = self.rng.range(0.3, 1.5);
                grain.heavy = true;
                self.flakes.push(grain);
            }
        }
        for (x, y, amount) in tumbling {
            // The heap moves with the blade, and a clump rolling down its
            // front goes faster still (it must not drop back behind it).
            let vx = dir * (speed + self.rng.range(8.0, 30.0));
            let vy = -self.rng.range(4.0, 18.0);
            self.lump(x, y, vx, vy, amount);
        }
        // Powder kicked up off the top of a heap high on the blade.
        if let Some((x, y)) = spray {
            if self.rng.next() < dt * 8.0 {
                let vx = dir * self.rng.range(15.0, 45.0);
                let vy = -self.rng.range(25.0, 60.0);
                let size = self.rng.range(0.8, 1.3);
                self.powder(x, y, vx, vy, size);
            }
        }
    }

    /// The pointer cuts through drifts with its own shape, the usual arrow:
    /// the tip at (px, py), a vertical left side 17 px down and a slanting
    /// right side out to (12, 12). In each column of snow the part inside the
    /// arrow goes (the snow above settles into its place). Where it goes
    /// depends on the side that leads: moving right the slanting side lifts
    /// it up and ahead like an angled blade, moving left the vertical side
    /// pushes it off the card's front so it drops; moving up or down it is
    /// thrown that way. A still pointer digs nothing.
    fn plough(&mut self, px: f32, py: f32, pvx: f32, pvy: f32, speed: f32, _dt: f32) {
        const WIDTH: f32 = ARROW_WIDTH;
        if speed < 15.0 {
            // At rest the pointer still holds the snow off: what would lie
            // inside the arrow is heaped against its sides instead.
            for s in self.surfaces.iter_mut() {
                if !s.live || px + WIDTH < s.left || px > s.left + s.heights.len() as f32 * CELL {
                    continue;
                }
                let n = s.heights.len();
                let mut to_left = 0.0;
                let mut to_right = 0.0;
                for i in 0..n {
                    let along = s.cell_x(i) - px;
                    if !(0.0..=WIDTH).contains(&along) || s.heights[i] <= 0.02 {
                        continue;
                    }
                    let Some((top, bottom)) = arrow_span(along) else { continue };
                    let (arrow_top, arrow_bottom) = (py + top, py + bottom);
                    let base = s.base(i);
                    let overlap = arrow_bottom.min(base) - arrow_top.max(base - s.heights[i]);
                    if overlap <= 0.0 {
                        continue;
                    }
                    let take = overlap.min(s.heights[i]);
                    s.heights[i] -= take;
                    if along < WIDTH * 0.5 { to_left += take } else { to_right += take }
                }
                let li = ((px - s.left) / CELL).floor() as isize - 1;
                let ri = ((px + WIDTH - s.left) / CELL).ceil() as isize + 1;
                for (i, amount) in [(li, to_left), (ri, to_right)] {
                    if amount <= 0.0 {
                        continue;
                    }
                    let i = i.clamp(0, n as isize - 1) as usize;
                    s.heights[i] += amount * 0.6;
                    if i > 0 { s.heights[i - 1] += amount * 0.2 } else { s.heights[i] += amount * 0.2 }
                    if i + 1 < n { s.heights[i + 1] += amount * 0.2 } else { s.heights[i] += amount * 0.2 }
                }
            }
            return;
        }
        let sideways = pvx.abs() > pvy.abs();
        // Moving left, the arrow's vertical side leads: a wall, it pushes the
        // snow it meets off the card's front edge, and it falls down right
        // there. Nothing is gathered ahead and nothing is thrown up.
        let bulldoze = sideways && pvx < 0.0;
        let mut cut: Vec<(f32, f32, f32, f32)> = Vec::new(); // x, y, amount, card's front edge
        for s in self.surfaces.iter_mut() {
            if !s.live || px + WIDTH < s.left || px > s.left + s.heights.len() as f32 * CELL {
                continue;
            }
            for i in 0..s.heights.len() {
                let x = s.cell_x(i);
                let along = x - px;
                if !(0.0..=WIDTH).contains(&along) || s.heights[i] <= 0.02 {
                    continue;
                }
                // The arrow's top and bottom (stem included) at this column.
                let Some((top, bottom)) = arrow_span(along) else { continue };
                let (arrow_top, arrow_bottom) = (py + top, py + bottom);
                let base = s.base(i);
                let snow_top = base - s.heights[i];
                let overlap = arrow_bottom.min(base) - arrow_top.max(snow_top);
                if overlap <= 0.0 {
                    continue;
                }
                let take = overlap.min(s.heights[i]);
                s.heights[i] -= take;
                if bulldoze {
                    cut.push((x, base, take, base));
                    continue;
                }
                // Released just above what is left there (not inside the
                // drift, from where it would drop through the card).
                cut.push((x, (base - s.heights[i]).min(arrow_top) - 1.0, take, base));
            }
        }
        // The cut snow, gathered into lumps of about a flake's worth.
        let mut bucket = 0.0;
        let mut puffs = 0;
        let count = cut.len();
        for (k, (x, y, amount, edge)) in cut.into_iter().enumerate() {
            bucket += amount;
            if bucket < 1.0 && k + 1 < count {
                continue;
            }
            let (vx, vy) = if sideways && pvx > 0.0 {
                // The slanting side leads: up and ahead, like an angled blade.
                (pvx * 0.6, -self.rng.range(40.0, 90.0))
            } else if sideways {
                // The vertical side leads: pushed off the front, it drops,
                // carried only a little the way the pointer goes.
                (pvx * 0.15, self.rng.range(10.0, 30.0))
            } else {
                (pvx * 0.3 + self.rng.range(-20.0, 20.0), pvy * 0.45)
            };
            // About half of it is knocked over the card's front edge and
            // falls past the card; the rest goes up from the drift and may
            // land on it again.
            let over_edge = bulldoze || self.rng.next() < 0.45;
            let from = if over_edge { edge + 1.0 } else { y };
            self.lump(x, from, vx, if over_edge { vy.max(5.0) } else { vy }, bucket);
            bucket = 0.0;
            if !bulldoze && puffs < 3 && self.rng.next() < 0.5 {
                puffs += 1;
                let size = self.rng.range(0.8, 1.3);
                let pvy_ = vy * 0.6 - self.rng.range(10.0, 40.0);
                let pvx_ = vx * 0.8 + self.rng.range(-15.0, 15.0);
                self.powder(x, y, pvx_, pvy_, size);
            }
        }
    }

    fn write_particles(&mut self) {
        let floor_y = self
            .surfaces
            .iter()
            .find(|s| s.live && s.shape == Shape::Floor)
            .map_or(self.height, |s| s.b);
        let t = &self.truck;
        self.truck_out = [
            if t.active { 1.0 } else { 0.0 },
            t.x,
            floor_y,
            t.dir,
            t.load,
            t.wheel,
            t.box_snow,
            t.cab_snow,
            t.pitch,
            t.lift,
            t.speed,
            t.throttle,
            t.body / BODY_CAPACITY,
            t.belt,
            t.hopper,
        ];
        self.particles.clear();
        for f in &self.flakes {
            self.particles.extend_from_slice(&[
                f.x,
                f.y,
                f.size,
                f.alpha,
                f.rot,
                f.sprite as f32,
                f.layer as f32,
            ]);
        }
        for s in self.surfaces.iter_mut() {
            s.out.clear();
            if !s.live {
                continue;
            }
            for i in 0..s.heights.len() {
                let base = s.base(i);
                let x = s.cell_x(i);
                s.out.extend_from_slice(&[x, base - s.heights[i], base]);
            }
        }
    }
}

// ------------------------------------------------------------ interface ---

static mut SIM: Option<Sim> = None;

fn sim() -> &'static mut Sim {
    // Single-threaded WebAssembly: the page calls in one at a time.
    unsafe { (*core::ptr::addr_of_mut!(SIM)).as_mut().expect("snow_init first") }
}

#[no_mangle]
pub extern "C" fn snow_init(width: f32, height: f32, seed: u32) {
    unsafe {
        *core::ptr::addr_of_mut!(SIM) = Some(Sim::new(width, height, seed));
    }
}

#[no_mangle]
pub extern "C" fn snow_resize(width: f32, height: f32) {
    let s = sim();
    s.width = width;
    s.height = height;
}

/// How many flakes should be falling (the page scales it to the window's
/// area and lowers it if frames run late).
#[no_mangle]
pub extern "C" fn snow_density(count: u32) {
    let s = sim();
    s.target = count as usize;
    // Fewer wanted: drop the extra falling flakes, never the powder.
    let mut falling = s.flakes.len() - s.powder;
    let mut i = 0;
    while falling > s.target && i < s.flakes.len() {
        if s.flakes[i].life < 0.0 {
            s.flakes.swap_remove(i);
            falling -= 1;
        } else {
            i += 1;
        }
    }
}

/// Surface `index`: shape 0 a card's top (left, top, width), 1 a round
/// button (centre x, centre y, radius), 2 the window's bottom (left, top,
/// width); `max_height` is the deepest its snow may get, `radius` a card's
/// corner radius.
#[no_mangle]
pub extern "C" fn snow_surface(index: u32, shape: u32, a: f32, b: f32, c: f32, max_height: f32, radius: f32) {
    if (index as usize) < MAX_SURFACES {
        sim().set_surface(index as usize, shape, a, b, c, max_height, radius);
    }
}

/// Surfaces from `count` on are out of sight (their snow kept for them).
#[no_mangle]
pub extern "C" fn snow_surface_count(count: u32) {
    // Out of sight, not gone: a screen coming back draws its cards over a
    // few frames, and a card missing for a moment must find its snow again
    // (it was wiped, and Home came back with bare cards).
    let s = sim();
    for surface in s.surfaces.iter_mut().skip(count as usize) {
        surface.live = false;
    }
}

#[no_mangle]
pub extern "C" fn snow_pointer(x: f32, y: f32, vx: f32, vy: f32, active: u32) {
    sim().pointer = (x, y, vx, vy, active != 0);
}

#[no_mangle]
pub extern "C" fn snow_step(dt: f32) {
    sim().step(dt);
}

#[no_mangle]
pub extern "C" fn snow_particles_ptr() -> *const f32 {
    sim().particles.as_ptr()
}

#[no_mangle]
pub extern "C" fn snow_particles_count() -> u32 {
    (sim().particles.len() / PARTICLE_STRIDE) as u32
}

#[no_mangle]
pub extern "C" fn snow_pile_ptr(index: u32) -> *const f32 {
    sim().surfaces.get(index as usize).map_or(core::ptr::null(), |s| s.out.as_ptr())
}

#[no_mangle]
pub extern "C" fn snow_pile_count(index: u32) -> u32 {
    sim().surfaces.get(index as usize).map_or(0, |s| (s.out.len() / PILE_STRIDE) as u32)
}

/// The snowplough: active, x (its middle), the bottom it drives on,
/// direction (+1 right), snow scraped up, wheel turn.
#[no_mangle]
pub extern "C" fn snow_truck_ptr() -> *const f32 {
    sim().truck_out.as_ptr()
}

/// Development: send the snowplough now, whatever the drift.
#[no_mangle]
pub extern "C" fn snow_call_truck() {
    let s = sim();
    if !s.truck.active {
        s.truck.active = true;
        s.truck.dir = if s.rng.next() < 0.5 { 1.0 } else { -1.0 };
        s.truck.x = if s.truck.dir > 0.0 { -(BLADE_FRONT + 6.0) } else { s.width + BLADE_FRONT + 6.0 };
        s.truck.load = 0.0;
        s.truck.box_snow = 0.0;
        s.truck.cab_snow = 0.0;
        s.truck.speed = TRUCK_SPEED;
    }
}

/// The pointer's arrow (the usual 24 px one, outline included), relative to
/// its tip, as two convex parts: the head (the tip, the vertical left side
/// down to 16.5 px, the slanting right side out to the right point) and the
/// stem that sticks out of its bottom down and to the right.
const ARROW_HEAD: [(f32, f32); 3] = [(0.0, 0.0), (0.0, 16.5), (11.6, 11.6)];
const ARROW_STEM: [(f32, f32); 4] = [(4.0, 12.8), (6.8, 18.8), (9.4, 17.6), (6.7, 11.7)];
/// The stem's top edge (from its last point to its first) lies inside the
/// head: a point is never pushed out through it.
const STEM_INNER_EDGE: usize = 3;
const ARROW_WIDTH: f32 = 11.6;

/// For a point inside a convex polygon: the outward normal of the nearest
/// side (skipping `inner`) and how deep in the point is.
fn polygon_hit(poly: &[(f32, f32)], inner: Option<usize>, x: f32, y: f32) -> Option<(f32, f32, f32)> {
    let count = poly.len() as f32;
    let cx = poly.iter().map(|p| p.0).sum::<f32>() / count;
    let cy = poly.iter().map(|p| p.1).sum::<f32>() / count;
    let mut best: Option<(f32, f32, f32)> = None;
    for k in 0..poly.len() {
        let (ax, ay) = poly[k];
        let (bx, by) = poly[(k + 1) % poly.len()];
        let (ex, ey) = (bx - ax, by - ay);
        let length = (ex * ex + ey * ey).sqrt();
        let (mut nx, mut ny) = (ey / length, -ex / length);
        if nx * (cx - ax) + ny * (cy - ay) > 0.0 {
            nx = -nx;
            ny = -ny;
        }
        let distance = (x - ax) * nx + (y - ay) * ny; // < 0 inside
        if distance >= 0.0 {
            return None;
        }
        if Some(k) == inner {
            continue;
        }
        if best.map_or(true, |b| -distance < b.2) {
            best = Some((nx, ny, -distance));
        }
    }
    best
}

/// For a point inside the arrow, the outward normal of the side to push it
/// out through and how deep in it is; None outside.
fn arrow_hit(x: f32, y: f32) -> Option<(f32, f32, f32)> {
    polygon_hit(&ARROW_HEAD, None, x, y).or_else(|| polygon_hit(&ARROW_STEM, Some(STEM_INNER_EDGE), x, y))
}

/// Where a convex polygon covers the vertical line at x: its top and bottom.
fn polygon_span(poly: &[(f32, f32)], x: f32) -> Option<(f32, f32)> {
    let mut top = f32::MAX;
    let mut bottom = f32::MIN;
    for k in 0..poly.len() {
        let (ax, ay) = poly[k];
        let (bx, by) = poly[(k + 1) % poly.len()];
        if x < ax.min(bx) || x > ax.max(bx) {
            continue;
        }
        if (bx - ax).abs() < 1e-4 {
            top = top.min(ay.min(by));
            bottom = bottom.max(ay.max(by));
        } else {
            let y = ay + (by - ay) * (x - ax) / (bx - ax);
            top = top.min(y);
            bottom = bottom.max(y);
        }
    }
    (bottom > top).then_some((top, bottom))
}

/// The arrow's top and bottom at a column `x` px right of the tip.
fn arrow_span(x: f32) -> Option<(f32, f32)> {
    match (polygon_span(&ARROW_HEAD, x), polygon_span(&ARROW_STEM, x)) {
        (Some(h), Some(t)) => Some((h.0.min(t.0), h.1.max(t.1))),
        (h, t) => h.or(t),
    }
}

/// The pointer's move over one step, for collisions with it.
#[derive(Clone, Copy)]
struct PointerPath {
    lx: f32,
    ly: f32,
    px: f32,
    py: f32,
    vx: f32,
    vy: f32,
    swept: (f32, f32, f32, f32),
}

impl PointerPath {
    /// Snow can't pass through the pointer, whatever their speeds. Seen from
    /// the pointer, the flake moved from where it was against the pointer's
    /// old position to where it is against the new one; the first point of
    /// that path inside the arrow is where they met. The flake is put just
    /// outside that side, where the pointer now is, so it is carried along.
    /// Snow doesn't bounce: the pointer only takes away the flake's motion
    /// into it (and the pointer's own push, which drag soon eats up), and it
    /// rubs: sliding along a side slows it, so on the slanting top a flake
    /// creeps down and drops off the right point.
    fn collide(&self, f: &mut Flake, old_x: f32, old_y: f32, dt: f32) {
        let (x0, y0, x1, y1) = self.swept;
        if f.x.max(old_x) < x0 || f.x.min(old_x) > x1 || f.y.max(old_y) < y0 || f.y.min(old_y) > y1 {
            return;
        }
        let (ax, ay) = (old_x - self.lx, old_y - self.ly);
        let (bx, by) = (f.x - self.px, f.y - self.py);
        let span = (bx - ax).abs().max((by - ay).abs());
        let samples = ((span / 1.5).ceil() as usize).clamp(1, 96);
        for k in 0..=samples {
            let t = k as f32 / samples as f32;
            let rx = ax + (bx - ax) * t;
            let ry = ay + (by - ay) * t;
            let Some((nx, ny, depth_in)) = arrow_hit(rx, ry) else { continue };
            f.x = self.px + rx + nx * (depth_in + 0.35);
            f.y = self.py + ry + ny * (depth_in + 0.35);
            let rvx = f.vx - self.vx;
            let rvy = f.vy - self.vy;
            let vn = rvx * nx + rvy * ny;
            if vn < 0.0 {
                // Into the side: that part stops (no bounce), and the rest
                // slides with friction.
                let (tx, ty) = (rvx - vn * nx, rvy - vn * ny);
                let rub = (-7.0 * dt).exp();
                f.vx = self.vx + tx * rub;
                f.vy = self.vy + ty * rub;
                // Not the pointer's full speed: a pushed flake is carried by
                // the side itself (the position above), not thrown.
                let speed = (f.vx * f.vx + f.vy * f.vy).sqrt();
                if speed > 120.0 {
                    f.vx *= 120.0 / speed;
                    f.vy *= 120.0 / speed;
                }
            }
            return;
        }
    }
}

#[derive(Clone, Copy, PartialEq)]
enum TruckPart {
    Blade,
    Cab,
    Box,
}

/// Which part of the truck a point is in, given relative to its middle
/// (x along its way, y up from the floor negative): the shapes match what
/// Snowfall.tsx draws.
fn truck_part(x: f32, y: f32) -> Option<TruckPart> {
    // The loader's feeder apron on the ground in front.
    if (33.0..=54.0).contains(&x) && (-12.0..=0.0).contains(&y) {
        return Some(TruckPart::Blade);
    }
    // The loader: low body and its cab.
    if (-16.0..=36.0).contains(&x) && (-22.0..=-8.0).contains(&y) {
        return Some(TruckPart::Cab);
    }
    if (4.0..=24.0).contains(&x) && (-47.0..=-22.0).contains(&y) {
        return Some(TruckPart::Cab);
    }
    // The dump truck behind (its middle 95 px back): cab and body.
    let x = x + 95.0;
    if (-2.0..=35.0).contains(&x) && y <= -13.0 {
        let top = if x < 20.0 { -46.0 } else if x < 28.0 { -46.0 + (x - 20.0) * 1.9 } else { -30.5 };
        if y >= top {
            return Some(TruckPart::Cab);
        }
    }
    if (-50.0..=-2.0).contains(&x) && (-40.0..=-13.0).contains(&y) {
        return Some(TruckPart::Box);
    }
    None
}

/// Tests: lay an even drift of `depth` px on a surface.
#[no_mangle]
pub extern "C" fn snow_debug_fill(index: usize, depth: f32) {
    if let Some(s) = sim().surfaces.get_mut(index) {
        for h in s.heights.iter_mut() {
            *h = depth;
        }
    }
}

/// A surface out of sight (a card scrolled away): it takes no snow and is
/// not drawn, but keeps what lies on it for when it comes back.
#[no_mangle]
pub extern "C" fn snow_surface_hide(index: u32) {
    if let Some(s) = sim().surfaces.get_mut(index as usize) {
        s.live = false;
    }
}

/// For the next `seconds`, moving surfaces don't shake their snow off.
/// A surface shaken gently (a card stretched as the page is pulled past its
/// end): `share` (0…1) of its snow crumbles off its front edge and falls.
#[no_mangle]
pub extern "C" fn snow_crumble(index: u32, share: f32) {
    let share = if share.is_finite() { share.clamp(0.0, 1.0) } else { 0.0 };
    let s = sim();
    if let Some(surface) = s.surfaces.get_mut(index as usize) {
        if !surface.live || surface.shape == Shape::Floor {
            return;
        }
        let n = surface.heights.len();
        for i in 0..n {
            let take = surface.heights[i] * share;
            surface.heights[i] -= take;
            surface.crumbs[(i / 4).min(63)] += take;
        }
    }
}

/// A surface jolted: `share` (0…1) of its snow jumps off.
#[no_mangle]
pub extern "C" fn snow_shake(index: u32, share: f32) {
    let share = if share.is_finite() { share.clamp(0.0, 1.0) } else { 0.0 };
    sim().shake(index as usize, share);
}

/// Someone blowing at the screen: from (x, y) (screen units, may lie off
/// the screen), strength 0…1 (0: nobody blows).
#[no_mangle]
pub extern "C" fn snow_blow(x: f32, y: f32, strength: f32) {
    let s = sim();
    let k = if strength.is_finite() { strength.clamp(0.0, 1.0) } else { 0.0 };
    s.blow = (if x.is_finite() { x } else { 0.0 }, if y.is_finite() { y } else { 0.0 }, k);
}

/// Where "down" is on the screen (from the phone's gravity sensor): across
/// and down, each about −1…1; (0, 1) held upright.
#[no_mangle]
pub extern "C" fn snow_tilt(across: f32, down: f32, face: f32) {
    let s = sim();
    let a = if across.is_finite() { across.clamp(-1.0, 1.0) } else { 0.0 };
    let d = if down.is_finite() { down.clamp(-1.0, 1.0) } else { 1.0 };
    s.tilt = (a, d);
    s.face = if face.is_finite() { face.clamp(-1.0, 1.0) } else { 0.0 };
}

#[no_mangle]
pub extern "C" fn snow_calm(seconds: f32) {
    let s = sim();
    s.calm_until = s.time + seconds;
}

// ------------------------------------------------------- saving drifts ---

static mut SCRATCH: Vec<f32> = Vec::new();

/// Room for `len` numbers the page writes before snow_surface_load.
#[no_mangle]
pub extern "C" fn snow_scratch(len: u32) -> *mut f32 {
    unsafe {
        let scratch = &mut *core::ptr::addr_of_mut!(SCRATCH);
        scratch.clear();
        scratch.resize(len as usize, 0.0);
        scratch.as_mut_ptr()
    }
}

/// A surface's drift, saved earlier (now in the scratch room, `len`
/// cells), laid back on it; stretched if its width changed since.
#[no_mangle]
pub extern "C" fn snow_surface_load(index: u32, len: u32) {
    let saved = unsafe { &*core::ptr::addr_of!(SCRATCH) };
    let len = (len as usize).min(saved.len());
    if len == 0 {
        return;
    }
    if let Some(s) = sim().surfaces.get_mut(index as usize) {
        let count = s.heights.len();
        for (i, h) in s.heights.iter_mut().enumerate() {
            let j = (i * len / count.max(1)).min(len - 1);
            *h = saved[j].max(0.0);
        }
    }
}

/// A surface's drift for saving: where its cells are and how many.
#[no_mangle]
pub extern "C" fn snow_surface_heights_ptr(index: u32) -> *const f32 {
    sim().surfaces.get(index as usize).map_or(core::ptr::null(), |s| s.heights.as_ptr())
}

#[no_mangle]
pub extern "C" fn snow_surface_len(index: u32) -> u32 {
    sim().surfaces.get(index as usize).map_or(0, |s| s.heights.len() as u32)
}

/// The kind of a surface (0 card, 1 button, 2 bottom), to check a saved
/// drift belongs to it.
#[no_mangle]
pub extern "C" fn snow_surface_shape(index: u32) -> u32 {
    sim().surfaces.get(index as usize).map_or(99, |s| match s.shape {
        Shape::Ledge => 0,
        Shape::Dome => 1,
        Shape::Floor => 2,
    })
}

// ------------------------------------------------------------- Android ---

/// The same simulation for the Android app, through JNI: the class
/// com.tobevpn.app.newyear.SnowNative. Read-outs copy into Kotlin float
/// arrays (the caller sizes them from the counts).
#[cfg(target_os = "android")]
mod android {
    use super::*;
    use jni::objects::{JClass, JFloatArray};
    use jni::sys::{jfloat, jint};
    use jni::JNIEnv;

    fn copy_out(env: &mut JNIEnv, out: &JFloatArray, ptr: *const f32, len: usize) -> jint {
        if ptr.is_null() || len == 0 {
            return 0;
        }
        let capacity = env.get_array_length(out).unwrap_or(0) as usize;
        let n = len.min(capacity);
        let data = unsafe { core::slice::from_raw_parts(ptr, n) };
        let _ = env.set_float_array_region(out, 0, data);
        n as jint
    }

    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_init(_: JNIEnv, _: JClass, w: jfloat, h: jfloat, seed: jint) {
        snow_init(w, h, seed as u32);
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_resize(_: JNIEnv, _: JClass, w: jfloat, h: jfloat) {
        snow_resize(w, h);
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_density(_: JNIEnv, _: JClass, count: jint) {
        snow_density(count.max(0) as u32);
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_surface(
        _: JNIEnv, _: JClass, index: jint, shape: jint, a: jfloat, b: jfloat, c: jfloat, max_height: jfloat, radius: jfloat,
    ) {
        snow_surface(index as u32, shape as u32, a, b, c, max_height, radius);
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_surfaceHide(_: JNIEnv, _: JClass, index: jint) {
        snow_surface_hide(index as u32);
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_surfaceCount(_: JNIEnv, _: JClass, count: jint) {
        snow_surface_count(count.max(0) as u32);
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_pointer(
        _: JNIEnv, _: JClass, x: jfloat, y: jfloat, vx: jfloat, vy: jfloat, active: jint,
    ) {
        snow_pointer(x, y, vx, vy, active as u32);
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_step(_: JNIEnv, _: JClass, dt: jfloat) {
        snow_step(dt);
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_crumble(_: JNIEnv, _: JClass, index: jint, share: jfloat) {
        snow_crumble(index.max(0) as u32, share);
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_shake(_: JNIEnv, _: JClass, index: jint, share: jfloat) {
        snow_shake(index.max(0) as u32, share);
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_blow(_: JNIEnv, _: JClass, x: jfloat, y: jfloat, strength: jfloat) {
        snow_blow(x, y, strength);
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_tilt(_: JNIEnv, _: JClass, across: jfloat, down: jfloat, face: jfloat) {
        snow_tilt(across, down, face);
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_calm(_: JNIEnv, _: JClass, seconds: jfloat) {
        snow_calm(seconds);
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_callTruck(_: JNIEnv, _: JClass) {
        snow_call_truck();
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_particleCount(_: JNIEnv, _: JClass) -> jint {
        snow_particles_count() as jint
    }
    /// Particles, 7 numbers each: x, y, size, alpha, rot, sprite, layer.
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_particles<'a>(mut env: JNIEnv<'a>, _: JClass<'a>, out: JFloatArray<'a>) -> jint {
        let n = snow_particles_count() as usize * 7;
        copy_out(&mut env, &out, snow_particles_ptr(), n)
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_pileCount(_: JNIEnv, _: JClass, index: jint) -> jint {
        snow_pile_count(index as u32) as jint
    }
    /// A surface's drift, 3 numbers a cell: x, top, base.
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_pile<'a>(mut env: JNIEnv<'a>, _: JClass<'a>, index: jint, out: JFloatArray<'a>) -> jint {
        let n = snow_pile_count(index as u32) as usize * 3;
        copy_out(&mut env, &out, snow_pile_ptr(index as u32), n)
    }
    /// The snow loader, 15 numbers (see write_particles).
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_truck<'a>(mut env: JNIEnv<'a>, _: JClass<'a>, out: JFloatArray<'a>) -> jint {
        copy_out(&mut env, &out, snow_truck_ptr(), 15)
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_surfaceLen(_: JNIEnv, _: JClass, index: jint) -> jint {
        snow_surface_len(index as u32) as jint
    }
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_surfaceShape(_: JNIEnv, _: JClass, index: jint) -> jint {
        snow_surface_shape(index as u32) as jint
    }
    /// A surface's cells, for saving.
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_heights<'a>(mut env: JNIEnv<'a>, _: JClass<'a>, index: jint, out: JFloatArray<'a>) -> jint {
        let n = snow_surface_len(index as u32) as usize;
        copy_out(&mut env, &out, snow_surface_heights_ptr(index as u32), n)
    }
    /// Saved cells laid back on a surface.
    #[no_mangle]
    pub extern "system" fn Java_com_tobevpn_app_newyear_SnowNative_load<'a>(env: JNIEnv<'a>, _: JClass<'a>, index: jint, cells: JFloatArray<'a>) {
        let len = env.get_array_length(&cells).unwrap_or(0) as usize;
        if len == 0 {
            return;
        }
        let room = snow_scratch(len as u32);
        let slice = unsafe { core::slice::from_raw_parts_mut(room, len) };
        if env.get_float_array_region(&cells, 0, slice).is_ok() {
            snow_surface_load(index as u32, len as u32);
        }
    }
}

