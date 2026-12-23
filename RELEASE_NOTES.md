# ADAPT Release Notes

User-facing changelog: what changed and which changes affect behaviour. For the
internal, dated engineering record (decisions, mistakes, lessons) see
[`REVISION_LOG.md`](REVISION_LOG.md).

---

## Unreleased (next public release)

### Overview

ADAPT has been modernised: the codebase now targets **Java 21**, the two sibling
libraries (`IAClassLibrary`, `TrackerLibrary`) have been updated, and the on-disk
output has been restructured into a cleaner, more portable layout.

### Requirements / upgrade notes

- **Java 21** — Fiji must run on a Java 21 runtime.
- **TrackMate 8** — resolved transitively via the updated `IAClassLibrary`.
- **Bundled libraries:** `IAClassLibrary` `v2.5.0` and `TrackerLibrary` `v4.0.8`
  (installed alongside the plugin by the update site).
- **Update sites:** segmentation requires **MorphoLibJ** (IJPB-plugins); ADAPT
  reports a clear error at launch if it is missing.
- Existing scripts that referenced the old output paths or column headings will
  need updating (see "Behaviour-changing changes" below).

### Behaviour-changing / breaking changes

- **Output layout renamed.**
  - `Population_Data_Output` → `tables/`
  - `Individual_Cell_Data_Output` → `images/`
  - per-cell folders are now zero-padded `images/cell_NNN/`.
- **CSV column names are lowercase snake_case ASCII** (e.g. `time_s`, `v_um_s`,
  `cell_id`); the old mixed-case and `µ` headings are gone.
- **`parameters.json` + `README.md` replace `properties.xml`** at the output root.
- **Per-cell tables are merged into tidy long-format files** — `velocity.csv`,
  `boundary.csv`, `blebs.csv` — each with `cell_id`/`bleb_id` columns.
- **Visualisations are multi-page TIFF stacks** (`velocity_visualisation.tif`,
  `curvature_visualisation.tif`) instead of many per-frame `NNN.tiff` files.
- **`labels.zip` ROI order is now deterministic.**
- **The GUI is non-modal** — analysis starts when you click Run, and the source
  image windows stay interactive.
- **Parameter-file format** — the old positional `params.csv` is no longer
  supported; use the versioned `params.json` (see
  `src/main/resources/params.example.md`).
- **Single-hyperstack input.** `Analyse Movie` no longer asks for two separate
  image windows — it uses the active image window as a single multi-channel
  timelapse hyperstack (Z=1, T>1), and you choose the cytosol and signal
  channels in the dialog (they may be the same channel).

### Improvements

- **Non-destructive previews.** The segmentation preview is drawn as an overlay
  on the original image windows; input pixel data is never modified. Preview is
  now a single-click button rather than a toggle.
- **Simplified preview UI** — removed the embedded preview canvases and frame
  slider; the preview renders as an overlay on the active image at its current
  frame.
- **Parameter validation and presets** — the dialog rejects out-of-range values
  with clear messages, and you can save/load parameter presets as JSON
  (`params.json`) from the dialog.
- **Tooltips** on every parameter.
- **Reproducible output baseline** — `bin/compute-baseline.cmd` and
  `bin/verify-baseline.cmd` SHA-256 the deterministic text outputs.
- **TrackMate import** — the new `Plugins > Adapt > Analyse TrackMate File`
  command runs the full ADAPT analysis (velocity/curvature/signal maps and
  protrusion/bleb detection) on cells that were already segmented and tracked in
  TrackMate. It reads the per-cell, per-frame boundaries from a TrackMate session
  XML and skips ADAPT's own segmentation; the cytosol/signal image stacks still
  come from Fiji (open the matching movie first).
- **Macro-callable and recordable.** `Analyse Movie` and `Batch Analysis` now
  accept a `run("...", "...")` macro argument string, so the pipeline can be run
  headlessly from a `params.json` preset — e.g.
  `run("Analyse Movie", "params=/path/params.json cytosol=1 signal=2 output=/path/out")`.
  A GUI Run records the same command via the ImageJ macro recorder (auto-saving a
  `params.json` beside the output when no preset was loaded), so an interactive
  session can be replayed as a macro.
- **inTRACKtive export** — every run now also writes a `tracks.csv` at the output
  root in the Ultrack CSV format (`track_id, t, z, y, x, parent_track_id`) that
  [inTRACKtive](https://github.com/royerlab/inTRACKtive) consumes. Run
  `intracktive convert`/`open` on that file to explore and share the ADAPT cell
  tracks in the browser.
- **Concurrency model documented** (no behaviour change).

### Bug fixes

- Fixed the preview hiding the source image windows during automatic seeding.
- **`Batch Analysis` now writes complete output.** Each image's output folder
  now includes `parameters.json`, `README.md` and the trajectory tables
  (`instantaneous_velocities`, `mean_square_displacements`, `mean_velocities`,
  `run_lengths`, `spider_plot_data`), as `Analyse Movie` already did.
  Previously batch runs left these out.
- **Signed curvature restored.** The upstream `CurveAnalyser.calcCurvature()`
  returns unsigned Menger curvature (`1/R`), so no boundary point ever
  registered as a negative-curvature minimum — which broke curvature-extrema
  detection, the yellow preview markers, and bleb-anchor tracking. ADAPT now
  computes curvature locally with a sign (`CurveMapAnalyser.calcSignedCurvature()`),
  restoring the convex/concave distinction. Note that `Min Curvature Threshold`
  now uses units of `1/pixels` rather than degrees, so non-zero thresholds in
  existing `params.json` files should be reviewed; the bundled
  `params.example.json` now uses the default `0.0` ("any concavity").

### Known issues

- During segmentation the Log window may show `ParticleAnalyzer: threshold not
  set; assumed to be 0-0`. It comes from a library routine and does not affect
  results; it will be removed in a future release.
- The cytosol channel is converted to 8-bit before segmentation. Two library
  routines rely on this, so segmentation and velocity are computed on the 8-bit
  version of 16-bit inputs.
- With the macro recorder open, a GUI Run records the correct
  `run("Analyse Movie", ...)` line, followed by several lines from ADAPT's own
  processing (e.g. `selectImage("Mask of ")`, `roiManager("Save", ...)`).
  Delete everything after the `run("Analyse Movie", ...)` line before replaying
  the macro.
- Cancelling is not always immediate. ADAPT finishes the step it is on first,
  which can take a minute or more while it measures fluorescence, or while it
  saves the visualisations of a long movie. The Log window shows
  `Analysis cancelled by user.` once it has stopped. A cancelled run can leave
  some files in the output folder; if there is no `parameters.json`, the run did
  not finish.
