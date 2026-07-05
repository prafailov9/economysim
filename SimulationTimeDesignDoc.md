# Simulation Time — Design Doc

**Project:** Real-time 2D city economy simulation (Java)
**Scope of this doc:** How to model and control the passage of time. Strategies, trade-offs, and a recommended architecture that supports **freeze**, **fast-forward**, and **fine-grained per-citizen observation**.

---

## 1. The one idea everything hangs on: two clocks

There are two completely separate notions of time, and the whole feature set you want (pause, fast-forward, slow-mo, reproducibility) comes from **keeping them decoupled**:

- **Wall-clock time** — real time, what passes on your watch. Measured with `System.nanoTime()`.
- **Simulation time** — time *inside* the city. How old citizens are, when rent is due, what hour the shop opens.

The ratio between them is the **time scale** (a.k.a. speed multiplier):

| Speed | Meaning |
|-------|---------|
| `0×`  | Frozen. Wall time keeps passing, sim time does not. |
| `1×`  | Your chosen baseline pace (see §5.2 — "1×" does *not* have to mean 1 sim-second per real-second). |
| `4×`  | Sim time advances 4× faster than at baseline. |
| `∞` (max) | Advance sim time as fast as the CPU allows, ignore wall time entirely. |

If you ever find yourself reading `System.currentTimeMillis()` to decide *what citizens do*, stop — that couples your world to the wall clock and makes pause/fast-forward/save-load painful. The sim should have its own clock that you advance manually.

---

## 2. The strategies

Five families, roughly from "simplest / worst fit" to "what I'd actually build."

### A. Variable timestep (frame-rate-dependent `dt`)

Each iteration, you advance sim time by however much wall time elapsed since the last iteration.

```java
long now = System.nanoTime();
double dt = (now - last) / 1e9;   // seconds elapsed
last = now;
world.update(dt);                 // dt varies every frame
```

**How fast-forward works:** multiply `dt`. **How freeze works:** set `dt = 0`.

- ✅ Trivial to write; always uses the full machine; visually smooth.
- ❌ **Non-deterministic.** Two runs with identical input produce different results because `dt` depends on machine load. Fatal for an economy sim where you want to replay "what happened to citizen #4172."
- ❌ Large `dt` (during fast-forward or a stutter) makes things **skip over events** — a citizen can teleport past a shop, a needs-meter can overshoot. Integration becomes unstable.

**Verdict:** Fine for a toy. Don't use it here.

### B. Fixed timestep, frame-locked (one tick per frame)

Every iteration advances sim time by a *constant* `dt`, and you try to run iterations at a fixed wall rate.

```java
while (running) {
    world.step();           // always the same dt of sim time
    clock.advance();
    sleepUntilNextFrame();  // aim for e.g. 10 fps
}
```

**How fast-forward works:** sleep less (run frames faster). **How freeze works:** skip the `step()`.

- ✅ Deterministic step size; simple.
- ❌ Speed is welded to frame rate, and if the machine can't keep up the **whole sim silently slows down** (sim time falls behind wall time). Rendering and simulation are tangled together.

**Verdict:** A stepping stone to (C). Not the end state.

### C. Fixed timestep with an accumulator ⭐ (the standard game-loop)

The classic "Fix Your Timestep" pattern. Sim always advances in **constant `dt` chunks**, but you **decouple** how often you simulate from how often you render. You bank elapsed wall time in an accumulator and spend it one fixed tick at a time.

```java
double accumulator = 0;
while (running) {
    long now = System.nanoTime();
    accumulator += (now - last) * speed;   // speed scales real time
    last = now;

    int steps = 0;
    while (accumulator >= NANOS_PER_TICK && steps < MAX_CATCHUP) {
        world.step();          // fixed dt, every time
        clock.advance();
        accumulator -= NANOS_PER_TICK;
        steps++;
    }
    render();                  // as often as you like, independent of ticks
}
```

