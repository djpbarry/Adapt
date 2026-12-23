# Revision Log

A chronological record of significant development decisions and changes to
ADAPT, and — more importantly — the mistakes made and lessons learned, so that
the modernisation of this repository does not repeat the missteps already
documented for its two upstream siblings
([`IAClassLibrary`](https://github.com/djpbarry/IAClassLibrary/blob/development/REVISION_LOG.md)
and
[`TrackerLibrary`](https://github.com/djpbarry/TrackerLibrary/blob/development/REVISION_LOG.md)).

ADAPT is the **end consumer** of the chain (`IAClassLibrary` →
`TrackerLibrary` → ADAPT): it is a Fiji/ImageJ plugin,
not a library, so the "public API" concerns that dominate the sibling logs
apply only lightly here. Its modernisation is instead about robustness,
testability, and UX, as laid out in `DEVELOPMENT_PLAN.md`.

Git commit messages provide the fine-grained record; this file is the distilled,
dated narrative plus the "what not to do again" notes.

## Conventions

- Entries are dated and reference commits and/or `DEVELOPMENT_PLAN.md` phases.
- "Lesson" entries state what went wrong and the rule to apply next time.
- Lessons marked *(inherited)* are carried forward from the sibling
  `REVISION_LOG.md` files, whose modernisation explicitly lists ADAPT as the
  final downstream consumer and intends these rules to guide it.

---

## 2026-12-23 — `blebbing_cell.ome.tiff` re-saved as Z=1, T=500

The bundled movie was stored as Z=500, T=1, so *Analyse Movie* rejected it when
opened normally. Dave re-saved it from Fiji with a macro (Bio-Formats importer
with *Swap dimensions*, then the Bio-Formats exporter with LZW) and replaced the
file.

- All 78,638,000 pixels are identical to the original. Size, channels, bit
  depth, compression and plane order are unchanged; pixel size and frame
  interval are still not set in the file.
- SHA-256: `6272487c…` before, `82d5a52a…` after.
- An interactive `4.0.39` run on the new file, opened without swapping, matches
  the same day's run on the old one: 546 of 547 files are byte-identical,
  images included, and `labels.zip` differs only in its timestamps.

Macros that open this file with `swap_dimensions` must now drop that option.
The `test_data/baselines/blebbing_cell.sha256` hashes have not been changed;
that is the next checklist item. No code change. Version bumped to `4.0.42`.

---

## 2026-12-23 — Interactive `Batch Analysis` passed; smoke test complete (#3, part C)

Dave ran `Batch Analysis` from the dialog (`4.0.39`, `blebbing_cell` preset) on
two movies made from `blebbing_cell`: `1_short` (first 100 frames), then
`2_full` (all 500), each split into single-channel cytosol (C2) and signal (C1)
stacks. This is the first check of a multi-file batch since the `4.0.36` fix.

- Both output folders are complete: root manifest, `labels.zip` and 12 tables.
- `2_full` matches the same day's single-movie `4.0.39` run: the same 547 file
  names, and all 15 CSVs, `parameters.json` and `README.md` byte-identical. So
  nothing carried over from the first movie, and the dialog's settings reach the
  manifest. Images were not compared.

That completes release blocker #3.

**Decision (Dave): re-save `blebbing_cell.ome.tiff` with the correct dimension
order before any baseline work.** It is stored as Z=500, T=1 and should be Z=1,
T=500. The file is the H5 baseline input, so the baseline preset, macro and
hashes should be made from the corrected file. This replaces the alternative of
documenting a workaround.

Docs only; no code change. Version bumped to `4.0.41`.

---

## 2026-12-23 — Cancellation smoke test passed (release blocker #3, A.9)

Dave cancelled an interactive `Analyse Movie` run once in each stage, then did a
full run in the same Fiji session (`4.0.39`; `blebbing_cell`, cytosol 2, signal
1, `test_data/blebbing_cell/params.json`). All three cancelled runs logged
`Analysis cancelled by user.` with no exceptions, ran no trajectory analysis and
wrote no `parameters.json`/`README.md`, so a missing manifest marks an
incomplete run.

| Cancelled during | Files left behind |
|---|---|
| Segmentation | none (empty output folder) |
| Cell outputs | 7 map TIFFs in `images/cell_000/`, no tables |
| Visualisations | 537 files: all cell outputs, 4 tables, both visualisation stacks, `labels.zip` |

The full run afterwards was unaffected: the same 547 file names as the `4.0.36`
run of 2026-12-05, and all 15 CSVs byte-identical. `README.md` differs only in
the version, and `parameters.json` only in `"60.0"` vs `"60"` (see the
2026-12-05 entry). Images were not compared. The log and files can't show
whether the progress window closed and Fiji stayed responsive after each cancel;
this was not separately confirmed.

**Finding: cancelling can be slow**, because the flag is only checked between
major steps:

- *Visualisations:* drawing the frames is quick; nearly all the time goes on
  saving the two stacks (about 13 s each), and `saveStacks()`/`saveOverlays()`
  don't check the flag. The third run therefore wrote everything before stopping.
- *Cell outputs:* there is no check during the fluorescence step, which took
  about 90 s in the third run.

Listed as a known issue in `RELEASE_NOTES.md`; not a release blocker.

Still to do for #3: interactive `Batch Analysis` (C). Docs only; no code change.
Version bumped to `4.0.40`.

---

## 2026-12-20 — README/docs review recorded as release to-dos

Compared `README.md` with the docs. Nothing contradicts, but the review found
one real first-run problem: the bundled `blebbing_cell.ome.tiff` is stored as
Z=500, T=1, so following README → tutorial → test data fails *Analyse Movie*'s
"Z=1, T>1" check. Also: the README has no install steps, doesn't mention
TrackMate import or the inTRACKtive export, and has only a partial Scripting
section; the YouTube tutorial is probably out of date; and "two image stacks
per cell" in `docs/index.md`/`AGENTS.md` is stale. All recorded as a "README
and docs review" item in the release checklist; no fixes made yet. Version
bumped to `4.0.39`.

**Update site decided: `CALM`** (same day, same version). The site already
exists (<https://sites.imagej.net/CALM/>) and is shared: it serves GIANI
3.4.9, AnaMorf and other Crick facility plugins, plus the old
`adapt-3.0.13.jar`, `iaclasslibrary-1.0.37.jar` and
`trackerlibrary-3.0.10.jar` in `plugins/`. Two consequences, recorded in B3a
and the release checklist: the release workflow must upload ADAPT's files
individually (`upload-complete-site` would delete the other plugins), and the
old library jars clash with the new `jars/IAClassLibrary-v2.5.0.jar` /
`jars/TrackerLibrary-v4.0.8.jar`, so the migration needs a decision that
takes GIANI 3.4.9 into account. `docs/getting_started.md` now says to enable
**CALM** instead of a non-existent **ADAPT** site.

Lesson: check what an update site already serves before planning uploads to
it; "the ADAPT update site" was assumed to be new and empty.

---

## 2026-12-20 — ReadTheDocs and wiki redirect done (C1.3)

Dave pasted the redirect into the GitHub wiki `Home` page and set up the RTD
default version. Checked: `https://adapt-docs.readthedocs.io/` serves the
`development` build of the ADAPT docs (all five sections, including the
Scripting and TrackMate pages). C1.3 and its release-checklist item are
ticked. Version bumped to `4.0.38`.

---

## 2026-12-20 — Machine-agnostic JDK note; release checklist refreshed

- **`AGENTS.md` no longer records a JDK path.** `ce0828d` changed it from
  `jdk-21.0.12.101-hotspot` to `jdk-21.0.13.9-hotspot` after a Temurin update
  on one machine, which made it wrong for the other machine (still on
  21.0.12). The path is machine-specific, so it now lives only in each
  machine's gitignored `bin/local-env.cmd` and `.claude/settings.local.json`.
- **Release checklist (`DEVELOPMENT_PLAN.md`):** status line updated to
  `4.0.37`. The smoke-test item now records what was done on 2026-12-05
  (A.1–A.8 and the TrackMate part) and names what's left: the cancel check
  (A.9) and interactive `Batch Analysis` (C). The G7 known-issue bullet notes
  it appears in GUI runs but not macro runs.

- **Docs link corrected.** `README.md` and `CITATION.cff` linked to
  `https://adapt.readthedocs.io/`, which serves an unrelated project
  (`hrgrimsl/adapt`, Python). ADAPT's docs build as the RTD project
  `adapt-docs`, so both now link to `https://adapt-docs.readthedocs.io/`; the
  prepared wiki redirect and plan C1.3 were updated to match.

Docs only; no code change. Version bumped to `4.0.37`.

Lessons: keep machine-specific paths out of committed docs when the project is
developed on more than one machine. Before linking to a hosted URL built from a
generic name, open it and check it really is this project.

---

## 2026-12-05 — Fix `Batch Analysis` skipping `finishAnalysis()`

Fixes the batch bug recorded in the entry below (release-checklist blocker).
`Analyse_Movie.analyse()` now ends with
`return protMode ? runPipeline() : finishAnalysis();`, so each batch file gets
the `TrajectoryAnalysis` tables and the `parameters.json`/`README.md` manifest.
Protrusion sub-analyses (`RunnableOutputGenerator`) still call only
`runPipeline()`. `finishAnalysis()` now returns `boolean`; the existing
`new Thread(this::finishAnalysis)` and `runMacro()` call sites are unchanged.

Just calling `finishAnalysis()` from batch would have crashed every file,
because batch never set two fields that the single-movie and TrackMate paths do:

- `props` was `null`, so `ParameterWriter.saveParameters()` would throw a
  `NullPointerException`, which the `IOException` catch doesn't catch. Batch now
  sets it from `gui.getProperties()` (GUI) or
  `ParameterProperties.fromUserVariables(uv)` (macro), as single-movie does.
- `startTime` was `null` (`Analyse_Batch.run()` overrides `run()` without
  calling the parent), so `Time.getDurationAsString(null)` would throw. Batch
  now sets it before each file, so the log reports each file's duration.

Single-movie and TrackMate output are unchanged, so the `blebbing_cell` baseline
is not affected. 31/31 green.

**Fiji check.** `bin\install-to-fiji.cmd` then `bin\smoke-test-fiji.cmd`
(`ALL_ADAPT_PLUGINS_LOADABLE`). Then a batch macro run: `blebbing_cell`, opened
as in `macros/Test_Macro.ijm` (Z/T swapped, Z=1, T=500), was split into
single-channel `cyto/` (C2) and `sig/` (C1) stacks, and
`run("Batch Analysis", "params=test_data/blebbing_cell/params.json cytodir=… sigdir=… output=…")`
was run on them. The output now has `parameters.json` and `README.md` at the
root, and `instantaneous_velocities`, `mean_square_displacements`,
`mean_velocities`, `run_lengths` and `spider_plot_data` in `tables/`, alongside
the files batch already wrote. The log shows the trajectory analysis running,
a per-file duration (`00:02:20`) and no errors. The text outputs were later
compared with a single-movie run (see part A below).

**Interactive `Analyse Movie` smoke test (release blocker #3, part A, steps
1–8; Dave, same day, `4.0.36`).** Covered the dialog, channel selection,
Load Preset, Preview overlay, range validation, Run with progress and the macro
recorder, all on `blebbing_cell` (cytosol 2, signal 1, `test_data/blebbing_cell/params.json`).
All passed. The output set is complete (root manifest, `images/`, 12 tables)
and the log shows no exceptions (duration `00:04:33`). Every text output is
byte-identical to the batch macro run above, apart from `parameters.json` (see
below). Findings:

- **GUI `parameters.json` records field text as typed.** This run wrote
  `"Frames per Minute" : "60"`, where the macro paths (`ParameterProperties`
  formatting the double) and the GUI after Load Preset both write `"60.0"`. The
  field was most likely retyped while restoring it after the validation check
  (A.6). Part B (preset loaded, field untouched) wrote `"60.0"`. Results are
  unaffected, but the H5 baseline hashes `parameters.json`, so make and check
  baselines with the macro (blocker #4), not by hand in the GUI.
- **The recorder captures ADAPT's internal ImageJ calls.** Besides the correct
  `run("Analyse Movie", "params=… cytosol=2 signal=1 output=…")`, the recording
  also contains `setOption("ScaleConversions", true)`,
  `selectImage("Mask of ")` (twice), `roiManager("Save", ".../labels.zip")` and
  `selectImage("blebbing_cell.ome.tiff")`, which are run from the analysis
  thread while the recorder is open. This was already present in `4.0.31` (see
  the untracked `macros/Recorded_Macro.ijm`). Replaying the raw recording may
  fail on `selectImage("Mask of ")`; not yet tried. Decision (Dave): ship it as
  a known issue in `RELEASE_NOTES.md`; the fix is deferred until after the
  release.
- **G7 `ParticleAnalyzer: threshold not set` appeared once per frame** in this
  GUI run, but not in the batch macro run or the earlier macro A/B runs. So it
  depends on ImageJ state (likely batch mode or the "Black background"
  setting), not on the input. It is still a known issue.

**`Analyse TrackMate File` smoke test (#3 part B; Dave, same day).** The
session XML was made in TrackMate 8.1.6 on the same movie: Thresholding detector
on channel 2 (threshold 71, *Simplify contours* on), area filter, Simple Sparse
LAP tracker, track filter on spot count. Running it through *Analyse TrackMate
File* (cytosol 2, signal 1, same preset) gave a complete output set (root
manifest, `images/`, 12 tables). The boundaries are TrackMate's contours, not
the circle fallback: radius from centroid at frame 0 is 66.8–92.0 px (ADAPT's
own segmentation is 62.5–90.7 px), with 728 vs 724 points. The values differ
slightly from part A, as expected for a different segmentation (e.g.
`run_lengths`, `blebs`), and `trajectories.csv` starts identically.

An **empty output folder** (`blebbing_cell.ome_Output_(1)`, only empty
`images/` and `tables/`) was left from an earlier attempt in the same session.
`analyse()` (single-movie and TrackMate) creates the output folders before the
dialog opens, so an attempt that doesn't reach Run leaves an empty, numbered
folder behind. This is minor (cosmetic only).

Still to do for #3: the cancel check (A.9) and interactive `Batch Analysis` (C).

Also found: the JDK in the gitignored `bin\local-env.cmd`
(`jdk-21.0.12.101-hotspot`) had been removed by a Temurin update, which broke
the `bin\` scripts. It now points to `jdk-21.0.13.9-hotspot`, as does
`AGENTS.md`.

Version bumped to `4.0.36`.

Lesson: when a method gains new duties (here `finishAnalysis()` in `4.0.6`),
check every entry point that should reach it, along with the state it relies
on. Subclasses that override `run()` without calling the parent skip the
parent's set-up.

---

## 2026-12-05 — Adapt to the `IAClassLibrary` `v2.5.0` `MultiThreadedProcess` contract

The bump from `IAClassLibrary` `v2.0.23` to `v2.5.0` (`d9e8f6a`) broke
compilation. `v2.5.0` changed two abstract methods of `MultiThreadedProcess`:

- `abstract duplicate()` became a concrete, deprecated `duplicate()` that calls
  a new `protected abstract copy()` and rewires downstream processes itself.
- `abstract setup(BioFormatsImg, Properties, String[])` became concrete and
  deprecated, replaced by `abstract setup(BioFormatsImg, ProcessParams)`.

`MultiThreadedOutputGenerator` and `MultiThreadedVisualisationGenerator` now
implement `copy()` (returning a fresh no-arg instance, as their old
`duplicate()` overrides did; those overrides were removed) and a no-op
`setup(BioFormatsImg, ProcessParams)`. The no-op legacy `setup(..., Properties,
String[])` overrides are kept so the deprecated base version, which would build
`ProcessParams` from a `null` `props`, is never reached. Nothing in ADAPT calls
these methods (the generators are built via their full constructors and started
with `run()`/`start()`), so behaviour is unchanged. `TrackerLibrary` `v4.0.8`
does not reference `MultiThreadedProcess`. 31/31 green.

Version bumped to `4.0.35`.

Same day: `DEVELOPMENT_PLAN.md` gained a "Release checklist (M13)" section
recording what remains before the first public release (CI, a Fiji/baseline
review of the `v2.5.0` bump, update site + B3a workflow, ReadTheDocs, tag), and
stale `v2.0.23` / 28-test references were updated. `RELEASE_NOTES.md` gained a
"Known issues" section (G7 log message — confirmed still present in `v2.5.0` —
and the 8-bit cytosol conversion).

**`v2.5.0` output review (same day).** The committed `blebbing_cell` baseline
could not be reproduced (the parameters and seed used to make it were never
recorded, and its run output is gitignored), so the bump was checked A/B
instead: the same macro (`run("Analyse Movie", ...)`), preset (the shipped
example with bleb detection and signal distribution on, plots off) and input
(`blebbing_cell`, Z/T swapped to Z=1, T=500) were run in Fiji on 4.0.32
(`v2.0.23`, built from `5aa00c5`) and 4.0.35 (`v2.5.0`).

- All 16 deterministic text outputs are byte-identical (`BASELINE_PASS`
  against a manifest computed from the 4.0.32 run).
- All 10 TIFF outputs are byte-identical; `labels.zip` has the same 20 ROI
  entries in the same order with the same CRCs (only zip timestamps differ).
- Neither log has errors. The G7 `threshold not set` message did not appear
  in either run.
- `bin\smoke-test-fiji.cmd`: `ALL_ADAPT_PLUGINS_LOADABLE`.

Conclusion: the `v2.0.23 → v2.5.0` bump does not change ADAPT's results.

**Bug found by the batch smoke test (pre-existing, not from the bump).**
`Batch Analysis` (macro and GUI) calls `analyse()`, which in batch mode returns
`runPipeline()` directly and never reaches `finishAnalysis()`. So batch runs
write **no `parameters.json`/`README.md` and none of the five
`TrajectoryAnalysis` tables** (`instantaneous_velocities`,
`mean_square_displacements`, `mean_velocities`, `run_lengths`,
`spider_plot_data`). The 10 files batch does write match the single-movie run
exactly. Introduced in `d3a93b1` (non-modal GUI, `4.0.6`), when the trajectory
analysis and manifest moved into `finishAnalysis()`. Fixed in `4.0.36` (see
the entry above).

Not covered: `Analyse TrackMate File` (it needs a file dialog, so it can't be
driven by a macro) and the interactive GUI path.

Lesson: run `mvnw verify` before committing a dependency bump, not after.
Record the exact preset and seed used to make an output baseline, and keep the
preset next to the manifest, or the baseline can't be reproduced later. Smoke
tests should cover every entry point: the batch gap went unnoticed for 30
versions because only single-movie output was baselined. javac
reports only the first missing abstract method per class, so read the new base
class rather than fixing errors one compile at a time.

---

## 2026-10-12 — inTRACKtive track export (Phase F1 / M9 Stage 1)

Added a data-only exporter so ADAPT's cell trajectories can be opened in
[inTRACKtive](https://github.com/royerlab/inTRACKtive) (the `cellpose →
TrackMate → ADAPT → inTRACKtive` chain's last hop):

- **`UltrackCsvWriter`** (in `output/`) writes `tracks.csv` at the output root in
  the Ultrack CSV shape (`track_id, t, z, y, x, parent_track_id`) that
  inTRACKtive consumes. One row per cell per frame; coordinates are the raw
  pixel centroids (Ultrack's voxel space), `z` is `0` (2D), and `parent_track_id`
  is `-1` (ADAPT tracks are independent and non-dividing, so there is no lineage
  forest).
- **Wired into `Analyse_Movie.runPipeline()`** right after
  `generateCellTrajectories()`, so both `Analyse Movie` and `Batch Analysis` (and
  the macro paths) emit it automatically.
- **Verified the format against the Ultrack sources** (not assumed):
  `TRACKS_HEADER = ("track_id", "t", "z", "y", "x")` with `z` optional, and
  `NO_PARENT = -1` (`ultrack/utils/constants.py`).
- **3 unit tests** (`UltrackCsvWriterTest`) cover the column mapping, pixel-unit
  per-frame rows, and `minLength` filtering. 31/31 green.

Version bumped to `4.0.32`.

Lesson: for an export feature, read the *consumer's* reader code before choosing
column names, ordering, coordinate space, and the "no parent" sentinel — Ultrack
accepts `z` as optional and uses `-1` for root tracks, and treating those as
guesses would have produced a file that silently misaligns in the browser.

## 2026-10-11 — Macro-callable + recordable entry points (Phase I1, Stage 1)

ADAPT was GUI-only; there was no way to drive the pipeline from an ImageJ macro.
Stage 1 adds the ImageJ-1.x macro path (Decision 6 — no SciJava rewrite):

- **Shared, GUI-free parameter applier.** `GUI.validateRanges()` moved to a
  reusable static `ParameterValidator.validate(UserVariables)`; added
  `ParameterProperties.fromUserVariables(UserVariables)` which mirrors the GUI's
  `PropertyExtractor` output (18 label-keyed text fields + 9 toggle fields,
  including `Detect Filopodia = !blebDetect`, and omitting `threshMethod`/
  `blebLenThresh`/`blebDurThresh`). The `PropertyExtractor` mapping was confirmed
  by reading the IAClassLibrary v2.0.23 sources jar.
- **Macro argument contract.** Headless runs load parameters from a `params.json`
  preset (`params=`), so the macro string carries only the entry arguments:
  `cytosol`/`signal`/`output` (single movie) or `cytodir`/`sigdir`/`output`
  (batch). `MacroArguments` parses the whitespace-separated `key=value` string
  (paths with spaces are a v1 limitation).
- **`run(arg)` macro branches.** `Analyse_Movie.runMacro()` and
  `Analyse_Batch.runBatchMacro()` skip the GUI/dialogs, load + validate the
  preset, extract channels (or list directories), and run the same pipeline
  headlessly.
- **Recording.** `Analyse_Movie.recordMacro()` emits
  `run("Analyse Movie", "params=... cytosol=... signal=... output=...")` via the
  ImageJ `Recorder` on a GUI Run, auto-saving a `params.json` beside the output
  directory when no preset was loaded.
- **`Macro.getOptions()` gotcha (found during the smoke test).** A `PlugIn`
  registered in `plugins.config` (no `("arg")` suffix) always receives an empty
  `arg`; the macro options string is held by `Macro.setOptions(...)` and must be
  read via `Macro.getOptions()`. Also, `Executer` records a generic empty
  `run("Analyse Movie")` on the menu click, so `run(arg)` suppresses it
  (`Recorder.setCommand(null)`) before the non-modal GUI returns; `recordMacro()`
  then emits the full command on Run.

Version bumped to `4.0.31`. 28/28 tests green (`MacroArgumentsTest`,
`ParameterPropertiesTest` added). The record-and-replay smoke test passed: a GUI
run was recorded and replayed as a two-line macro (`Test_Macro.ijm`) against
`test_data/`, producing the expected output (I1 step 7).

Lesson: a macro-callable path is most valuable when it reuses the existing
parameter file (`params.json`) rather than re-listing every parameter inline —
users tune in the GUI, save a preset, and the macro just references it.

Lesson: for an ImageJ 1.x `PlugIn`, macro options never arrive in `run(String arg)`
— `arg` is empty unless the `plugins.config` entry carries a `("arg")` suffix.
Read `Macro.getOptions()` instead, and remember `Executer` also records the bare
menu command, which must be suppressed for a clean single-command recording.

---

## 2026-10-11 — Signed Menger curvature restored locally; baseline regenerated

The upstream `CurveAnalyser.calcCurvature()` regression (unsigned `1/R` Menger
curvature replacing the original signed turning-angle) had silently broken
curvature-minima detection: no boundary point ever registered as negative, so the
curvature-extrema markers and bleb-anchor tracking degraded. Rather than change
`IAClassLibrary` (shared with other consumers), ADAPT now computes curvature
locally with a sign: `CurveMapAnalyser.calcSignedCurvature()` /
`signedMengerCurvature()` keep the `1/R` magnitude and multiply by the sign of
the cross product of the two boundary segments, matching the original sign
convention. Both `calcCurvature(...)` call sites (`Analyse_Movie`,
`RunnableOutputGenerator`) now use the local helper. Version bumped to `4.0.30`.

- **Consequence — `Min Curvature Threshold` unit change (degrees → `1/pixels`).**
  The default `0.0` ("any concavity") is unaffected; the `params.example.json`
  value of `2.0` was updated to `0.0`.
- **Output baseline regenerated.** The signed curvature only changed the bleb
  outputs (`tables/blebs.csv`, `images/cell_000/BlebsVersusTime.csv`) — 13 of 15
  baseline files stayed byte-identical — confirming the fix is isolated to bleb
  detection. `test_data/baselines/blebbing_cell.sha256` was recomputed and
  re-verified (`BASELINE_PASS`).
- **TrackMate smoke test done.** The "Analyse TrackMate File" command was run
  against `migrating_cell.ome.xml`; raw vs imported trajectories differ as
  expected, closing the previously-manual H2 gate for that command.

Lesson: a change that reinterprets an existing numeric parameter must update the
shipped example and the output baseline in the same pass, or the next run fails a
baseline check for reasons unrelated to the change.

---

## 2026-10-10 — TrackMate import runtime fixes (D1a step 6 follow-up)

Running "Analyse TrackMate File" against the migrating-cell fixture exposed
three defects that only surface once the imported cells reach the map/velocity
and visualisation stages (unit tests stopped at the track→`CellData` mapping).

- **Missing per-frame grey thresholds.** Imported `CellData` had no
  `greyThresholds`, so `Region.buildVelImage` hit an NPE on the second frame and
  killed `buildOutput` silently (the executor swallows worker exceptions). That
  left `smoothVelocities`/curve maps unset, which in turn made every
  visualisation worker fail, producing an empty velocity stack and the
  "ROI Manager: The list is empty" dialog. Fix: give imported cells a zeroed
  per-frame threshold array. The threshold only enters the velocity calculation
  as the *difference* between two neighbouring frames' thresholds (`t2 - t1`),
  so zeroing it is equivalent to assuming a stable background and reduces the
  velocity to the raw temporal intensity difference — no invented segmentation
  threshold needed (TrackMate/CellPose segmentation is irrelevant here; the
  threshold is ADAPT's own cytosol background estimate).
- **Physical-to-pixel unit conversion.** TrackMate stores spot positions,
  radii, and `SpotRoi` contours in physical units (microns), but
  `TrackMateImporter` rasterised them as pixel indices, so masks ended up tiny
  and displaced. Fix: read `pixelwidth`/`pixelheight` from the XML `<ImageData>`
  element and divide coordinates by it; the test now asserts the first spot
  lands at ~(257, 248) px rather than ~(54, 52).
- **Missing `startTime`.** `Analyse_TrackMate.run()` overrode the parent's
  `run()` without initialising `startTime`, so `finishAnalysis` NPE'd when
  logging the elapsed time. Fix: initialise it (and widen the field to
  `protected`).

Version bumped to `4.0.29`. 16/16 tests green; Fiji smoke test passes.

Lesson: the import unit test only validated structure, not the coordinates or
the fields that downstream stages consume. The first real run was what caught
these; a fixture-driven test that asserts a spot's pixel centre would have
caught the unit bug at the mapping stage.

---

## 2026-10-10 — TrackMate import wired into the pipeline (D1a steps 4-6)

Completed the import direction of the TrackMate bridge.

- **Skip segmentation (step 4):** added `Analyse_Movie.setImportedCells()`; when
  imported cells are present, `runPipeline()` bypasses `segmentCells()` and
  feeds the supplied `CellData` straight into `generateOutputs()`, setting
  `minLength` directly. Segmentation-only members that subclasses need
  (`checkDependencies`, `createOutputDirectories`, `finishAnalysis`, `props`)
  were widened to `protected`.
- **Plugin entry point (step 5):** new `Analyse_TrackMate` (`PlugIns` command
  "Analyse TrackMate File") prompts for the TrackMate XML, imports the active
  image's tracks, and runs the standard ADAPT GUI/pipeline.
- **Testing (step 6):** `TrackMateImporterTest` now imports the real
  `test_data/migrating_cell/migrating_cell.ome.xml` fixture and asserts the
  single 121-frame track maps to a 121-frame `CellData` with full-size masks.
  16/16 tests green. Version bumped to `4.0.28`.

Lesson: the real fixture immediately confirmed the model assumptions made in
step 3 (single track, 121 spots, `ROI_N_POINTS` inline contour, `SpotRoi`
offsets relative to the spot centre) — worth having a real session file as the
test fixture rather than hand-built XML.

---

## 2026-10-10 — TrackMate import mapping verified + tested (D1a step 3)

Finished the TrackMate→`CellData` mapping step. Verified the API usage in
`TrackMateImporter` against TrackMate 8 (`SpotRoi.x`/`y` are physical-unit
contour offsets relative to the spot centre; `TmXmlReader.getModel()`/
`isReadingOk()`/`getErrorMessage()`) and IAClassLibrary (`Region(ImageProcessor,
short[])`, `CellData.setEndFrame`/`setImageWidth`/`setImageHeight`). Made
`buildCell`/`buildRegion` package-private and added `TrackMateImporterTest` (2
tests: circle fallback centroid, per-spot frame mapping). 15/15 tests green.

No runtime behaviour change (test + visibility only), so no version bump.

---

## 2026-10-10 — Version decision: stay on `v4` (no major bump)

Resolved the version question in `DEVELOPMENT_PLAN.md` (Decision 7): the release
stays in the **`v4.x`** series. Nothing has been publicly released yet, so the
development-time breaking changes (output restructure, `params.json`,
single-hyperstack input) do not warrant a `v5`. Noted that keeping a
`-SNAPSHOT` during this redevelopment would have been cleaner, but the decision
is to ship `v4`.

---

## 2026-10-09 — Removed the stale `Main`/`initialise()` debug path (H4)

Closed out H4 entry-point hygiene: ADAPT is now loaded only via the two
`plugins.config` commands, with no standalone `main-class`.

- Deleted `Main.java` (a `main()` that called `Analyse_Movie.initialise()` then
  `run(null)` and `System.exit(0)`).
- Removed `Analyse_Movie.initialise()` (opened two images via `IJ.openImage()`
  and set `stacks` — stale once single-movie `analyse()` switched to the active
  hyperstack).
- Removed the `pom.xml` `main-class` property (the jar no longer carries a
  `Main-Class` manifest entry).

`mvn compile` green. Version bumped to `4.0.27`.

---

## 2026-10-09 — IAClassLibrary v2.0.23 (upstream fixes landed)

`IAClassLibrary` was bumped to `v2.0.23`, resolving the two issues handed off to
the `djpbarry/IAClassLibrary` repo:

- **`Region.findSeed()` NPE** — now guards against empty/degenerate masks.
- **`TrajectoryAnalysis` CamelCase tables** — renamed to snake_case
  (`instantaneous_velocities.csv`, `mean_square_displacements.csv`,
  `mean_velocities.csv`, `run_lengths.csv`, `spider_plot_data.csv`).

Note on the JitPack coordinate: the tag is `v2.0.23`, and this time the
`v`-prefixed Maven coordinate (`v2.0.23`) is the one that built successfully
(the bare `2.0.23` build failed on a transient JDK download error). ADAPT
therefore pins `v2.0.23` (reversing the previous `2.0.22` no-`v` pin).

Consequences for ADAPT:

- The `TrajectoryAnalysis` output filenames change, so the **H5 output baseline
  was regenerated** (`bin/compute-baseline.cmd`) and the docs' "all snake_case"
  claim is now fully true.
- Updated the version references in `AGENTS.md` and `DEVELOPMENT_PLAN.md`, and
  marked the two upstream items (Phase G6, the B2a note) as resolved.

Live Fiji run (`4.0.26`) against `test_data/` completed with no issues; the
regenerated baseline verifies (`BASELINE_PASS`, 15 files).

---

## 2026-10-09 — Dropped the 3D ImageJ Suite (`mcib3d-core`) dependency (4.0.25)

Acted on the earlier review note: `mcib3d-core` was only used by
IAClassLibrary's 3D path, which ADAPT never exercises, so it was never a real
runtime requirement. Removed it from `Analyse_Movie.REQUIRED_DEPENDENCIES`, so
`checkDependencies()` now verifies **MorphoLibJ only**. Updated the user-facing
dependency lists in `RELEASE_NOTES.md`, `docs/getting_started.md`, and
`docs/troubleshooting.md`, and marked the `B3a` update-site note as resolved.

---

## 2026-10-09 — TrackMate XML import planned (D1a, planning only)

Scoped the TrackMate interop feature for the next release: **import-only** —
parse a TrackMate session XML, map its tracks onto ADAPT `CellData`, and run the
existing protrusion/bleb analysis (no export, no migration stats). Added a
six-step execution plan to `DEVELOPMENT_PLAN.md` (D1a) covering the XML schema
investigation, the parsing-approach decision (JDOM2 vs `TmXmlReader`),
track→`CellData` mapping, a segmentation-skipping pipeline path, the new plugin
entry point, and testing. Planning only — no code changed.

---

## 2026-10-09 — ReadTheDocs scaffold (Phase C1/C2, no code)

Started the docs migration (GitHub wiki → ReadTheDocs):

- Scaffolded **Sphinx + MyST** under `docs/` (`conf.py`, `index.md`,
  `requirements.txt` with `sphinx`/`myst-parser`/`sphinx-rtd-theme`).
- Added **`.readthedocs.yaml`** so RTD builds automatically on push via its
  GitHub integration (no local/CI Sphinx build — maintainer preference).
- Wrote five pages: **Getting Started**, **User Guide**, **Concepts & Method**,
  **Troubleshooting**, **Developer Guide**.
- Moved the `content/*.png` screenshots to `docs/_static/` and referenced them
  from the docs; pointed `README.md` at `https://adapt.readthedocs.io/`.

Remaining: connect the repo to ReadTheDocs (one-time dashboard step) and convert
the GitHub wiki to a stub redirect.

---

## 2026-10-09 — Progress dialog sizing (4.0.24)

Enlarged the `ProgressMonitor` dialog so the status label ("Segmenting frame
NNN of 500") is no longer truncated, and gave the Cancel button a taller
preferred size. The label was the actual source of the earlier confusion — the
bar was correct, but the small window clipped the frame/total text.

---

## 2026-10-09 — Progress bar + input-window fixes (4.0.23)

Two follow-ups from the M5 step 8 live test:

- **Progress bar now reports a clean 0–100%.** `ProgressMonitor` now uses a
  fixed 0–100 range and paints the percentage string, so the bar no longer shows
  a mismatched fill (the earlier `setMaximum(total)` + raw-count `setValue`
  combination rendered the fill incorrectly).
- **The input image is restored after analysis.** `Analyse_Movie` now remembers
  the active hyperstack (`inputImage`) and re-shows it in `finishAnalysis()`
  (including the cancel path), so the external `RegionGrower.hideWindows()` side
  effect no longer leaves the user's image hidden after the run.

`mvn test` green (13/13).

---

## 2026-10-08 — IAClassLibrary bug noted for upstream fix (review note)

Flagged a `NullPointerException` in `IAClassLibrary`'s `Region.findSeed()` (the
`FloatProcessor` `fp` is null inside `ij.plugin.filter.EDM.toEDM` →
`ByteProcessor.setPixels`) that fires when a cell mask has no foreground pixels,
reached from `FluorescenceAnalyser.getFluorDists()` → `morphFilter()` →
`getOrderedBoundary()` → `getMaskOutline()` → `findSeed()`. ADAPT catches and
logs it (non-fatal), but the fix belongs in IAClassLibrary (guard
`findSeed`/`EDM.toEDM` against empty/degenerate masks). Recorded in
`DEVELOPMENT_PLAN.md` Phase G6. No code change — note only.

---

## 2026-10-08 — Cancellation & progress (M5 step 8, 4.0.22)

Closed out M5: the background analysis can now be cancelled.

- Added `net.calm.adapt.ui.ProgressMonitor` — a non-modal dialog with a progress
  bar and a Cancel button. UI mutations are marshalled onto the EDT; worker
  threads poll `isCancelled()` and call `step(...)` to advance the bar.
- `MultiThreadedOutputGenerator`, `MultiThreadedVisualisationGenerator`, and
  `segmentCells()` now create and show a `ProgressMonitor`; its Cancel button
  sets a shared `AtomicBoolean` (cooperative — no `shutdownNow()`, which
  interrupted workers mid-Swing-operation and threw `InterruptedException` from
  `ImagePlus.hide()`).
- The workers (`RunnableOutputGenerator`, `RunnableVisualisationGenerator`)
  check the flag at the start of `run()` and between major steps (skipping
  fluorescence/protrusion work when cancelled), and report completion via
  `monitor.step(...)`.
- `Analyse_Movie` propagates the flag (`cancelled`) from the generators and
  `runPipeline()`/`finishAnalysis()` abort (skipping trajectories,
  `TrajectoryAnalysis`, and metadata); `Analyse_Batch.runBatch()` breaks out of
  the file loop and reports "cancelled".

Follow-ups from the first live test (same step, before commit):

- Suppressed the per-frame `ParticleAnalyzer: threshold not set` message in
  `getMorphologyData()` by setting an explicit `setThreshold(0, 0, NO_LUT_UPDATE)`
  on the cell mask before `analyze()`.
- Added a segmentation progress dialog (per-frame) so progress appears from the
  start of the run, and fixed `ProgressMonitor.setTotal()` to size the bar
  immediately.

`mvn test` green (13/13).

---

## 2026-10-08 — Preview/channel-selection polish (4.0.20)

Three follow-ups to M5 step 6, from a live-test review:

- **Suppressed the spurious `ParticleAnalyzer: threshold not set` log** on
  Preview. `Analyse_Movie.detectSeedPoints()` now sets an explicit
  `binary.setThreshold(0, 0, NO_LUT_UPDATE)` before analysing, so the analyzer
  no longer falls into its "no threshold, assumed 0-0" branch (the cells are the
  black pixels after threshold+invert, so behaviour is unchanged).
- **Moved the cytosol/signal channel dropdowns to the top** of the dialog (a new
  `channelPanel` above the parameter tabs), since channel selection is the first
  thing a user sets.
- **Channel names from metadata.** The dropdowns now read the per-channel slice
  label (`ImageStack.getSliceLabel`) and fall back to "Channel N" when the label
  is missing/blank/numeric, or is an auto-generated hyperstack label (e.g.
  `c:1/2 t:1/500 title.tif`).

`mvn test` green (13/13).

---

## 2026-10-08 — Output review: TrajectoryAnalysis tables still CamelCase

Live test (`4.0.17`) confirmed the B2a output structure is correct (`README.md`,
`parameters.json`, `labels.zip`, `tables/`, `images/`; tidy snake_case tables with
`cell_id`/`bleb_id`). One inconsistency found: the five cell-migration tables
written by the external `net.calm.iaclasslibrary.Trajectory.TrajectoryAnalysis`
(`Instantaneous_Velocities.csv`, `Mean_Square_Displacements.csv`,
`Mean_Velocities.csv`, `Run_Lengths.csv`, `Spider_Plot_Data.csv`) still use
CamelCase and sit in `tables/` alongside ADAPT's snake_case tables. These need a
naming fix in **IAClassLibrary** (not TrackerLibrary) — flagged for the
maintainer.

---

## 2026-10-08 — M5 step 7: validation + parameter presets

Added UI validation and JSON parameter presets:

- `GUI.setVariables()` now validates numeric ranges with per-field error dialogs
  (`spatialRes`/`timeRes`/`cortexDepth`/`morphSizeMin` > 0; `erosion` ≥ 0;
  `minLength`/`visLineWidth`/`curveRange` ≥ 1; `sigRecoveryThresh` in [0,1];
  `filoSizeMin ≤ filoSizeMax`); the `NumberFormatException` message now points
  users at the parameter fields.
- Added **Save Preset** / **Load Preset** buttons to the bottom bar. Save
  serialises `UV` to `params.json` (`Analyse_Batch.writeParams()`); Load reads it
  back (`Analyse_Batch.readParams()`) and refreshes the GUI via a new
  `GUI.populateFields()`.
- Reconciled the `params.json` schema: added the three GUI-only fields
  (`visLineWidth`, `displayPlots`, `filoSizeMin`) as optional (read with a
  `root.has(...)` guard, always written), and updated `params.example.json`.
  `blebLenThresh`/`blebDurThresh` are kept (real UV params, not shown in the GUI).

`mvn clean test` green (13/13). Version bumped to `4.0.18`.

---

## 2026-10-08 — mcib3d (3D ImageJ Suite) likely not required (review note)

Investigation of `IAClassLibrary`'s source shows `mcib3d-core` (the 3D ImageJ
Suite) is used **only by its 3D path** (`Cell3D`/`CellRegion3D`/`Nucleus3D`/
`Cytoplasm3D`/`Spot3D`, the 3D `MultiThreadedWatershed`, `RiemannianDistanceTransform`,
`MultiThreadedSobelFilter`, and the deprecated `Region3D`). The 2D segmentation
path ADAPT actually uses (`RegionGrower`, `Region`, `CellData`) depends on
**MorphoLibJ** but *not* mcib3d; ADAPT's own source never imports mcib3d (only
`checkDependencies()` references `mcib3d.image3d.ImageInt`).

So the `checkDependencies()` mcib3d check and the B3a "3D ImageJ Suite = hard
requirement" note are likely **over-inclusive**. To confirm empirically: remove
`mcib3d-core` from the runtime and run ADAPT — if no `NoClassDefFoundError`,
drop the requirement. Not acted on yet — note only.

---

## 2026-10-08 — Removed redundant preview canvases + slider (M5 step 5)

Closed out the last of the embedded-preview UI: the two `ImageCanvas`es
(`cytoCanvas`/`sigCanvas`), their backing `ImagePlus`/`ImageProcessor` copies
(`cytoImp`/`sigImp`, `cytoProc`/`sigProc`), the frame `JScrollBar` + readout
`JTextField`, the `Cyto Channel`/`Sig Channel` labels, and the now-empty `jPanel3`
are gone. The Preview button now sits below the parameter tabs, and
`generatePreview()` infers the frame from `hyperstack.getFrame()` (frame 1 for
batch — no open source window to infer from). Also removed the now-unused
`checkImageDimensions()`, `getFrameCount()`, `previewScrollBarAdjustmentValueChanged()`,
and `MAX_DIM`, plus the `ImageCanvas`/`ByteProcessor`/`ColorProcessor`/
`ImageProcessor`/`TypeConverter`/`DefaultBoundedRangeModel` imports.

`mvn clean test` green (13/13). Version bumped to `4.0.17`.

---

## 2026-10-07 — M5 step 6 live-confirmed in Fiji

Built and installed `adapt-4.0.16.jar` (plus the two sibling libraries) into the
local Fiji and re-ran the headless smoke test (`ALL_ADAPT_PLUGINS_LOADABLE`).
Live test confirmed the preview overlay now renders on the active hyperstack when
Preview is clicked, closing out M5 step 6 (single-hyperstack input + in-GUI
channel selection). No code changed — confirmation only.

Also synced the docs in the same pass: `AGENTS.md` now reflects the
single-hyperstack input model (and flags the stale `Main`/`initialise()` debug
path); `DEVELOPMENT_PLAN.md`'s "B1. Rework the GUI" list now enumerates the
eight M5 steps (preview-canvas cleanup and single-hyperstack input added); the
`4.0.15`/`4.0.16` preview fixes are now logged separately; and `B3a` records the
MorphoLibJ / 3D ImageJ Suite runtime dependencies the update site must declare.

---

## 2026-10-07 — Fixed ROI position mapping in the preview overlay (4.0.16)

After restoring the 8-bit conversion, the overlay ROIs were still drawn on the
wrong slice: they were remapped with `Roi.setPosition(int)` (linear `position`),
but ImageJ keeps `Roi`'s linear `position` and its `(channel, slice, frame)` as
mutually exclusive representations — a hyperstack ROI must use the 3-arg form.
`GUI.generatePreviewComplete()` now calls `r.setPosition(cyto, 1, frame)` per ROI
so the overlay draws on the selected channel + frame.

Version bumped to `4.0.16`.

---

## 2026-10-07 — Restored 8-bit conversion on the preview path (4.0.15)

The overlay-based preview stopped rendering after the single-hyperstack change:
`generatePreview()` segmented the raw (16-bit) cytosol channel, but
`RegionGrower.initialiseROIs()` assumes 8-bit (it scales internally then applies
a bit-depth-mismatched threshold), so no cells were detected and the overlay was
empty. Restored the 8-bit conversion at the top of
`Analyse_Movie.generatePreview()` (mirroring `runPipeline()`).

Version bumped to `4.0.15`.

---

## 2026-10-07 — Missing-dependency pre-execution check

Added a `checkDependencies()` guard at the top of `Analyse_Movie.analyse()` so a
missing runtime library fails fast with a clear message instead of a cryptic
`NoClassDefFoundError` deep in a worker thread (the preview path hit
`inra.ijpb...FloodFillComponentsLabeling`). It verifies the two third-party
update-site libraries the segmentation pipeline needs:

- MorphoLibJ — `inra.ijpb.binary.conncomp.FloodFillComponentsLabeling` (IJPB-plugins)
- 3D ImageJ Suite — `mcib3d.image3d.ImageInt` (mcib3d-core)

Runs before the hyperstack dimension check. Version bumped to `4.0.14`.

---

## 2026-10-07 — Preview-panel cleanup planned (M5 step 5, planning only)

Recorded the next M5 step in `DEVELOPMENT_PLAN.md`: the embedded
`cytoCanvas`/`sigCanvas` (and their `cytoImp`/`sigImp` stack copies + channel
labels) are now redundant because the preview renders as an overlay on the
original `ImagePlus`es. The step removes them, moves the Preview button below
the parameter tabs, and drops the frame slider/readout — the preview frame will
be inferred from the active source window's current slice instead of a separate
slider. Batch preview remains a regression (no open source window to infer the
frame from). Planning only — no code changed.

---

## 2026-10-07 — Single-hyperstack input implemented (M5 step 6)

Single-movie input is now a single multi-channel timelapse hyperstack (Z=1,
T>1), matching the TrackMate convention:

- `Analyse_Movie.analyse()` no longer calls `GenUtils.specifyInputs()`; it reads
  the active window (`WindowManager.getCurrentImage()`) and rejects anything
  that is not a hyperstack with a single z-slice and multiple frames.
- `Analyse_Movie.extractChannel(ImagePlus, int)` extracts one channel across all
  frames as a 2D+time `ImageStack`.
- `GUI` gained two channel dropdowns (cytosol/signal; signal may equal cytosol)
  in the bottom bar; `getSelectedStacks()` returns the extracted stacks, used by
  both the preview and the Run callback.
- The 8-bit conversion and pre-flight checks (greyscale warning, T>1) moved into
  `runPipeline()` so they apply after channel extraction; batch keeps its
  directory flow and is unchanged.

`mvn clean verify` green (13/13). Version bumped to `4.0.13`.

Note: the debug-only `Main`/`Analyse_Movie.initialise()` path (two-dialog input)
is now stale — it still sets `stacks` via `IJ.openImage()`, which `analyse()`
ignores in single-movie mode. Left for the H4 dead-code sweep.

---

## 2026-10-07 — Single-hyperstack input + in-GUI channel selection (M5 step 6, planning only)

Recorded in `DEVELOPMENT_PLAN.md`: assume the active image window is a
multi-channel timelapse hyperstack and use that single window as the input
(TrackMate convention), replacing the two-window `GenUtils.specifyInputs()`
flow. `GUI` will gain cytosol/signal channel dropdowns over the hyperstack's
channels (signal may equal cytosol), and `analyse()` will extract the selected
channel as a 2D+time stack, with ROI seeds from the active image. Pre-execution
checks: active image is a hyperstack with Z=1 and T>1. Single-movie mode only;
batch keeps its directory flow. Planning only — no code changed.

---

## 2026-10-06 — `RELEASE_NOTES.md` created (planning only)

Added `RELEASE_NOTES.md` as the user-facing changelog (what changed / what
affects behaviour), distinct from this developer log. It will be updated
incrementally and finalised when the next public release is announced on
LinkedIn/Bluesky and GitHub.

---

## 2026-10-06 — maintenance convention now includes `RELEASE_NOTES.md` (planning only)

Updated `DEVELOPMENT_PLAN.md` so its maintenance convention requires keeping
`RELEASE_NOTES.md` up to date alongside `REVISION_LOG.md`. The three files now
form a single source of truth: the plan tracks what is done/next, the revision
log records the engineering narrative, and the release notes capture the
user-facing changelog.

---

## 2026-10-06 — GUI tooltips (M5 step 4)

Parameters were already grouped into the Simple/Advanced/Protrusion Analysis
tabs, so step 4 added per-parameter tooltips via a new `GUI.setToolTips()`
method (called after `initComponents()`). No layout/visual change, so the
`content/UI_*.PNG` screenshots remain valid. `mvn test` green (13/13); version
bumped to `4.0.12`.

---

## 2026-10-06 — Hand-managed GUI layout (M5 step 3)

Dropped the NetBeans form coupling:

- Deleted `GUI.form`.
- Stripped the generated-code markers from `GUI.java` (`@SuppressWarnings`, the
  "do not modify" warning, the editor-fold, and all `//GEN-*` markers on
  `initComponents()`, the variables block, and the event handlers).

The layout is now a hand-managed `GridBagLayout` in `GUI.java` (single source of
truth), with no runtime/visual change. `mvn test` green (13/13); version bumped
to `4.0.11`.

---

## 2026-10-05 — Curvature extrema detection bug recorded (planning only)

Diagnosed why the yellow curvature-extrema markers disappeared from the preview:
`CurveMapAnalyser.isLocalCurvatureExtreme(minima=true)` requires negative
curvature (`C0 < -threshold`), but the library's `CurveAnalyser.calcCurvature()`
returns unsigned Menger curvature (`1/R`, always ≥ 0), so no extrema are ever
flagged. Recorded in `DEVELOPMENT_PLAN.md` as a known bug with two fix options
(signed curvature in the library, or rework the extrema threshold logic). Bleb
detection is unaffected (velocity-based). Planning only — no code changed.

---

## 2026-10-05 — Overlay-based segmentation preview (M5 step 2)

Replaced the embedded preview with non-destructive overlays:

- `Analyse_Movie.generatePreview()` now builds a per-slice `Overlay`
  (red boundary `PolygonRoi`, blue centre `OvalRoi`, green cortex band, yellow
  bleb markers) instead of drawing into pixel data; `getPreviewImages()` became
  `getPreviewOverlay()`.
- `GUI` now takes the original `ImagePlus`es and, on preview completion, applies
  the overlay via `setOverlay()`/`updateAndDraw()`, so the input `ImageStack`s
  stay untouched and the source `ImageWindow`s remain interactive.
- Batch preview is a temporary regression (no open windows); it will be restored
  when the layout is rewritten in M5 step 3/4.

`mvn test` green (13/13); version bumped to `4.0.10` (preview now auto-detects
seed points itself via a new `detectSeedPoints()` helper, avoiding the external
`RegionGrower.hideWindows()` side effect that was hiding the source windows; the
original `ImagePlus` is navigated to the preview slice via `setSlice()`, and the
toggle button became a single-click "Preview" button).

---

## 2026-10-05 — Non-modal GUI + run lifecycle (M5 step 1)

Started the M5 GUI rework:

- `GUI` is now non-modal and exposes `setOnRun(Runnable)`, invoked by the Run
  button after `setVariables()` succeeds (the dialog disposes and the callback
  starts the analysis on a background thread).
- `Analyse_Movie.analyse()` was split: setup + (non-modal GUI + callback) for the
  interactive path, and `runPipeline()` for the batch/protrusion paths. The
  single-movie finalisation (`TrajectoryAnalysis` + `parameters.json`/`README.md`)
  moved into `finishAnalysis()`.
- `Analyse_Batch` now shows the GUI once and runs its file loop from the callback
  (`runBatch()`), preserving the existing per-file synchronous `analyse()` path.

`mvn test` green (13/13); version bumped to `4.0.6`. The overlay-based preview is
the next M5 step.

---

## 2026-10-05 — M5 GUI rework broken into an ordered plan (planning only)

Recorded a six-step M5 execution plan in `DEVELOPMENT_PLAN.md` (under "B1
execution plan (M5)"): non-modal dialog + run lifecycle → overlay-based preview →
hand-managed layout → collapsible sections + tooltips → validation/presets →
cancellation/progress. Ordering is dependency-driven (non-modal first, overlay
second, layout before sections/presets). Planning only — no code changed.

---

## 2026-10-05 — H5 output baseline established (M4 step 9)

Added a minimal quantitative output-baseline gate and closed out M4:

- `bin/BaselineTool.java` + `bin/compute-baseline.cmd` + `bin/verify-baseline.cmd`
  hash the deterministic text outputs (UTF-8 CSVs + `parameters.json`) by SHA-256
  and compare against a committed manifest.
- Generated `test_data/baselines/blebbing_cell.sha256` (15 files) from the
  verified `Adapt_v4.0.3` output; `verify-baseline` reports `BASELINE_PASS`.
- Regenerated `content/Output_Folder_Structure.PNG` with a version-agnostic root.

Binary outputs (multi-page TIFF/PNG) and `labels.zip` remain out of the v1
baseline (they need pixel-payload / sorted-ROI normalisation, not raw hashes).
All nine M4 steps are now complete; version bumped to `4.0.5`.

---

## 2026-10-05 — Concurrency normalised (M4 step 8 / A4.4)

Documented the two coexisting concurrency patterns and their distinct jobs in
`AGENTS.md`, and cleaned up the misleading `NotificationThread` Javadoc:

- `NotificationThread` (in-repo) is a single-background-thread observer/callback
  wrapper used only for the GUI preview path (`new Thread(previewAnalyser)`).
- `MultiThreadedProcess`/`RunnableProcess` (external) is the executor-pool
  pattern used by `MultiThreadedOutputGenerator` (one task per cell) and
  `MultiThreadedVisualisationGenerator` (one task per frame), finishing via
  `terminate(msg)`.

Consolidation was decided against — a single-thread preview callback and a
parallel executor pool serve different needs. `mvn test` green (13/13); version
bumped to `4.0.4`.

---

## 2026-10-05 — Removed static `GUI.UV` (M4 step 7 / A4.3)

Eliminated the shared `UserVariables` singleton on `GUI`:

- `GUI.UV` is now a per-instance `final UserVariables` field (was `static final`).
- `GUI.getUv()` is now an instance method returning that field.
- `Analyse_Movie` and `Analyse_Batch` now read `gui.getUv()` on their local
  `GUI` instance instead of `GUI.getUv()`.

This removes cross-session stale/shared state (each dialog now starts from fresh
`UserVariables` defaults). `mvn test` green (13/13); version bumped to `4.0.3`.

---

## 2026-10-05 — GUI preview redesign planned (overlay-based, deferred to M5)

Recorded in `DEVELOPMENT_PLAN.md` (Phase B1): rework ADAPT's preview model so the
input images stay in their original `ImageWindow` containers and segmentation
previews are rendered as ImageJ `Overlay`s / `RoiManager` ROIs instead of being
embedded into the pixel data. This matches TrackMate and GIANI, is non-destructive
and live, and will be paired with M4 step 7 (static `GUI.UV` removal) and step 8
(concurrency normalisation) so the GUI is restructured once. Planning only — no
code changed.

---

## 2026-10-05 — Deterministic `labels.zip` + step-6 completion (M4 step 6 / B2a)

Made the `labels.zip` ROI order deterministic and closed out the step-6 output
restructure:

- `RunnableVisualisationGenerator` now writes its `TextRoi` labels into a
  per-frame `List<Roi>` slot instead of appending to a shared `Overlay`, removing
  a cross-thread race; `MultiThreadedVisualisationGenerator` assembles the
  `Overlay` in frame/cell order after `terminate()`.
- Two back-to-back Fiji runs produced identical `labels.zip` entry order and
  identical `.roi` file contents (the zip bytes differ only in embedded
  timestamps).
- Regenerated `content/Output_Folder_Structure.PNG` to show the new `tables/` +
  `images/` tree.

Step 6 (B2a tidy output restructure) is now complete. Remaining M4 steps: remove
static `GUI.UV` (7), normalise concurrency (8), regenerate H5 baseline + docs (9).

---

## 2026-10-05 — Version bump convention enforced (`4.0.1` → `4.0.2`)

Following the sibling convention, `pom.xml` `<version>` is now bumped on every
change (plain `X.Y.Z`, no `-SNAPSHOT`). Bumped `4.0.1` → `4.0.2` to cover the
step-6 output restructure (manifest, merged tables, multi-page TIFF stacks,
deterministic `labels.zip`) and the dependency re-pin. This convention is now
stated explicitly in `AGENTS.md`.

---

## 2026-10-05 — Dependency pins bumped (IAClassLibrary `2.0.22`, TrackerLibrary `v4.0.8`)

The sibling libraries were modernised again and their latest release tags
re-pointed ADAPT. `mvn clean test` (13/13) confirms the APIs are unchanged for
ADAPT's use.

- `IAClassLibrary` `v2.0.1` → `2.0.22`
- `TrackerLibrary` `v4.0.2` → `v4.0.8`

JitPack quirk: for `IAClassLibrary` the `v`-prefixed coordinate (`v2.0.22`)
still reports a cached build error on JitPack, while the tag-without-`v`
coordinate (`2.0.22`) builds cleanly. ADAPT therefore pins `2.0.22` (no `v`)
for `IAClassLibrary` but `v4.0.8` for `TrackerLibrary`. `install-to-fiji.cmd`
now ships `IAClassLibrary-2.0.22.jar` and `TrackerLibrary-v4.0.8.jar`.

---

## 2026-10-05 — Multi-page TIFF visualisation stacks (M4 step 6 / B2a)

Replaced the per-frame `NNN.tiff` visualisation output with single multi-page
stacks:

- `RunnableVisualisationGenerator` now renders each frame into shared
  `FloatProcessor[]` slots instead of writing `NNN.tiff`.
- `MultiThreadedVisualisationGenerator` assembles those frames after
  `terminate()` and writes `images/velocity_visualisation.tif` +
  `images/curvature_visualisation.tif` via `BioFormatsImageWriter.saveStack`.
- `labels.zip` moved to the output root (was `Visualisations_Output/labels.zip`),
  and the unconditional `Visualisations_Output` directory is gone (it is now
  created only on the segmentation-visualisation path).

Fiji re-run confirmed the two `.tif` stacks under `images/`, `labels.zip` at the
root, and no `Visualisations_Output` tree. ROI order in `labels.zip` remains
non-deterministic and is the next step-6 item.

---

## 2026-10-03 — Version aligned with sibling convention (dropped `-SNAPSHOT`)

`IAClassLibrary`'s `development` branch uses a plain `<version>X.Y.Z</version>`
(no `-SNAPSHOT`) and tags releases as `v@{project.version}`. ADAPT's `pom.xml`
was still `4.0.0-SNAPSHOT`, so it now follows the same convention:

- `<version>4.0.1</version>` (bumped from `4.0.0-SNAPSHOT`; dropped the suffix).
- Added `maven-release-plugin` with
  `<tagNameFormat>v@{project.version}</tagNameFormat>` so future releases tag as
  `v4.0.0`, `v4.0.1`, …

The `v4.0.0` tag is still only created once the modernisation work lands.

---

## 2026-10-03 — Output restructure started (M4 step 6 / B2a)

First slice of the breaking output restructure:

- **ASCII column names:** converted the output CSV headings to lowercase
  snake_case ASCII — `StaticVariables` (`time_s`, `zeroed_time_s`, `v_um_s`,
  `total_signal_au`, `length_um`, `mean_signal`, `normalised_length`), the
  trajectory headings (`frame,time_s,cell_id,x_um,y_um`), and the velocity
  headings (`frame,%_protruding,%_retracting,mean_protrusion_velocity_um_min,
  mean_retraction_velocity_um_min`). GUI labels (with `µ`) are untouched.
- **Directory restructure (partial):** `Population_Data` → `tables`,
  `Individual_Cell_Data` → `images`, and per-cell dirs `0` → `cell_000`
  (zero-padded). The `Visualisations` dir and multi-page stacks are not yet done.
  (`openResultsDirectory` initially appended `_Output` to these child dirs; that
  was dropped by switching to `createDirectory` so the names are clean
  `tables/`, `images/cell_000/`.)

`mvn test` green (12/12). Remaining for step 6: multi-page TIFF stacks and
deterministic `labels.zip`.

---

## 2026-10-03 — `parameters.json` + `README.md` manifest (M4 step 6 / B2a)

Replaced the external `PropertyWriter` (which wrote a `properties.xml`) with a
new `net.calm.adapt.output.ParameterWriter`:

- `saveParameters(Properties, File)` converts the GUI `Properties` to a sorted
  `TreeMap`, then writes a pretty-printed UTF-8 `parameters.json` with Jackson
  (`ObjectMapper` + `SerializationFeature.INDENT_OUTPUT`).
- `saveReadme(File, String)` writes a short `README.md` describing the
  `parameters.json` / `tables/` / `images/` / `labels.zip` layout and noting the
  snake_case ASCII column names.

`Analyse_Movie.run()` now calls both methods instead of
`PropertyWriter.saveProperties(...)`; the now-unused `PropertyWriter` import was
removed. Keys are the GUI labels (so `parameters.json` contains e.g. `"Spatial
Resolution (µm/pixel)"`); no timestamp fields are captured. `mvn test` green
(12/12), and a Fiji re-run produced `parameters.json` + `README.md` with no
`properties.xml` at the output root.

---

## 2026-10-03 — `cell_id`/`bleb_id` columns + merged tidy tables (M4 step 6 / B2a)

Added a `net.calm.adapt.output.CellTableAccumulator` that the parallel
`RunnableOutputGenerator` tasks feed with their per-cell rows, then a single
post-`terminate()` write merges them into tidy long-format tables:

- `tables/velocity.csv` — `cell_id,frame,%_protruding,%_retracting,mean_protrusion_velocity_um_min,mean_retraction_velocity_um_min`.
- `tables/boundary.csv` — `cell_id,frame,x,y`.
- `tables/blebs.csv` — `cell_id,bleb_id,time_s,v_um_s,total_signal_au,mean_signal,length_um,normalised_length`.

This replaces the per-cell `VelocityAnalysis.csv`, `cell_boundary.csv`, and
`Bleb_Data_Files/bleb_data_N.csv`. The already-merged population tables were
renamed to snake_case (`Trajectories.csv` → `trajectories.csv`, `Morphology.csv`
→ `morphology.csv`, `Fluorescence.csv` → `fluorescence.csv`) and their cell-id
headings normalised (`Cell_ID`/`Cell ID` → `cell_id`). Added a
`CellTableAccumulatorTest` unit test (13/13 green), and a Fiji re-run confirmed
the new `tables/*.csv` files and the removal of the old per-cell CSVs.

---

## 2026-10-03 — Decomposed `RunnableOutputGenerator.buildOutput()` (M4 step 5 / A4.1)

Extracted the image/boundary writing from `buildOutput()` into a single-
responsibility `saveCellMapImages(sigMap, greyVelMap, greyCurvMap, greySigMap,
boundaryPoints)` method. `buildOutput()` now reads: curve-map setup →
`buildCurveMap` → vel/sig map building → smoothing/grey-map generation →
`generateMaps` → `saveCellMapImages`. No behaviour change (the `sigStack != null`
guard became the equivalent `sigMap != null`). `mvn test` green (12/12).

This isolates the writer ahead of the B2a output restructure (step 6). The
duplicate `Analyse_Movie.buildOutput()` (preview path) is deliberately left for
step 6, when both writers will be updated together.

---

## 2026-10-03 — Fixed output anomalies (M4 step 4 / B2a)

Unified all CSV writers on **UTF-8** and removed two `bleb_data_*.csv` defects:

- Added `net.calm.adapt.output.CsvWriter`, a UTF-8 replacement for the external
  `DataWriter` (which hardcodes `GenVariables.ISO` = ISO-8859-1, so `µ` came out
  as Latin-1 `0xB5`). Swapped the four `DataWriter.saveValues`/`saveResultsTable`
  call sites (Morphology, Trajectories, Fluorescence, cell_boundary) to it.
- Switched the remaining `new PrintWriter(new FileOutputStream(...))` sites
  (VelocityAnalysis, FilopodiaVersusTime, cell_boundary_points) to an explicit
  UTF-8 `OutputStreamWriter`.
- Removed the spurious first line (`directory + "_" + count`) written before the
  `bleb_data_*.csv` header, and fixed the header to drop the trailing comma
  (now `String.join(",", headings)`). Fixed a latent trailing-space in the
  `cell_boundary.csv` filename.
- **Decision:** blank `Skew`/`Kurt` in `Morphology.csv` are left as ImageJ's
  "undefined" (`" "`, NaN → space); pandas treats this as missing, so no change.

`mvn clean test` green (12/12). The Fiji interactive re-run (eyeball the CSVs) is
the remaining gate.

---

## 2026-10-03 — Decomposed `Analyse_Movie.analyse()` (M4 step 3 / A4.1)

Split the ~225-line `analyse()` into three single-responsibility private methods
so the pipeline reads as a sequence instead of a wall of code, with no behaviour
change:

- `createOutputDirectories(cytoImp, imageName)` — derives the parent/cells/
  population/visualisation directories.
- `segmentCells(cytoStack, width, height, cytoSize)` — the full per-frame
  segmentation loop, region→cell assignment, and grey-threshold wiring.
- `generateOutputs()` — the morphology/velocity/signal output-vs-simple-visual
  dispatch.

`analyse()` now reads: prepare inputs → create dirs → convert to 8-bit → show GUI
→ segment → filter → generate outputs → morphology → trajectories. `mvn clean
verify` passes with 12/12 tests green.

Lesson: the extracted blocks were already cohesive (they operated on a narrow set
of fields) — the obstacle to extraction was that they *mutated* shared fields
(`cellData`, `roi`, `minLength`, the `*Dir` fields). Extracting them as `private`
methods that mutate those fields kept the diff mechanical and behaviour-neutral,
which is the right first move before the larger A4.3 context-object refactor.

---

## 2026-10-03 — `readParams()` CSV → JSON (M4 step 2 / Decision 5)

Replaced the positional `Scanner` + `br.readLine()` CSV parser in
`Analyse_Batch.readParams()` with a versioned JSON parser. Jackson
(`jackson-databind` 2.19.2, previously only transitive) is now an explicit
dependency. The parser validates the top-level object, rejects any `version`
other than `1`, and reads every field through typed `reqBool`/`reqInt`/
`reqDouble`/`reqText` helpers so missing/ill-typed fields fail loudly instead of
silently mis-parsing.

`src/main/resources/params.example.json` (canonical example) and
`src/main/resources/params.example.md` (CSV→JSON migration note) are shipped so
existing `params.csv` users can migrate. Added 5 unit tests
(`Analyse_BatchReadParamsTest`): applies-all-fields, rejects unsupported/missing
version, rejects missing field, rejects non-object. `mvn clean verify` green —
12/12 tests.

Lesson: the old parser's silent positional coupling (3 header lines skipped, then
26 ordered `Scanner` reads) meant a single added/removed line broke every
subsequent field with only a generic `Exception` to show for it. Versioned,
named-key JSON makes the failure mode explicit.

---

## 2026-10-03 — Fiji harness fixes (M11 follow-up)

Two `bin/` scripts had gone stale/buggy against the post-rename plugin:

- `smoke-test-fiji.cmd` still checked the old mixed-case classes
  (`net.calm.adapt.Adapt.*`); updated to `net.calm.adapt.adapt.*` so the
  headless load-check matches the lowercase package names from M4 step 1.
- `install-to-fiji.cmd` copied `target/adapt-*-tests.jar` into Fiji `plugins/`
  (its filter only excluded `sources`/`javadoc`). Added `tests` to the filter so
  the JUnit test jar never ships to a live Fiji.

`install-to-fiji.cmd && smoke-test-fiji.cmd` now installs exactly the plugin +
the two sibling libraries and reports `ALL_ADAPT_PLUGINS_LOADABLE`.

---

## 2026-10-03 — Package rename to lowercase (M4 step 1 / Decision 4)

Renamed the three mixed-case packages `Adapt`→`adapt`, `Output`→`output`,
`Visualisation`→`visualisation` (`ui` unchanged). Updated every `package`
declaration and import, `plugins.config` FQNs, and `pom.xml` `main-class` (the
GitHub repo URLs were left untouched). Directories were renamed via a two-step
`git mv` (case-insensitive filesystem). `mvn clean verify` passes: 17 main + 2
test sources, 7/7 tests green under `net.calm.adapt.adapt`.

Used `pixi` for Python to do the bulk string replacement (no `sed`/`perl` in the
shell); the disposable project lived under `target/` (gitignored).

---

## 2026-10-02 — M4 + B2a broken into an ordered work breakdown

Recorded a 9-step dependency-ordered sequence in `DEVELOPMENT_PLAN.md` to split
the coupled M4 refactor and B2a output restructure into independently
committable steps: package rename → JSON params → decompose `analyse()` → fix
output anomalies → decompose `buildOutput()` → tidy output restructure → remove
static `GUI.UV` → normalise concurrency → regenerate baseline + docs.

Planning only — no code changed.

---

## 2026-10-02 — M2: JUnit 5 test harness landed (first unit tests)

Added JUnit 5 (`junit-jupiter-api` + `engine`, version managed by `pom-scijava`;
the parent already wires `maven-surefire-plugin` + JUnit Platform + JaCoCo) and
wrote the first 7 unit tests against the pure-logic parts of two classes:

- `CurveMapAnalyser.calcScaledCurveRange()` and `isLocalCurvatureExtreme()` —
  the curvature-extrema detection logic. `isLocalCurvatureExtreme` was changed
  from `private` to package-private so it can be tested directly.
- `FluorescenceDistAnalyser.calcGlcmStats()` — the GLCM contrast/energy/
  homogeneity computation, extracted to a `static` helper taking the GLCM matrix
  (the instance method now delegates to it).

`mvn verify` passes with 7/7 tests green. The golden-file output test (A3.3) is
deliberately deferred: it needs the headless Fiji pipeline and is best done after
the B2a output-structure simplification and the H5 baseline land.

---

## 2026-10-02 — Test data moved to Git LFS

Replaced the single committed `test_data/ADAPT_Test_Data.zip` (~91 MB) with the
two extracted input stacks, committed via **Git LFS**:

- `test_data/migrating_cell/migrating_cell.ome.tiff` (~107 MB — over GitHub's
  100 MB regular-file limit, so LFS was mandatory)
- `test_data/blebbing_cell/blebbing_cell.ome.tiff` (~75 MB)

`.gitattributes` now LFS-tracks image/binary formats (`*.tiff`, `*.tif`, `*.jpg`,
`*.jpeg`, `*.png`, `*.zip`); `.gitignore` excludes the regenerable
`test_data/**/Adapt_*/` output trees (the H5 golden baseline will be committed
separately after the B2a output-structure simplification lands). The old zip
remains in git history until a `git filter-repo`/BFG sweep.

---

## 2026-10-02 — Live Fiji run succeeded; test-data output reviewed

The plugin now runs end-to-end in the local Fiji against `test_data/` (both
`migrating_cell` and `blebbing_cell`). Two things came out of this.

**Dependency story (update sites).** The `NoClassDefFoundError:
inra.ijpb…FloodFillComponentsLabeling` is **MorphoLibJ**, which ships on the
**IJPB-plugins** update site, not base Fiji. ADAPT's canonical install needs
CALM (plugin + siblings + `commons-csv`) + IJPB-plugins (MorphoLibJ) + 3D ImageJ
Suite (`mcib3d-core`). The modernised `IAClassLibrary v2.0.1` also pulls
`imagescience` and `combinatoricslib` as `compile` deps, but these are transitive
and not exercised at runtime, so they can be left uninstalled. The old wiki
Installation page omits ImageScience — now moot.

**Output anomalies (logged, not yet fixed).** Reviewing the CSVs found:

- **Encoding inconsistency:** `Trajectories.csv` writes `µ` as Latin-1 (`0xB5`)
  while `VelocityAnalysis.csv` / `bleb_data_*.csv` write it as UTF-8. Likely a
  platform-default `FileWriter` charset; breaks cross-platform byte-identical
  baselines and confuses UTF-8-expecting Python tooling.
- **`bleb_data_*.csv` spurious first line:** a filesystem path
  (`…\test_data\blebbing_cell_0`) precedes the real header, so strict CSV parsers
  read the header off by one.
- **`bleb_data_*.csv` trailing comma:** 7 header fields vs 6 data columns.
- **`Morphology.csv` blank `Skew`/`Kurt`** (`" "`) on flat/binary regions —
  ImageJ "undefined", expected but schema-relevant.

These feed the output-structure simplification under Phase B2 and the golden-file
normalisation under Phase A3/H5.

---

## 2026-10-02 — Hardened `install-to-fiji.cmd`; wired up a fresh Fiji

The local-Fiji install script had two gaps that surfaced when wiring a fresh
Fiji (2.18.1, `fiji-latest-portable-nojava`) on a new machine:

- It ran `mvnw package` without `clean`, so a dirty `target/` left stale
  versioned jars (e.g. an old `adapt-3.0.10.jar` alongside the current
  `adapt-4.0.0-SNAPSHOT.jar`) and copied them all into `Fiji/plugins/`,
  causing duplicate classes.
- It only copied the ADAPT plugin jar; the two sibling libraries
  (`IAClassLibrary`, `TrackerLibrary`) were assumed to already be present in
  Fiji, which a fresh install lacks.

`bin/install-to-fiji.cmd` now runs `mvnw clean package`, installs the plugin
into `plugins/`, and installs the sibling libraries into `jars/` (replacing any
old versions). TrackMate is deliberately not copied: it is provided by Fiji's
updater (`jars/TrackMate-8.1.6.jar`), and `IAClassLibrary` declares it without a
`<version>`, so the version is governed by the shared parent
`pom-scijava:45.1.0` (`TrackMate.version=8.0.0`). Fiji's 8.1.6 is a compatible
patch/minor bump for ADAPT's transitive use.

---

## 2026-09-28 — Externalised machine-specific paths to `bin/local-env.cmd`

The `bin/` scripts (`install-to-fiji.cmd`, `run-fiji.cmd`,
`smoke-test-fiji.cmd`) no longer hardcode the Fiji/JDK paths. They `call`
`bin/local-env.cmd` (gitignored) for `FIJI_DIR`/`JAVA_HOME`, falling back to a
command-line argument. `bin/local-env.cmd.example` (committed) documents the
variables; each machine keeps its own `local-env.cmd` without churning the
committed scripts. The maintainer works on several machines, so hardcoded paths
were unworkable.

---

## 2026-09-28 — Removed `AdaptDataProcessing`; retired `Bleb_Data_Analysis`

`AdaptDataProcessing` is deprecated — its README now recommends a Python rewrite
for its analysis. Dropped it from ADAPT entirely:

- Removed the `com.github.djpbarry:AdaptDataProcessing` dependency from `pom.xml`.
- Deleted the `Bleb_Data_Analysis` plugin (a thin wrapper over
  `AdaptDataProcessing.DataFileAverager`) and its `plugins.config` entry.
- Removed the inline `DataFileAverager` call in `RunnableOutputGenerator` (the
  per-bleb `mean_data.csv` averaging step). That post-hoc averaging is now a
  Python step, per the upstream README.

ADAPT now has **two** registered plugins (`Analyse Movie`, `Batch Analysis`) and
**two** JitPack dependencies (`IAClassLibrary`, `TrackerLibrary`).

---

## 2026-09-27 — TrackerLibrary bumped to `v4.0.2` (version-skew fix)

`pom.xml` now pins `TrackerLibrary v4.0.2` (was `v4.0.1`). `v4.0.2` re-pins its
`IAClassLibrary` dependency to `v2.0.1` (the prior `v4.0.1` still pointed at the
old commit `37a1be016a`), so ADAPT's direct `IAClassLibrary v2.0.1` and the
transitive one now agree — resolving the version skew flagged during review.

---

## 2026-09-27 — Added Phase H: interactive Fiji run & smoke-test harness

From this point, headless build/test is no longer sufficient to consider a change
done — ADAPT must be exercised interactively inside Fiji. Added **Phase H** to
`DEVELOPMENT_PLAN.md` (staging/launch scripts, a per-change smoke test over the
three `plugins.config` commands against `test_data/ADAPT_Test_Data.zip`, and
entry-point hygiene for the `Main` debug path), plus **M11** in the sequencing
list. M11 is now the immediate gate for every change.

No code changed — planning only.

---

## 2026-09-27 — Switched to latest Fiji (2.18.1); fixed launcher

- Adopted the **latest Fiji** at `C:\Users\barryd\Fiji` (2.18.1, `nojre`). It
  requires **Java 21+** and ships **TrackMate 8.1.6** (matching the modernised
  `IAClassLibrary` `v2.0.1`).
- Launcher confirmed working: the jaunch launcher finds Java 21 via `JAVA_HOME`
  (no bundled JRE or junction needed — an initial `jre` junction was tried and
  then removed as unnecessary).
- Updated `bin/` scripts to default to the new Fiji dir, and `run-fiji.cmd` to
  use the bundled launcher. Updated `DEVELOPMENT_PLAN.md` Phase H1.

---

## 2026-09-27 — Re-pointed dependencies to tagged releases

`pom.xml` now pins the modernised siblings (Decision 2):

- `IAClassLibrary` `fe92f24c6e` → **`v2.0.1`**
- `TrackerLibrary` `99584ec579` → **`v4.0.1`**
- `AdaptDataProcessing` left at `95d31fcec8` (obsolete; still used by
  `Bleb_Data_Analysis`, pending removal).

`mvn clean verify` passes (18 sources compiled at `release 21`). One new
deprecation warning surfaced in `Analyse_Movie` — the modernised IAClassLibrary
marks `ProgressDialog`/`DataStatistics` `@Deprecated`; migrating those calls is a
follow-up, not a blocker.

---

## 2026-09-27 — JDK 21 upgrade applied; TrackMate pin removed

Executed the JDK 21 move in `pom.xml`:

- Added `scijava.jvm.version=21`; `maven.compiler.release` now resolves to **21**.
  Clean `mvn compile` recompiled all 18 sources with `javac [release 21]`
  (BUILD SUCCESS).
- Removed the `TrackMate:7.14.0` `dependencyManagement` pin. TrackMate is now
  resolved transitively (parent manages **TrackMate 8.0.0**), so ADAPT no longer
  pins it at all.

The three sibling dependencies are still the old commit hashes
(`fe92f24c6e`, `99584ec579`, `95d31fcec8`); re-pointing them to the new tags is
the next step once the upstream repos are tagged.

---

## 2026-09-27 — JDK 21 target + output-baseline plan (decisions)

- **JDK target moved to Java 21** (reverses Decision 3's Java 11). Rationale:
  avoid cross-project compatibility issues by aligning ADAPT with the siblings
  (IAClassLibrary, TrackerLibrary), Fiji's runtime, and TrackMate ≥ 8. Actions
  (not yet applied): compile target → 21, drop the `TrackMate:7.14.0` pin,
  re-point deps once upstream tags land. Recorded in `DEVELOPMENT_PLAN.md`
  Decision 3.
- **Output-baseline comparison** recorded as `DEVELOPMENT_PLAN.md` Phase H5: a
  SHA-256 per-file diff against the `ADAPT_Test_Data/` benchmark outputs, with
  normalization for timestamps (`*.properties`), non-deterministic ROI order
  (`labels.zip`, Issue #2), and TIFF/PNG metadata. Behaviour-preserving changes
  must reproduce the benchmark byte-for-byte; changes are only expected once the
  modernised deps land (upstream bug fixes).

No code changed — planning only.

---

## 2026-09-27 — Local Fiji wired up for live testing (M11 / Phase H)

- Fiji is at `C:\Users\barryd\fiji-nojre\Fiji.app` (a **nojre** build, no bundled
  JRE). Verified it runs on the local **JDK 21** (ImageJ 1.54p + Java 21.0.12.1).
- The bundled `fiji-windows-x64.exe` launcher **cannot find Java** (exits 1), so
  Fiji is launched via direct Java (`java -cp "jars\*;plugins\*" ij.ImageJ`).
- Installed `adapt-4.0.0-SNAPSHOT.jar` into `Fiji.app/plugins/`, removed the old
  `adapt-3.0.13.jar`. Sibling deps were already present and match the current
  pins (`iaclasslibrary-1.0.37.jar`, `trackerlibrary-3.0.10.jar`,
  `adaptdataprocessing-1.0.7.jar`).
- Confirmed all three ADAPT plugin classes load on the Fiji classpath.
- Committed `bin/install-to-fiji.cmd`, `bin/run-fiji.cmd`,
  `bin/smoke-test-fiji.cmd` (Phase H1), with the launcher fix left as a
  follow-up.

---

## 2026-09-27 — Plugin framework decision: stay ImageJ 1.x

Resolved (with the maintainer) that ADAPT **stays an ImageJ 1.x plugin**
(`plugins.config` + `ij.plugin.PlugIn`) rather than reimplementing as a modern
SciJava `@Plugin`/`@Parameter` command. A SciJava migration is recorded as a
future option only; if revisited, the preferred route is thin `Command` wrappers
over the existing core (after M4), not a full rewrite. Recorded in
`DEVELOPMENT_PLAN.md` as Decision 6 and Phase H0, with
https://imagej.net/develop/ij1-plugins as the authoritative reference for the
current model.

No code changed — planning only.

---

## 2026-09-27 — Version bump to `4.0.0-SNAPSHOT`

Bumped `pom.xml` `<version>` from `3.0.13` to `4.0.0-SNAPSHOT` — the first step
toward the semver discipline in L2 and the sibling's `4.0.0-SNAPSHOT` convention.
This is the pre-tag working version; the `v4.0.0` tag is only created once the
planned modernisation work lands.

---

## 2026-09-27 — M1 (Foundations) completed

**Phases A1, A2, A4.5, A4.6, and A6 done.** `mvn verify` passes on JDK 21 with
`maven.compiler.release=11`. The package rename (A5.2 / Decision 4) and the
`readParams()` → JSON replacement (Decision 5) are deliberately left to M4, as
the plan sequences them.

| Change | What |
|---|---|
| A1 | CI `actions/checkout@v4` → `@v5` and `actions/setup-java@v4` → `@v5` (Node 20 → Node 24 deprecation). |
| A2 | `pom.xml`: documented the three commit-hash pins (`IAClassLibrary:fe92f24c6e`, `TrackerLibrary:99584ec579`, `AdaptDataProcessing:95d31fcec8`) with the commit each refers to and why; flagged `AdaptDataProcessing` as deprecated. Re-pointing to tags remains M10 / Phase G. |
| A4.5 | Stripped ~300 lines of dead code: `Main.java` (commented experiments); the old Dijkstra segmentation methods (`initDistanceMaps`, `dijkstraDilate`, `buildDistanceMaps`, `expandRegions`); `generateScaleBar`, `drawBlebMovie`, `printParamFile`; and scattered debug `IJ.saveAs` blocks across `Analyse_Movie`, `BlebAnalyser`, `RunnableOutputGenerator`. |
| A4.6 | `pom.xml` license BSD-2 → GPL-3.0 (`license.licenseName=gpl_v3`, name "GNU General Public License v3.0 or later"); replaced the six NetBeans "change this header" stubs with the GPL header. |
| A6 | Replaced 2 empty `catch` blocks and 9 bare `System.out.println(e.toString())` / `IJ.log(e.toString())` with actionable `IJ.log(...)` messages; fixed a log typo ("saved" → "save"). |

### Verification

- `mvn verify` → **BUILD SUCCESS**.
- `mvnw` is tracked with the executable bit set (`100755`) — L10 is satisfied.

### Deliberately deferred

- **A5.2 (package rename)** — sequenced into M4 (see plan note).
- **`AdaptDataProcessing` / `Bleb_Data_Analysis` removal** — flagged as an open
  decision (see the upstream-dependency entry above), not forced inside M1.

---

## 2026-09-27 — Upstream dependencies have moved; `AdaptDataProcessing` is obsolete

The three JitPack dependencies are no longer in the state assumed by the plan.
Two of them have been substantially modernised, and the third is now deprecated.

### The two surviving libraries now publish Javadoc

- **IAClassLibrary** — https://djpbarry.github.io/IAClassLibrary/
- **TrackerLibrary** — https://djpbarry.github.io/TrackerLibrary/

Both have completed their own modernisation pass (GPL-3.0-or-later, Java 21,
Maven wrapper, and Javadoc publishing). Their `REVISION_LOG.md` files are the
authoritative record; their Javadoc sites are now the canonical API surface for
downstream consumers. This **changes Decision 2's reference point**: the
compatibility target for ADAPT is the published Javadoc, not the pinned git
commit hashes currently in `pom.xml`.

ADAPT's pins are therefore stale:
- `IAClassLibrary:fe92f24c6e` — superseded by the modernised tagged/Javadoc
  release.
- `TrackerLibrary:99584ec579` — superseded by the modernised release
  (`4.0.0-SNAPSHOT` in the sibling, tagged per its plan).

### `AdaptDataProcessing` is deprecated (archive candidate)

The [`AdaptDataProcessing` README](https://github.com/djpbarry/AdaptDataProcessing/blob/master/README.md)
now declares the project **obsolete** and recommends a **Python rewrite**
(pandas / NumPy / SciPy / matplotlib) for its analysis. Its three pieces are:

- `DataFileAverager` — the only functional engine (per-timepoint mean/σ across
  track CSVs).
- `DataResampler` — effectively non-functional (`run()` commented out).
- `DetectionMapAnalyser` — TIFF detection-map statistics.

**Impact on ADAPT:**

- The `Bleb_Data_Analysis` plugin is a thin wrapper over
  `AdaptDataProcessing.DataFileAverager`, so one of ADAPT's three registered
  entry points now rests on a deprecated dependency.
- `pom.xml` still pins `AdaptDataProcessing:95d31fcec8`.
- Phase G ("tag all three") and Decision 2 are **moot for `AdaptDataProcessing`**:
  it should not be tagged/fixed, it should be **removed** — with its
  `DataFileAverager` behaviour either reimplemented in ADAPT (or its Python
  equivalent surfaced), or the `Bleb_Data_Analysis` plugin retired.

### Open items this raises

1. Decide the fate of `Bleb_Data_Analysis`: drop it, reimplement
   `DataFileAverager` in ADAPT, or point users at a Python path.
2. Re-point `IAClassLibrary` / `TrackerLibrary` pins to their tagged releases
   using the Javadoc as the compatibility check (completing A2 / Decision 2).
3. Revise `DEVELOPMENT_PLAN.md` Phase G to drop `AdaptDataProcessing` from the
   tagging work.

---

## 2026-09-27 — Review & plan kick-off; M1 build tooling landed (partial)

Initial full review of ADAPT and creation of the modernisation plan
(`AGENTS.md` + `DEVELOPMENT_PLAN.md`). This is the last of the three siblings
to be brought into the coordinated pass, so the plan adopts the
already-resolved sibling decisions (GPL-3.0, JitPack pin-to-tags) but **diverges
deliberately on the Java target** (see Decision 3 below).

### What has already landed (build/tooling half of M1)

| Commit | What |
|---|---|
| `5384b31` | Added `AGENTS.md` (architecture, conventions, gotchas). |
| `97d4fd6` | Added `DEVELOPMENT_PLAN.md` (multi-phase roadmap), refined across the subsequent commits. |
| `ad4a749` | Added the Maven wrapper (`mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties`) pinned to Maven **3.9.16**. |
| `27b4f53` | Removed the vestigial `mvn_settings.xml`; rewrote CI to use the wrapper with a JDK **17/21 matrix**, `checkout@v4` / `setup-java@v4`, and Maven caching. |
| `5fbdf0b` | Added `.gitignore` (`target/`, IDE files, OS files). |
| `e076702` | Added `.gitattributes` (`mvnw` → LF, `*.cmd`/`*.bat` → CRLF) so Linux CI sees correct line endings. |
| `6dbea74` | Bumped parent to `pom-scijava:45.1.0`, declared `central` first in `<repositories>`, and pinned `TrackMate:7.14.0`. |

### Review findings (recorded for the plan — see `DEVELOPMENT_PLAN.md`)

- **License inconsistency (resolved in M1):** `LICENSE` was GPL-3.0 but `pom.xml`
  declared `Simplified BSD License` with `license.licenseName=bsd_2`. Corrected
  to GPL-3.0 in M1 (Decision 1).
- **No tests, no tags, no lint/format tooling.** `mvn verify` is
  compile-only. ADAPT has no git tags at all.
- **Brittle `Analyse_Batch.readParams()`** — positional `Scanner` + hard-coded
  `br.readLine()` skips; silently breaks on reordering (Decision 5: replace
  with JSON).
- **Mutable static/config state:** `GUI.UV` is a genuine static singleton
  (`GUI.getUv()`); `Analyse_Movie` carries many mutated `protected` fields
  through the class hierarchy and protrusion-analysis recursion.
- **Non-deterministic output:** `labels.zip` ROI ordering (Issue #2) — the
  per-frame threads share an unsynchronized `Overlay` (Phase B1).
- **Large dead-code blocks:** `Main.java` is almost entirely commented-out
  experiments; stale comment blocks in `Analyse_Movie`, `BlebAnalyser`,
  `RunnableOutputGenerator`.
- **Mixed-case package dirs** (`Adapt`, `Output`, `Visualisation`, `ui`) —
  Decision 4: rename to lowercase.
- **Effective exception handling missing:** bare `catch (Exception e) { IJ.log(e); }`
  and empty `catch` blocks (Phase A6).

### The five decisions (resolved 2024-09-24, authoritative)

1. **License — GPL-3.0.** Correct `pom.xml` (BSD-2 → GPL-3.0) and the six
   NetBeans header stubs. *(Done in M1.)*
2. **Dependencies — stay on JitPack, pin to tags.** Requires Phase G (tagging
   the three upstream libs) first. *(Open.)*
3. **Target JDK — Java 11 compile target, build on a modern JDK.** This is the
   deliberate divergence from the siblings (both Java 21): ADAPT is a Fiji
   plugin and Fiji "latest" bundles Java 21 at runtime, so targeting 11 keeps
   the plugin compatible. `TrackMate:7.14.0` is the stopgap that makes this
   possible. Future goal: Java 21 + TrackMate 8 as one coordinated bump
   (Phase D5). *(Implemented — build tooling matches.)*
4. **Package names — rename to lowercase.** *(Open.)*
5. **Params file — JSON.** Replace `readParams()` CSV parsing. *(Open.)*

### Early history (pre-modernisation, from git)

| Commit | What |
|---|---|
| `5445fde` | Added an error check to ensure time-lapse data is being input (start of pre-flight validation). |
| `b634de7` | Added an error check to `Analyse_Movie.saveFluorData()`. |
| `2772ba4` | Additional error checks + `pom.xml` update. |
| `843d5f2` | Fixed a bug introduced by `5445fde`. |
| `120a1dd` / `211654c` | `LICENSE` updated to GPL-3.0 (the source of today's BSD-2/GPL-3 contradiction). |

---

## Lessons learned (mistakes to avoid)

These are inherited from the sibling logs and re-stated here only as they apply
to ADAPT. The sibling logs remain the canonical write-ups.

### L1 — Decide the Java target *before* touching build/CI *(inherited)*

The siblings reversed a Java 11 → Java 21 decision mid-stream. ADAPT **has**
settled this (Java 11 now, coordinated Java 21 + TrackMate 8 later — Decision 3),
but the coordinated bump must be a single, planned change, not an incremental
drift.

**Rule:** confirm the cross-project Java / parent-POM / TrackMate version and
dependency pins in writing before any build or CI edit.

### L2 — Use consistent semver tag names *(inherited)*

ADAPT has **no tags** yet. Its version is now `4.0.0-SNAPSHOT` (bumped from the
old-style `3.0.13`); the siblings standardised on `vX.Y.Z`.

**Rule:** adopt `vX.Y.Z` from the first tag onward and decide the major bump
before tagging.

### L3 — Resolve the licence before tagging *(inherited)*

ADAPT had the exact contradiction the siblings fixed: GPL-3.0 `LICENSE` but
BSD-2 `pom.xml`. Fixed in M1 (pom.xml + headers).

**Rule:** align `pom.xml` (`<licenses>`, `license.licenseName`,
`license.copyrightOwners`) with the root `LICENSE` before tagging; treat the
source-header tidy-up as a separate, deferred item.

### L4 — "No references in this repo" ≠ "dead code" *(inherited, lightly)*

Less applicable to a plugin than a library, but the principle mapped onto ADAPT's
large commented-out blocks in `Main.java`/`Analyse_Movie` (since removed in M1):
commented code is historical context, not spec, and is often stale.

**Rule:** strip commented/experimental code (recoverable from git) rather than
leaving it to mislead.

### L5 — Check JitPack compatibility when moving the parent POM *(inherited)*

The parent `pom-scijava:45.1.0` move broke JitPack for the siblings; ADAPT
already worked around one consequence by declaring `central` **first** in
`<repositories>` (commit `6dbea74`).

**Rule:** verify the parent-POM version is consumable via JitPack, and keep
`central` declared first.

### L6 — Experimental code must not leak into `main` *(inherited)*

ADAPT's `Main.java` was almost entirely commented experiments (stripped in M1);
`Analyse_Movie` and others carried large stale blocks (also stripped).

**Rule:** gate experiments behind a flag or branch; strip debug/hardcoded-path
code before merge.

### L7 — Clean up *all* legacy IDE artifacts, not just the obvious ones *(inherited)*

`.gitignore` now covers `.idea/`, `*.iml`, etc., and the NetBeans-generated
`GUI.form` coupling was removed in M5 step 3 (hand-managed `GridBagLayout`).

**Rule:** after removing an IDE/legacy build, sweep for remaining config/output
files.

### L10 — Commit the Maven wrapper with its executable bit set *(inherited)*

ADAPT adopted the wrapper in `ad4a749`. The sibling hit "Permission denied" on
Linux CI because `mvnw` was committed as mode `100644`. ADAPT also added
`.gitattributes` (LF for `mvnw`) in the same pass. The executable bit was
verified in M1: `mvnw` is tracked as `100755`.

**Rule:** confirm `git ls-files -s mvnw` shows `100755` (and LF line endings)
before relying on `./mvnw` in CI. On Windows, set it with
`git update-index --chmod=+x mvnw`.

### L11 — A plugin's build-tooling win is not a completion *(new, ADAPT-specific)*

ADAPT landed the entire build/tooling half of M1 (wrapper, CI, `.gitignore`,
`.gitattributes`, parent bump, TrackMate pin) well before the code-level M1
work (license correction, dead-code removal, error handling — package rename
still deferred to M4). The easy, high-visibility wins came first and could
have been mistaken for a finished M1.

**Rule:** treat "wrapper + CI green" as necessary but far from sufficient;
track code-level milestones explicitly so a green `mvn verify` is not mistaken
for a finished milestone.