**How fast-forward works:** scale the wall time you feed in (`* speed`) — or just run more ticks per loop. **How freeze works:** feed `0` time in (and don't bank wall time while paused — see §5.4).

- ✅ **Deterministic** (constant `dt` + seeded RNG ⇒ identical, replayable runs).
- ✅ Speed is a clean multiplier, fully independent of frame rate.
- ✅ Rendering can be smooth at 60 fps while the sim ticks at, say, 10 Hz (interpolate between ticks — §5.6).
- ✅ Trivial to serialize (save the tick count + RNG state + world).
- ⚠️ You must guard the **spiral of death** (§5.3) and decide a tick resolution (§5.1).
- ⚠️ Naively, *every* citizen is touched *every* tick — that's your performance ceiling, addressed by (E)/(F).

**Verdict:** This is the heartbeat of your sim.

### D. Discrete Event Simulation (event-driven / next-event time progression)

Don't step time at all. Keep a **priority queue of future events** ordered by their scheduled sim-time. Pop the earliest, **jump the clock straight to it**, process it (which may schedule new events), repeat. Time *skips* over periods where nothing happens.

```java
record Event(long dueTick, long seq, Runnable action) {}

while (!queue.isEmpty()) {
    Event e = queue.poll();
    clock.jumpTo(e.dueTick());   // teleport time forward
    e.action().run();            // may schedule further events
}
```

This is the operations-research approach (queueing systems, factories, SimPy). A sleeping citizen doesn't cost 480 minute-ticks — you schedule one `wakeUp` event 8 hours out and jump there.

**How fast-forward works:** it's *inherent* — there's no pacing, you just process events as fast as the CPU allows. To make it real-time instead, you **throttle**: sleep until the wall clock catches up to the next event's sim-time. **How freeze works:** stop pulling from the queue.

- ✅ Brilliant when events are **sparse** and timescales vary wildly (a transaction = ms, a career = years). No wasted cycles.
- ✅ Fast-forward is basically free.
- ❌ **Continuous things are awkward** — matrix movement and gradual need-decay don't have discrete "moments." You either chop them into many small events (losing the efficiency advantage) or compute them lazily/analytically on query.
- ❌ Your headline requirement — *"observe every citizen at each point in time"* — is hard here. Between events a citizen's state is *implicit*; "where is #4172 right now, mid-walk?" needs interpolation or lazy evaluation.
- ⚠️ Determinism needs careful **tie-breaking** of simultaneous events (the `seq` field above gives a stable order).

**Verdict:** Wrong as the *primary* model for continuous, observable, spatial behavior — but a perfect *complement* (see E).

### E. Hybrid: tick heartbeat + event queue ⭐⭐ (recommended)

Use **(C)** as the heartbeat for everything continuous and observable — matrix movement, need decay, rendering, "show me everyone right now." Layer **(D)** on top for discrete, far-apart future events — *"shift ends at T,"* *"rent due at T,"* *"shop restocks at T,"* *"citizen wakes at T."* Each tick, after advancing the clock, you drain any events that have come due.

```java
void step() {
    clock.advance();

    // 1) discrete scheduled events that are now due
    while (!queue.isEmpty() && queue.peek().dueTick() <= clock.tick()) {
        queue.poll().action().run();
    }

    // 2) continuous per-tick updates
    for (Citizen c : activeCitizens) {
        c.moveOneTick(matrix);
        c.decayNeeds();
        c.actIfIdle();         // free-time decisions based on capital, needs, goals
    }
}
```

You get the best of both: smooth, inspectable, deterministic real-time behavior **and** cheap scheduling of sparse future events without polling ("is it rent day yet?" every single tick for every citizen).

- ✅ Satisfies all four of your stated requirements at once (real-time, observable, freezable, fast-forwardable).
- ✅ Determinism preserved (fixed `dt`, seeded RNG, stable event tie-break).
- ⚠️ Two mechanisms to keep coherent, but they're cleanly separated.

**Verdict:** Build this.

### F. Advanced escape hatches (add only when you need them)

These trade fidelity for scale/speed. Don't build them up front; know they exist.

- **Staggered / time-sliced updates.** Instead of updating all *N* citizens every tick, update *N/k* of them per tick (round-robin). Per-tick cost becomes bounded; each citizen effectively updates every *k* ticks. Cheap, easy, and usually invisible. (Code in §5.7.)
- **Level-of-detail (LOD) / aggregate simulation.** When fast-forwarding a city of 100k, stop simulating every individual and switch to a coarse **statistical** model (births/deaths/jobs/prices evolve via aggregate equations), then **"rehydrate"** individuals when the user slows down to watch. This is how big city-builders and grand-strategy games survive high speeds. It's lossy and weakens per-citizen determinism, so reserve it for extreme fast-forward or very large populations.

---

## 3. Comparison at a glance

| Strategy | Time advances by | Determinism | Fast-forward | Freeze | Continuous movement / "observe everyone now" | Best for |
|---|---|---|---|---|---|---|
| A. Variable step | real `dt` (varies) | ❌ No | scale `dt` (unstable) | `dt=0` | ✅ easy / ✅ | toys, prototypes |
| B. Fixed, frame-locked | constant `dt` | ✅ Yes | sleep less | skip step | ✅ / ✅ | learning |
| C. Fixed + accumulator | constant `dt` | ✅ Yes | scale input / more ticks | feed 0 | ✅ / ✅ | the heartbeat |
| D. Event-driven | jump to next event | ✅ (w/ tie-break) | inherent | stop draining | ❌ awkward / ❌ awkward | sparse, multi-scale events |
| E. **Hybrid (C+D)** | constant `dt` + due events | ✅ Yes | scale + drain | feed 0 | ✅ / ✅ | **this project** |
| F. LOD / aggregate | coarse / statistical | partial | extreme | n/a | lossy | huge pops at max speed |

---

## 4. The mental model for "real time"

A genuine source of confusion worth settling early: **literal 1:1 real time is probably not what you want for "1×."**

A real workday is 8 hours. At 1 sim-second per real-second, you'd watch your screen for 8 real hours to see one citizen finish one shift — nothing economic is observable on a human timescale. So "real-time" for you means **"continuously running and live,"** not "synced to the wall clock."

Pick a baseline that makes a day watchable. For example **1 sim-minute per real-second** → a full 24-hour day plays out in 24 real minutes; that's your `1×`. From there `4×` gives a day in 6 minutes, `60×` a day in 24 seconds, and *max* runs as fast as the CPU manages. The baseline is just a tuning knob.

---

## 5. Working with time in practice

### 5.1 Represent the clock as an integer tick counter

Make the canonical clock a `long` counting **ticks**, not a `double` of seconds and *never* a wall-clock timestamp. Integers don't accumulate floating-point drift, they serialize exactly, and equality/ordering is exact.

Choose a base resolution equal to **the finest cadence any per-tick behavior must be observed at**, then derive everything coarser from it. If you want smooth matrix movement, a fine base (e.g., 1 tick = 1 sim-second) plus visual interpolation works well; if minute-granular movement is acceptable, 1 tick = 1 sim-minute keeps the loop cheaper.

```java
public final class SimClock {
    private long tick = 0;                       // canonical sim time
    public static final long MINUTES_PER_DAY = 24 * 60;

    public long tick()       { return tick; }
    public void advance()    { tick++; }
    public void jumpTo(long t){ tick = t; }       // used by event-driven paths

    // calendar derived from the counter — pick your unit; here 1 tick = 1 minute
    public int  minuteOfDay(){ return (int)(tick % MINUTES_PER_DAY); }
    public int  hour()       { return minuteOfDay() / 60; }
    public int  minute()     { return minuteOfDay() % 60; }
    public long day()        { return tick / MINUTES_PER_DAY; }
}
```

### 5.2 Run the sim on its own thread, separate from the UI

Keep the simulation loop off the UI/render thread so fast-forward can't freeze your window and repainting can't stall the sim. The standard safe handoff is a **double-buffer / immutable snapshot**: the sim writes state, then publishes a read-only snapshot the UI reads. Don't let the UI mutate live world state.

```java
// sim thread produces; UI thread consumes
private final AtomicReference<WorldSnapshot> latest = new AtomicReference<>();
// after each step (or every few ticks at high speed):
latest.set(world.snapshot());
// UI thread, on repaint:
WorldSnapshot s = latest.get();
```

### 5.3 The core loop with speed + pause + spiral-of-death guard

```java
public final class SimLoop implements Runnable {
    private static final long NANOS_PER_TICK = 100_000_000L; // 10 ticks/sec @ 1×
    private static final int  MAX_CATCHUP    = 8;            // guard (see below)

    private volatile double  speed   = 1.0;   // 0 = paused; <0 unused
    private volatile boolean maxSpeed = false; // true = unthrottled
    private volatile boolean running = true;

    private final World    world;
    private final SimClock clock;

    SimLoop(World world, SimClock clock) { this.world = world; this.clock = clock; }

    @Override public void run() {
        long last = System.nanoTime();
        double accumulator = 0;

        while (running) {
            long now = System.nanoTime();

            if (maxSpeed) {
                // run a fixed budget of ticks, ignore wall time entirely
                for (int i = 0; i < 1000 && running; i++) { world.step(); clock.advance(); }
                publishSnapshotThrottled();           // don't snapshot every tick here
                last = now;
                continue;
            }

            if (speed > 0) {
                accumulator += (now - last) * speed;
                int steps = 0;
                while (accumulator >= NANOS_PER_TICK && steps < MAX_CATCHUP) {
                    world.step();
                    clock.advance();
                    accumulator -= NANOS_PER_TICK;
                    steps++;
                }
                if (steps == MAX_CATCHUP) accumulator = 0; // drop the backlog, degrade gracefully
                publishSnapshot();
            } else {
                accumulator = 0;                           // PAUSED: bank no wall time (see 5.4)
            }

            last = now;
            sleepBriefly();                                // ~1–5 ms so we don't busy-spin
        }
    }

    public void pause()        { speed = 0; }
    public void resume()       { speed = 1; }
    public void setSpeed(double s){ maxSpeed = false; speed = s; }
    public void unleash()      { maxSpeed = true; }
    public void stop()         { running = false; }
}
```

**Spiral of death:** if a single tick takes longer than the wall time it represents (sim can't keep up — common at high speed or with a big population), the accumulator grows unbounded, you queue ever more catch-up ticks, fall further behind, and the app appears to hang. The fix is the `MAX_CATCHUP` cap: when you hit it, abandon the backlog. The sim then simply runs slower than the requested speed — **graceful degradation** instead of a freeze (sim time falls behind wall time but stays stable).

### 5.4 The pause gotcha

When paused, **do not keep accumulating wall time** (note the `accumulator = 0` in the paused branch, and `last = now` every iteration). If you let it bank seconds while paused, then on resume the loop fires a burst of catch-up ticks and the city lurches forward. Same applies after the user drags the window or the laptop sleeps — clamp or reset on resume.

### 5.5 Freeze and fast-forward, summarized

- **Freeze:** `speed = 0`. The loop keeps spinning (UI stays responsive), the model just doesn't `step()`.
- **Fast-forward (bounded):** `speed = 4` (etc.). More wall time per loop ⇒ more ticks per loop, capped by `MAX_CATCHUP`.
- **Fast-forward (max):** `maxSpeed = true`. Run ticks in fixed budgets with no sleep and throttle snapshots. This is where you'd later swap in LOD/aggregate sim (§F) if a full city can't keep up.

### 5.6 Smooth rendering between ticks (interpolation)

If the sim ticks at 10 Hz but you render at 60 fps, render the **interpolated** position between a citizen's previous and current tick state so movement looks fluid:

```java
double alpha = accumulator / (double) NANOS_PER_TICK;   // 0..1 within the current tick
float drawX = prevX + (currX - prevX) * (float) alpha;
float drawY = prevY + (currY - prevY) * (float) alpha;
```

This keeps the *logic* deterministic (fixed ticks) while the *visuals* stay smooth — exactly the payoff of strategy (C).

### 5.7 Bounding per-tick cost (staggered updates)

If touching every citizen every tick gets expensive, split them across `k` ticks. Movement/rendering can still run every tick; only the heavier decision logic is staggered.

```java
int k = 4;
long phase = clock.tick() % k;
for (Citizen c : citizens) {
    c.moveOneTick(matrix);                 // cheap: every tick
    if (c.id() % k == phase) c.think();  // expensive: every k-th tick
}
```

### 5.8 Determinism, save/load, and replay

With fixed `dt` + a **seeded** RNG + an integer clock, the entire run is reproducible. To save: persist `clock.tick()`, the RNG state, the event queue, and world state. To replay a bug: reload that state and step. Use **per-entity RNG streams** (seed derived from a master seed + entity id) so adding/removing one citizen doesn't perturb everyone else's random draws — this makes debugging "what happened to #4172" genuinely tractable.

### 5.9 Deterministic event queue

For the event side of the hybrid, break ties on simultaneous events with a monotonically increasing sequence number so ordering is stable across runs:

```java
record SimEvent(long dueTick, long seq, Runnable action) {}

PriorityQueue<SimEvent> queue = new PriorityQueue<>(
    Comparator.comparingLong(SimEvent::dueTick)
              .thenComparingLong(SimEvent::seq));   // stable tie-break ⇒ deterministic

long seqGen = 0;
void schedule(long inTicks, Runnable action) {
    queue.add(new SimEvent(clock.tick() + inTicks, seqGen++, action));
}
```

---

## 6. Recommendation

Build **Strategy E — a fixed-timestep accumulator loop (C) as the heartbeat, plus a scheduled-event priority queue (D) for discrete future events** — running on a dedicated simulation thread, with an **integer tick clock** and **seeded per-entity RNG**.

Mapped to your stated requirements:

- *Real-time, living city* → the accumulator loop ticks continuously; "1×" is a chosen watchable baseline (§4), not literal wall time.
- *Observe every citizen at each instant* → every tick yields a complete world snapshot you can inspect; this is exactly where event-only sims (D) struggle, which is why the tick heartbeat is non-negotiable for you.
- *Freeze* → `speed = 0` (UI stays live).
- *Fast-forward* → raise the multiplier, capped for stability; uncap for max speed.
- *Reproducible / debuggable* → fixed `dt` + seeded RNG + integer clock + stable event tie-break ⇒ identical, replayable runs and trivial save/load.

Control speed via **ticks-per-real-second with a catch-up cap**. Add **staggered updates** (§5.7) the moment per-tick cost bites. Keep **LOD/aggregate simulation** (§F) in your back pocket for extreme fast-forward or very large populations — don't build it until profiling demands it.

---

## 7. Suggested build order

1. `SimClock` (integer tick + calendar) and a bare accumulator loop on its own thread. Print `day/hour:minute` each tick. Prove pause/1×/4× work.
2. Add the `MAX_CATCHUP` guard and the pause gotcha fix (§5.3–5.4). Confirm it degrades gracefully when you deliberately overload `step()`.
3. Add the snapshot/double-buffer handoff and a minimal UI that renders the matrix (§5.2), with interpolation (§5.6).
4. Add the scheduled-event queue (§5.9) and migrate sparse events (shift end, rent, restock, wake-up) onto it.
5. Profile. Only then add staggered updates, and only much later consider LOD.

---

## 8. Decisions you still need to make

- **Tick resolution.** 1 tick = 1 sim-second (smoother movement, heavier loop) vs 1 sim-minute (cheaper, needs visual interpolation for movement)? Pick the finest cadence anything must be *observed* at.
- **Baseline pace for "1×."** How many sim-minutes per real-second feels right to watch? (e.g., 60 → a day in 24 min.)
- **Snapshot strategy.** Full immutable snapshot each publish (simplest, safe) vs concurrent structures with finer locking (faster, fiddlier). Start with snapshots.
- **Max-speed fidelity.** At unbounded fast-forward, keep simulating every citizen (accurate, slow) or switch to an aggregate model (fast, lossy)? Defer until you have a population size and a profile.