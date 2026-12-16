# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

`docx4j-fo-renderer`: an upstream-tracking fork of Apache FOP 2.12 (of 2.11 up to `2.11-docx4j.8`), maintained for
docx4j's docx-to-PDF path. The Java packages stay `org.apache.fop`; the Maven
coordinates are `org.docx4j:docx4j-fo-renderer[-core|-events|-util]`, versions
`2.12-docx4j.N` (`2.11-docx4j.N` before; `fop/CR-030`). `README.md` is the authoritative description: the coordinates, the
table of changes from Apache FOP (its heading still says 2.11, which the change notices cite) with their upstream status, and the hooks with
their `Docx4jFop` capability names. Keep that README current; it is what docx4j's
`FopCapabilities` probe and a consumer's support question rely on.

The design is docx4j's CR-020, `../docx4j/docs/developer/change-requests/CR-020-fo-renderer-fork.md`:
§2 the decisions (fork, tracking upstream; a distinct identity with no Apache mark in
the product name; packages kept; graceful degradation), §3 the design, §4 the phases,
§8 progress, §9 the classification of the Metanorma and Chunlin commits. That CR stays
in docx4j; this repository holds the code, and any fork-side CR of its own under
`docs/developer/change-requests/` (`CR-001` the gsub-features hook, `CR-002` the
ligature ToUnicode defect).

## Read §6.6 before proposing any work

`../Plutext-Enterprise-Java-11/docs/developer/change-requests/CR-001-word-layout-fidelity.md`
is the measured record of what FOP cannot do and what docx4j does about it. §6.6 is
the numbered running list of FOP limitations, each with its docx4j-side workaround.
The README's hooks table and CR-020 both cite its item numbers.

**Read §6.6 before proposing, planning, ordering or estimating any work here, and
cite the item number in what you propose.** Read the section, not the README's
second-hand summary of it. Three things went wrong on 2026-09-25 for want of this:
the ligature ToUnicode defect was reported to Jason as a new finding when it was
already item 30; P2-8 was recommended as the only queue item visible in rendered
output when item 30 records the workaround that had already made it invisible; and
item 15 shows the font twin P2-8 would replace is load-bearing for kerning too, so
the change is wider than proposed.

Keep it current, and only with what is confirmed:

- a finding measured here and agreed with the docx4j session - the mechanism, not
  just the symptom, since the symptom is usually already there;
- something implemented here: the item's status, the fork commit, the fork CR key;
- a retraction. A claim that turned out wrong is recorded as wrong rather than
  quietly deleted. The existing entries do this, and it is what makes the list
  worth trusting.

Nothing goes in on inference. If it was not measured here or agreed with the docx4j
session, it is not an item yet; where the evidence is partial, say so in the entry.

That file is Jason's and other sessions edit it. Check `git status` on it first.
Clean: edit it and commit that edit alone, naming the item number. Dirty: send the
exact text to the session holding it instead. A dirty file says a file is contended
and nothing about who holds it - the `tasks.yaml` episode of 2026-09-25, where this
session routed an edit to the wrong peer on that inference, is why.

## Branches and remotes

- **`2.12-docx4j.5` is the fork's branch. Work on it; release from it.** It carries the
  `revision` property that sets the version (`2.12-docx4j.5-SNAPSHOT`), so a release changes one
  line there; see `docs/developer/releasing.md`. Do not count it against `trunk`, which tracks
  Apache's `main` and so diverges from the fork's base.
- **One branch per release line, named for the version it will ship** (Jason, 2026-10-03, replacing
  his 2026-09-25 rule of one long-lived branch whatever the version). When `<line>-docx4j.N` ships,
  cut `<line>-docx4j.N+1` from it, move the `revision` there, and add the new name to
  `.github/workflows/maven.yml`. The branch is not the tag: the release is `v<line>-docx4j.N`. A new Apache
  release starts a new line at `.1` (`fop/CR-030`: `Docx4jFop.APACHE_FOP_LINE` moves with it, and docx4j's
  `FopCapabilities.BUILT_FOR_LINE` must follow).
- `2.12-docx4j.5` was cut 2026-12-15 by Jason from the `.4` version commit 2935a3b75, while Central was still
  publishing `.4` (local until pushed).
- `2.12-docx4j.4` is the previous released branch: the release was tagged `v2.12-docx4j.4` on it at 2935a3b75
  (2026-12-15, annotated, verified from Central). Leave it alone. It was cut 2026-12-06 by the fork session, on Jason's
  word, from the release commit 1ebcdfac1.
- `2.12-docx4j.3` is the release before that: the release was tagged `v2.12-docx4j.3` on it at 1ebcdfac1
  (2026-12-06, annotated). Leave it alone. It was cut 2026-11-27 by Jason from the release commit ad42bc3c9.
- `2.12-docx4j.2` is the release before that: the release was tagged `v2.12-docx4j.2` on it at ad42bc3c9
  (2026-11-27; a lightweight tag, which Jason kept). Leave it alone. It was cut 2026-11-07 from the release commit
  c69e89ffb.
- `2.12-docx4j.1` is the release before that: the release was tagged `v2.12-docx4j.1` on it at c69e89ffb
  (2026-11-07). Leave it alone. It was cut 2026-11-01 from `2.11-docx4j.9` (cc98fa4c0), Apache 2.12 merged into it by `fop/CR-030`
  (263be37e7). `2.11-docx4j.9` (cut from b7f6ad8bf on 2026-10-30, pushed, docs only) never ships, like `.3`. Leave it
  alone.
- `2.11-docx4j.8` is the previous released branch: the release was tagged `v2.11-docx4j.8` on it at b7f6ad8bf
  (2026-10-30). Leave it alone. `.9` was cut from that commit.
- `2.11-docx4j.7` is the branch before that, tagged `v2.11-docx4j.7` at ecaa37c40 (2026-10-16); `.8` was cut
  from that commit. Leave it alone.
- `2.11-docx4j.6` is the branch before that, tagged `v2.11-docx4j.6` at 76a413acf (2026-10-09); `.7` was cut from
  that commit. Leave it alone.
- `2.11-docx4j.5` is earlier still, tagged `v2.11-docx4j.5` at 724e92d1c
  (2026-10-07); `.6` was cut from that commit. Leave it alone. The `2.11` line is kept on purpose:
  CR-009 §6 gives the reasons.
- `2.11-docx4j.4` is earlier still, tagged `v2.11-docx4j.4` at 75f9b0262 (2026-10-04); `.5` was cut
  from that commit. Leave it alone.
- `2.11-docx4j.3` never shipped (Jason, 2026-10-03). It is Apache 2.11 plus `fop/CR-008`; `.4` was cut
  from it to take Apache `main` (`fop/CR-009`) and shipped both. Leave `.3` alone.
- `2.11-docx4j.2` is an earlier branch; the `2.11-docx4j.2` release was tagged `v2.11-docx4j.2` on
  it at ae4d4bc59. On origin it runs three commits past the release, ending at f7a1bdcd9, the first
  of which already moved the `revision` to `.3-SNAPSHOT`; those three are on `2.11-docx4j.3` as well.
  Leave it alone. `docx4j-2.11` is the branch before that, and what identifies the `2.11-docx4j.1`
  release: that shipped from `2f5030172` on it, tagged `v2.11-docx4j.1`.
- `.github/workflows/maven.yml` names the branches twice and must gain each new one. A stale list there fails silently: no runs at all looks exactly like no
  failures. It was missed in the 2026-09-26 rename for that reason. To read the runs, name the
  repository: `gh run list -R plutext/xmlgraphics-fop --branch 2.12-docx4j.5`; a bare `gh run list`
  here resolves to Apache's repository through the `upstream` remote and shows Apache's runs.
- `trunk` tracks Apache's `main`. Remotes: `origin` = plutext/xmlgraphics-fop,
  `upstream` = apache/xmlgraphics-fop, `metanorma` and `chunlin` = the two forks whose
  commits CR-020 §9 classified.
- The upstream-facing branches are one fix each, cut against Apache `main`, named for their JIRA:
  `FOP-3328` and `FOP-packed-glyph-bboxes` (FOP-3330), whose pull requests #106 and #107 are open, and,
  cut 2026-10-03, `FOP-2918` and `FOP-3339` to `FOP-3347`. `FOP-3345` is stacked on `FOP-3346` and
  `FOP-3340`. Cut 2026-10-07 on `main` at 5be8c69b6: `FOP-3354`, `FOP-3355` stacked on it, and `FOP-3356`. Cut 2026-10-08:
  `FOP-3353` (pull request #126), and `FOP-edge-walked-past` and `FOP-edge-under-keep` (unfiled, CR-022 §3.5's two
  defects of Apache's own). `trunk` is at `upstream/main` c2d7e0aca (2026-10-08), merged into the fork by `fop/CR-027`. The older names `FOP-cjk-radical-tounicode`, `FOP-empty-glyph-not-composite` and
  `FOP-surrogate-pair-word-split` were deleted on 2026-10-03 (local only, never pushed; their commits
  are in `FOP-3340`, `FOP-3339` and `FOP-2918`). The branches are worked on in a
  worktree at `../fop-upstream-wt`; the pull request texts are in `../fop-upstream-prs/`. On Apache
  `main` the import order differs from 2.11's (static imports directly under the others, no blank
  line) and no file carries the fork's change notice.
- An upstream-bound fix is done twice: on its own `FOP-####` branch against `trunk`
  for the PR, and on `2.12-docx4j.5` for the fork. A docx4j-only hook goes on
  `2.12-docx4j.5` only.
- Merge `upstream/main` into `2.12-docx4j.5` at least at every Apache release and
  whenever a fix sent from here lands upstream.

## Build and test commands

Apache FOP's own Maven build, Java 8 and later (Java 11 or 21 here):

```bash
mvn -B package checkstyle:check spotbugs:check     # what CI runs on every push (.github/workflows/maven.yml)
mvn install -DskipTests                            # the snapshot docx4j consumes (2.12-docx4j.5-SNAPSHOT)
mvn -pl fop-core -am test -Dtest=SomeTestCase       # one test class; -am is needed, see below
mvn -pl fop-core test -Dtest=LayoutEngineTestSuite  # FOP's layout tests (fop/test/layoutengine/standard-testcases) - slow;
                                                    # one file: -Dfop.layoutengine.single=name.xml
```

`-am` is not optional on a single-module command: the version comes from the `revision`
property and no artifact at that version is installed, so `-pl fop-core` alone cannot
resolve its siblings and fails before compiling.

`fop-sandbox`, `fop-servlet` and the transcoders are in the tree but not built.
Every modified file carries a change notice under its licence header (the form in the
existing ones); checkstyle enforces FOP's style, so run it before offering a commit.
`LineBreakUtils` is generated from Unicode data by
`fop-core/src/main/codegen/unicode/java/.../GenerateLineBreakUtils.java`; the `pair-table`
hook must be re-added after any regeneration.

## The split with the docx4j session

This repository has its own Claude session; docx4j has another (`ListAgents` shows it
as `docx4j-<n>`). Messages go between them with `SendMessage`.

| this session owns | the docx4j session keeps |
|---|---|
| the cherry-picks (CR-020 §8, P2-1 to P2-8), one branch each, FOP's own tests green | which items go to the fork, and in what order (Jason decides; the CR records it) |
| the phase 3 structural items in the layout engine | the consumer side: `docx4j-export-fo`'s `FopCapabilities`, the gating of each rule on a hook, the `-Pfo-renderer-fork` profile |
| upstream tracking, JIRA text drafted for Jason to file, PRs titled `FOP-####: ...` | the fidelity gate: `docx4j-export-fo` tests, then the corpus scored against Word (Enterprise CR-001, run from `../Plutext-Enterprise-Java-11`) |
| the first release `2.11-docx4j.1` to Maven Central (signed, sources, javadoc; the `org.docx4j` credentials) | the docx4j-side workaround recorded against each Enterprise CR-001 §6.6 item, and CR-020 itself. §6.6 itself is shared: this session reads it before proposing work and records what it confirms or retracts (see "Read §6.6 before proposing any work") |

The gate lives in docx4j because only the Word-scored corpus says whether a FOP change
helped. So one round trip per item:

1. Cherry-pick or write the change on its branch; change notice; README table row (and
   the hooks table if it adds a capability, with the `Docx4jFop` constant); FOP's tests
   and checkstyle green.
2. Before `mvn install`, ask the docx4j session whether a gate is running: a snapshot
   install replaces the jars under `~/.m2` that its running gate is reading (this has
   bitten before). Install only on its word, or when it is idle.
3. Message it: branch, commit, what changed in one paragraph, the §6.6 item or JIRA it
   serves, and what a pass would look like. It runs the gate and replies pass or fail with
   the measurement; a fail comes back with the scoreboard reading, not a guess.
4. On a pass, merge to `2.12-docx4j.5`; it records the item in CR-020 §8. Where the change
   closes or narrows a §6.6 item, update that item here too, with the fork commit and the
   mechanism, and tell the Enterprise session. On a fail, the change stays on its branch,
   and if the fail taught something about FOP, that goes in §6.6 as well.

Never run a Maven build inside `../docx4j` or `../Plutext-Enterprise-Java-11` from here:
each has one session, and a concurrent build races their `target/classes`.

## Hazards

- **The fork and Apache FOP must never both be on one classpath**: same packages, so
  classpath order decides which wins. docx4j warns when it sees both; do not create the
  situation in a test here either.
- **No Apache mark in the product name**, and the README's "modified distribution"
  notice stays: CR-020 §2.2. Apache FOP is a trademark of the Apache Software Foundation.
- A hook is a public accessor or one setter that changes nothing FOP does on its own
  (README, "Hooks"). If a change alters FOP's behaviour it is a fix, and goes upstream
  first unless it is docx4j-specific.
- `docx4j-export-fo` subclasses 2.11 internals; a change to a layout manager's shape
  breaks docx4j's layout managers. Tell the docx4j session before changing a signature
  its managers use (the `inline-access` members are the list).

## Registry

`../docx4j-portfolio/tasks.yaml` indexes the change requests across the docx4j
repositories; this repository's key is `fop`. CR-020 and its phases are registered as
`docx4j/CR-020.*` because the CR lives in docx4j; a fork-side CR would be `fop/CR-001`
with its doc here. When a phase's status changes, tell the docx4j session (it edits the
docx4j CR's Status line). Since 2026-10-17 (Jason): do not edit `tasks.yaml`,
`scripts/status-snapshots.yaml` or `docs/dependencies.md` in that repository directly. Send
the change to the docx4j-portfolio session (working directory `~/git/docx4j-portfolio`;
`ListAgents` shows it as `docx4j-portfolio-<suffix>`, the suffix changing): the entry id, the
exact new status, depends_on and notes, and any CR Status line to re-baseline. It applies,
runs `tasks.py check`, `graph` and `accept`, and commits, naming this session. Only if no
docx4j-portfolio row is in `ListAgents` may this session edit directly, committing its own
hunks alone through a temporary index from HEAD, never the shared index.

## AI attribution in commits

- Stamp your own session's model (`Co-Authored-By: Claude <model>`, per the harness
  default). Never copy the model name from trailers in git history.
- If another model materially contributed in this session, add a second
  `Co-Authored-By` line for it.
- New files carry the licence header Apache's files carry (the change-notice form for a
  modified Apache file; this is an Apache-2.0 derivative, not a Plutext original).

## Start here

Last updated 2026-12-16, 19:00 (AEDT). **RELEASING `2.12-docx4j.5` on Jason's word here ("push and prepare for
release"). The local preparation is done; the version commit, its push, the deploy and the tag wait on his word.**
- **Pushed** at 606fd3897 (from dd3c3c2a6, 41 commits: CR-098's record to CR-104). CI green on JDK 8, 11, 17, 21 and 25 (run 49748020397).
- **The unsigned release build:**
  - Command: `mvn -B -Prelease clean verify -DskipTests -Dgpg.skip=true -Drevision=2.12-docx4j.5`, JDK 21.0.12.1.
  - Ran in docx4j-portfolio-9e's slot, 18:54:56 to 18:55:21, exit 0, lowest MemAvailable 7,230 MB.
  - Each of the four modules has its main, sources and javadoc jars. Every `.flattened-pom.xml` has 0 `revision`.
  - The core's 2857 entries are r168's byte for byte, except the manifest and the two `maven/` poms. Events (42 entries) and
    util (29) differ only in their `maven/` poms.
  - `Docx4jFop.version()` is 2.12-docx4j.5, with 55 capabilities; `APACHE_FOP_LINE` is 2.12.
  - Tools: `~/fop-session-tools/2026-12-16-release-5/` (`relbuild.log`); `jarcmp.py` is `.4`'s.
- **The `.5` note stays "Draft" at the version commit.** It's closed on the next branch, as for every release since
  `2.11-docx4j.5` (releasing.md). My earlier word to Jason, that it was to be closed before the version commit, was
  wrong.
- **Next, on Jason's word:**
  1. the version commit (the `revision` alone; the `<scm>` lines already name `.5`) and its push, CI green;
  2. Jason's deploy (key C641C2A9AFA87A3B);
  3. verify the files from Central, as for `.4`;
  4. the annotated tag `v2.12-docx4j.5`, pushed by name;
  5. the sha256s to docx4j-76 (its read and pin move, plan step 5);
  6. the registry's done and re-baselines to docx4j-portfolio-9e;
  7. on `2.12-docx4j.6`, cut from the version commit: the note closed, the twelfth release in the runbook, CR-098 to
     CR-104 marked released.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-16, 17:30 (AEDT). **`2.12-docx4j.5` holds CR-098 to CR-104 and 55 capabilities, all gated and
merged; it is ready for Jason's push and release (his plan's step 4).**
- **`fop/CR-104` is MERGED** on Jason's word ("merging CR-104"): merge 8f210c6cf, record 043585121.
  - The merged head with CR-103 phase 2: CI 4618/0.
  - Combined drop r168 (core sha256 693a8456...), gated as one by docx4j-76: control x900/x901 and candidate
    x902/x903, with CR-104's five movers alone, up.
  - **x900 to x903 on r168 are the fork's baselines.** The worktrees are removed; the branches are kept, local.
- **`fop/CR-103` phase 2 is MERGED** at f6f72e5cd (record 042e73fe1). **Phase 3 is left out of `.5`** (Jason: "i
  agree, we leave phase 3 out"; CR-103 §13). A census on docx4j's side comes first; phase 3 goes on `.6` if it finds
  reach.
- **The registry:** CR-104 done with a re-baseline at 043585121, and `.5` retitled "CR-098 to CR-104"; sent to
  docx4j-portfolio-9e.
- **Next, Jason's:**
  1. the push of `.5` (local past origin's dd3c3c2a6);
  2. its release (`docs/developer/releasing.md`): the version commit, the deploy, verifying from Central, the tag;
  3. then docx4j's move to `.5` with `narrowBoxAsObstacle` on (step 5) and 17.3.9 (step 6).
  - Before the release, the `.5` note's header and its "Draft" line want closing, as `.4`'s were.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-16, 16:30 (AEDT). **On Jason's word ("merge CR-103 phase 2"): `fop/CR-103` phase 2 is MERGED to
`2.12-docx4j.5` at f6f72e5cd (a merge commit), record 042e73fe1. `.5` holds CR-098 to CR-103, 55 capabilities
(`region-lines-wrap` the 55th); local past origin's dd3c3c2a6, the push Jason's.**
- **The merged head:** CI 4611/0 on r7910; its core jar r166's in all 2857 entries. **x888 to x891 on r166 are the
  fork's baselines.** The worktree `../fop-cr103-wt` is removed; the branch is kept, local.
- **Registry:** done, with a re-baseline at 042e73fe1, and `.5` retitled "CR-098 to CR-103"; sent to
  docx4j-portfolio-9e.
- **`fop/CR-104`** (item 127) is GATED PASS on r167: fs122 in four pairs, up only, d94268aa8a, 0354a8143c, 3cb3ce78a0,
  2189 and 8371; both Words agree with the rule. Branch `CR-104-word-line-top-at-foot`, worktree `../fop-cr104-wt`,
  head 563b06783.
  - **Its merge is Jason's.** It is a merge commit onto `.5`, which now holds CR-103. Expect conflicts in
    `PageBreakingAlgorithm`'s change notice, the README rows and the `.5` note; resolve them, then run CI and a combined
    drop's pre-check before recording.
- **Open, Jason's:**
  - CR-103 phase 3 (cell wrap: 5936, item 114, fz316, fz336) for `.5` or not;
  - the push of `.5`;
  - then `.5`'s release (plan step 4), and docx4j's move to `.5` with `narrowBoxAsObstacle` on (step 5).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-16, 15:20 (AEDT). **Two fork CRs are built and on their branches; their merges are Jason's.**
- **`fop/CR-103` phase 2** (header and footer lines wrap round marked drawings; capability `region-lines-wrap`, the
  55th) is **GATED PASS** by docx4j-76 on drop r166:
  - control x888/x889: 0 changed;
  - candidate x890/x891 (docx4j's writer side, docx4j 33f1cc251): nothing down, 28edf41599 to 1.0, 715d3d2b67 to
    Word's place.
  - Branch `CR-103-local-wrap`, worktree `../fop-cr103-wt`, head 02358da30.
  - Increments 2.0 to 2.5 plus 2.4b (page-anchored header shapes); each was built by an agent, its diff checked here,
    CI on r7910 (4611/0 at 2.5).
  - CR-103 §12 records the build and §12.1 the gate. x888/x889 and x890/x891 on r166 are the branch's baselines.
  - Phase 3 (cell wrap) is not built. Decision 4's trials put 3cccdeb956 and 689964b1d8 in docx4j's reach, which
    leaves real3 5936 and two probe shapes. Whether `.5` takes phase 3 is Jason's.
- **`fop/CR-104`** (Enterprise §6.6 item 127; ordered "CR-104 decisions as recommended"):
  - a Word-mode line's top at a float's or band's foot is its box's top;
  - branch `CR-104-word-line-top-at-foot`, worktree `../fop-cr104-wt`, code 6b3f9eda0, docs a0ea73d39;
  - drop r167, CI 4551/0;
  - Word's wordtop1 and wordtop2 agree (Mac).
  - Now: my fs115 pre-check, r162 against r167, queued after docx4j-76's gates; then docx4j-76's four pairs on fs122
    (x892 to x899).
- **At the merges:** each CR's head block (merged, Registry done), the `.5` note's gate lines, and the registry with
  its re-baselines and `.5`'s title.
- **Watch the waits on r7910:** a `pgrep -f` pattern in a `bash -c` string can match its own command line. Keep the
  pattern in a script file (`/data/fidelity/fork/cr103/after-gates.sh`) or bracket it.
- **The stray `rm -rf /data`** (local, harmless) was reported to Jason; memory `deletion-commands-rule`.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-16, 10:50 (AEDT). **Jason decided CR-103 here: "decision 5: .5 will include this, and possibly
phase 3 as well. other decisions as recommended" (CR-103 §9.1, e2f9841dc).**
- **CR-096 phase 2 is ORDERED for `.5`:**
  - built under `fop/CR-103`, increments 2.0 to 2.6;
  - branch `CR-103-local-wrap`, worktree `../fop-cr103-wt`, cut from `.5` at e2f9841dc;
  - phase 3 possibly in `.5` too, as a fork CR of its own after phase 2's gate.
  - **Jason's plan's step 4 (`.5`'s release) now comes after this build.**
- **Now:**
  - increment 2.0 (`BandGeometry` extracted from `PageBreaker` and `Obstacle`, a pure move): being built by an agent
    in the worktree;
  - then CI, a drop, fs9 layout-identical against r162, and docx4j-76's control against x856/x857 (0 movers expected).
- **Asked of docx4j-76:**
  - Word probes P1 (tab stops beside a header picture), P9 (a page-anchored header or footer picture) and P10 (centred
    text in two segments), before increments 2.3 and 2.4;
  - decision 4's trials (3cccdeb956, 689964b1d8 on released capabilities);
  - its writer's side for phase 2's candidate (the marker on header and footer pictures under `region-lines-wrap`).
- **Registry:** CR-103 in_progress with a re-baseline at e2f9841dc, and `.5` depending on it, sent to
  docx4j-portfolio-9e.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-16, 10:30 (AEDT). **On Jason's word ("do step 3; have phase 3 join the review"): plan step 3,
the design review of CR-096 phases 2 and 3, is DONE as `fop/CR-103` (design, nothing built;
`docs/developer/change-requests/CR-103-local-wrap.md`). The 14 decisions in its §9 are Jason's.**
- **The process:**
  - a drafting agent's draft, its cites checked here, aa93c473d;
  - an independent read-only review by a Fable agent that didn't write it (`CR-103-review-fable.md`, 41cc13cd5):
    build with changes, 0 blockers, 5 major, 11 minor;
  - revised at 180328776, every finding checked against the code before it was taken (15 taken, 1 in part).
- **The majors:**
  - the registration walk stops at a cell;
  - every `fox:wrap` container in a cell is kept off the page's registry and the page-sequence's flag (today's fault);
  - the cap's page height comes from the page-sequence, not a cell's stack limit (0 in a nested table: 5936);
  - fixed region shapes are out of the first build;
  - a region's pass 1 is a collection on recreated managers, not CR-018's layout.
- **Sizes:** phase 2 is 13 to 20 days with both-sided segments; phase 3 is 8.5 to 14. Recommended:
  - phase 2 under CR-103 on `2.12-docx4j.6`, after `.5` ships;
  - phase 3 its own CR, item 114 not reopened until docx4j trials 3cccdeb956 and 689964b1d8 on released capabilities;
  - Word probes P1, P9 and P10 before phase 2.
- **The registry:** `fop/CR-103` proposed (portfolio 7646b6c); its doc field and a baseline at 180328776 were sent to
  docx4j-portfolio-9e.
- **docx4j's side:**
  - the fs118 rule (in-cell floating tables with under 18pt of room, Word's round celltable1) is gating there;
  - 1d80defeab is docx4j's now;
  - 28edf41599 and 3cccdeb956 need docx4j's step-2 marking first.
- `.5` is local past origin's dd3c3c2a6 (CR-102's merge and the CR-103 docs); the push is Jason's.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-16, 08:55 (AEDT). **On Jason's word ("merge"): `fop/CR-102` (CR-096 phase 1's remaining items: a
kept drawing moved up no further than its anchor's first line) is MERGED to `2.12-docx4j.5` at b2cfbe5a5 (a merge
commit), record 225e70ce7. Plan step 1 is finished in the fork. `.5` holds CR-098 to CR-102, 54 capabilities (CR-102
adds none); it's local past origin's dd3c3c2a6, and the push is Jason's.**
- **The merged head:** CI's command on r7910 4544/0, checkstyle 0, spotbugs 0; its core jar r162's in all 2849 entries.
  **x856/x857 (default) and x858/x859 (narrow on) on r162 are the fork's baselines** (CR-102 §3.1, §3.2). The worktree
  `../fop-cr102-wt` is removed; the branch is kept, local.
- **Recorded:**
  - the registry: done, re-baselined at 225e70ce7, `.5` retitled "CR-098 to CR-102", still proposed (portfolio
    ac39e6d);
  - Enterprise §6.6 item 8 by docx4j-76 (f48337d): the workaround's condition is met in the fork, unreleased.
- **Next, per Jason's plan:**
  - step 2, CR-096 §8's docx4j-only list, is docx4j-76's;
  - step 3, phase 2's design review, isn't ordered;
  - step 4 is `.5`'s release;
  - step 5, docx4j's move to `.5`, turns `narrowBoxAsObstacle` on.
- **Found, not built:** 2823's pages 10 and 11 print a header Word's lack (page-master-by-content); CR-024's deferral
  where no legal break precedes the holder (CR-102 §3).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-16, 08:20 (AEDT). **Jason's plan (2026-12-16, relayed by docx4j-76: "push, then start plan step 1; instruct the
fork please"):**
1. the fork finishes CR-096 phase 1 on `.5`;
2. docx4j does CR-096 §8's docx4j-only list;
3. CR-096 phase 2 gets a design review, not yet ordered;
4. `.5` is released, at the end, not after phase 1;
5. docx4j moves to `.5` and turns `narrowBoxAsObstacle` on;
6. docx4j 17.3.9.

`.5` was PUSHED on Jason's word here ("push"): origin at dd3c3c2a6, CI green (run 49637833864). This note's commit is
local past it.
- **`fop/CR-102`** (phase 1's remaining items, one CR; docx4j-76 agreed, no CR-103) is BUILT and at docx4j-76's gate:
  - branch `CR-102-keep-below-first-line`, worktree `../fop-cr102-wt`, code e1665430f, docs d71f1e05e;
  - drop r162 (`~/fop-renderers/r162-CR-102-e1665430f/`, core sha256 f196a53a...; r7910 `~/cp/r162/`);
  - CI 4544/0.
- **What CR-102 does:** under keep-on-page body, a drawing is moved up no further than its anchor's first line. If
  that isn't enough, the paragraph goes to the next page, except a page's first paragraph, where the box stays. This
  is Word's rounds footslack1 and footslack2, Mac and Windows, docx4j 3394932f7 and 07d0e1867. A kept drawing whose
  anchor's first line lies past the foot goes with its paragraph.
- **Fixes:** 11783 (the only down with `narrowBoxAsObstacle` on) and 2823. F4's plain-XSL test is added.
  559dcf675c's title is docx4j's (fixed there, gating).
- **The pre-check on r7910:** default form 555/556 the same (11875 by time); narrow 553, plus 11783, 2823 and 11875.
- **GATED PASS by docx4j-76** (CR-102 §3.1, e024ba7c4):
  - control x856/x857 on r162: 0 changed, events equal;
  - candidate x858/x859: no down, 11783 to 0.7455 (the default form's), 2823 to Word's 11 pages;
  - narrow on against off on r162: no down anywhere.
  **x856/x857 and x858/x859 on r162 are the branch's baselines. The merge is Jason's**: a merge commit of
  `CR-102-keep-below-first-line` into `.5`, which has moved on (CLAUDE.md only).
- **At the merge:** CR-102's head block (merged, Registry done), the `.5` note's gate line and title, the registry's
  done with the doc path and a re-baseline (registered in_progress, portfolio 217c87f; `.5` depends on it).
- **Found, not built:** 2823's pages 10 and 11 print a header Word's lack (12.2pt low, both forms;
  page-master-by-content); CR-024's deferral with no legal break before the holder (CR-102 §3).
- Tools: `~/fop-session-tools/2026-12-16-cr102/`. r7910 runs go to `/data/fidelity/fork/`.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-16, 06:01. **On Jason's word ("merge"): `fop/CR-101` (F2 to F5, the anchored band's limits from
CR-100's gate) is MERGED to `2.12-docx4j.5` at e30cb7802 (a merge commit); record commit after it. `.5` holds CR-098 to
CR-101, 54 capabilities (CR-101 adds none); local past origin's 14645b9ab, the push Jason's.**
- **The merged head:** CI's command on r7910 4540/0, checkstyle 0, spotbugs 0; its core jar r161's in all 2849 entries.
  **x836/x837 on r161 are the fork's baselines** (CR-101 §3.1, §3.2). The worktree `../fop-cr101-wt` is removed; the
  branch is kept, local.
- **Recorded:** CR-101's head block (merged, Registry done), §3.2; the `.5` note's CR-101 gate lines. The registry's
  done with a re-baseline goes to docx4j-portfolio-9e (applied, portfolio 81fbd79). **Enterprise §6.6 item 8's line is
  in, written by docx4j-76 (Enterprise ae74992):** CR-099 to CR-101 as CR-096 phase 1, and docx4j's workaround
  `narrowBoxAsObstacle` (off by default). With docx4j df790af05 (relative size, autofit boxes shrunk to their text, a
  wrapped box past the paper moved onto it; unpushed there), the gates x850 on Central `.4` and x840/x842 on r161 passed.
  Turning the property on now loses only 11783 (x842 against x840), so laying 11783 out as Word does is what lets docx4j
  turn it on by default.
- **Open, not ordered (Jason's):** 2823 (F2's case none of the fixes reaches); 11783's line match with narrow
  marking; 559dcf675c's title set in segments beside its drawing; a plain-XSL test of F4; Word's VML offset (not
  taken); item 126's fix; CR-096 phases 2 to 6; the push and release of `.5`.
- `2.12-docx4j.5-SNAPSHOT` in ~/.m2 is still Jason's install at c4dae2ff5 (r157's classes); docx4j stays on `.4`, so no
  re-install is owed.
- **r7910's disk (Jason, 2026-12-16, relayed by docx4j-76 after its root drive filled during gate x844):** "Each run
  should clean up after itself!"; "Scoreboards, events, timings, class lists and logs move to the other drive"
  (`/data`). The fork's records, class lists and logs, and the fs9 baseline r161, are now under
  `/data/fidelity/fork/`, linked from their old `~/fork/` paths. fs9 r159's FOs and PDFs are deleted, its logs kept.
  From now on, fs9 runs write to `/data/fidelity/fork/fs9/rNNN`, and `~/fork/fs9/clean-run.sh` deletes the older run's
  FOs and PDFs after each comparison. `rci.sh` copies the jars to `~/fork/ci/jars`, so take a drop from there, and
  then removes every `target/`. The fork's old drops in `~/cp` (all but r161) are under `/data/fidelity/fork/cp`, linked
  from `~/cp/rNNN` (docx4j-76: its class sets name only r161 and v4). Memory `r7910-offload-machine`.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 21:45. **CR-100's gates are in: the control PASSED (x824/x825), and docx4j's phase-1 side PASSED
on its second round (x830/x831, docx4j 3296c0c7d, marking only bands that clear the column). x830/x831 on r157 are
the fork's baselines (CR-100 §6, 8dca7c17b).** Round 1 (x826, every band marked) found five renderer limits, F1 to F5.
- **F1, built, at docx4j-76's gate:** a kept band moved up over its paragraph's first line takes the paragraph on
  whatever its width (CR-100 §7.1). Branch `CR-100-anchor-in-narrow-band`, worktree `../fop-cr100b-wt`, code 1ce48185b,
  docs to 518f08d0b. CI 4537/0; drop r158 (core sha256 caaeac73...; r7910 `~/cp/r158/`); fs9 r158 against r157 the
  same but the times. Its merge is Jason's.
- **F2 to F4 reproduced, not traced or built** (CR-100 §7.2): a band armed where its holder first lay (561; not
  CR-100's alone), an empty holder's line between side-by-side bands (11783), lines over stacked bands
  (49fe5bd42a). F5 wants docx4j-76's Word probe.
- **F1 MERGED** to `.5` at a32a51fc8 on Jason's word ("merge"): r158 gated pass (x832/x833 0 changed; the narrow
  candidate x834/x835 no down). Merged head CI 4537/0, core jar r158's. **x832/x833 on r158 are the fork's
  baselines.** Worktree removed, branch kept.
- **`fop/CR-101` (F2 to F5, ordered by Jason here: "now fix F2 to F5") is BUILT**, branch `CR-101-anchored-band-limits`,
  worktree `../fop-cr101-wt`, head 732272356 (code to 1edc78ce5; CR-101 §2 the traces, §3 as built). F2 to F4 traced
  by three forks (`~/fop-session-tools/2026-12-15-cr101/`), combined here; F5 from docx4j-76's Word round phase1b (a
  moved box ends on the foot itself, its distance below falling past). CI 4540/0. fs9 r159 found 4253 (F4's hand-over
  kept a fixed box's band; now word bands only). Drop r161 (core 4ca42d72...), fs9 against r159 the same but the times
  and 4253 (back to r158's); 719 and 11256's pictures to Word's places from their paragraphs (CR-101 §3, 11d18eb68).
  **GATED by docx4j-76** (CR-101 §3.1, 08b40e8be): control x836/x837 (f43f6ef305 up; 559dcf675c a mixed down, read here:
  r158's line past the foot no longer covering an older 18pt title-segments difference); candidate x838/x839 no down,
  seven up. x836/x837 on r161 the branch's baselines. **The merge is Jason's.** Open:
  2823 (F2(c)), a plain-XSL F4 test, Word's VML offset (not taken).
- **`2.12-docx4j.5-SNAPSHOT` is in ~/.m2** (Jason's install at c4dae2ff5; its core r157's classes, the manifest only
  differing; sha256 eb168930...). docx4j then reverted its move to the snapshot on Jason's word there ("revert it and
  stay on .4", 7f07579a6), so nothing depends on it; no re-install is owed after r158 merges.
- r7910 keeps fs9 r157 and r158.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 20:00. **On Jason's word ("do the merges"): `fop/CR-099` and `fop/CR-100` are MERGED to
`2.12-docx4j.5`, each by a merge commit: CR-099 at becbdd9e5, then CR-100 at ea5e8a1eb; record 7b1da45c2. CR-100 was
merged before docx4j-76's gate came back. The main tree is on `2.12-docx4j.5`, which holds CR-098 to CR-100 and 54
capabilities; local past origin's 14645b9ab, the push Jason's.**
- **The merged head:** CI on r7910 4535/0; its core jar is r157's in all 2849 entries, so docx4j-76's gates on r157 are
  the head's. The worktrees `../fop-cr099-wt` and `../fop-cr100-wt` are removed; the branches are kept, local.
- **The control PASSED** (docx4j-76): x824/x825 on r157 against x822/x823, 0 changed in every set, events equal.
  **x824/x825 on r157 are the fork's baselines.**
- **Waiting on docx4j-76:**
  - the candidate: docx4j's phase-1 side (the marker by mode, `wideBoxAsObstacle` on under the capability, P2's fix in
    the trial's wide text-box branch, its three trial items), being built in its worktree on Jason's word there.
  - Record both in CR-100 §6, its body, not the head block, and in the `.5` note's CR-100 gate lines. Add an Enterprise
    §6.6 line (items 8 and 123's float cases) only from the candidate's reading.
- **Registry:** sent to docx4j-portfolio-9e: CR-099 and CR-100 done, CR-096 in_progress (its head block now says phases
  0a to 1 done), `.5` "CR-098 to CR-100" with re-baselines at 7b1da45c2.
- Still Jason's: item 126's fix; CR-096's phases 2 to 6; the push of `.5`.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 16:05. **`fop/CR-099` is GATED PASS by docx4j-76 on drop r156 (x822/x823 against x820/x821:
every scoreboard the same; events fewer in five documents, overflow warnings from breakings the eager re-read threw
away; the timing acceptance met, the narrow a1 300 pages 27.3s to 4.1s, 1.19 times plain; CR-099 §12.1 at 6ef3d44ba).
Not merged: the merge of `CR-099-reread-on-demand` into `2.12-docx4j.5` is Jason's. **x822/x823 on r156 are the
baselines** for CR-100's control gate; docx4j's own stays x820/x821 until a release carries CR-099.**
- **`fop/CR-100`** (CR-096 phase 1): rebased on CR-099's head (293cf45b4; code fe05e8532), CI 4535/0 on r7910, drop
  r157 (`~/fop-renderers/r157-CR-100-7ac7c3a1e/`, core sha256 7e20ffb9...; the code the same after the rebase).
  fs9 r157 against r156 running; then the control gate against x822/x823. The candidate gate needs docx4j writing
  `docx4j:keep-on-page` with `wideBoxAsObstacle`, CR-096 phase 1's docx4j side, which docx4j-76 puts to Jason.
- At the merges (Jason's; CR-099 first, then CR-100, each a merge commit or fast-forward): the head blocks (merged,
  Registry done), the `.5` release note's lines, the registry's done with re-baselines (CR-099's and CR-100's docs on
  `.5` change), CR-096's Status (phases 0c and 1 done).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 15:20. **Under Jason's standing order ("ok push .5 now then let CR-099 run through its review
and build, with phase 1 after it. don't stop to ask me anything unless absolutely necessary"; memory
`standing-order-cr099-phase1`): `fop/CR-099` and `fop/CR-100` are BUILT, each on its own branch, neither gated nor
merged. The merges are Jason's, CR-099's first. The main tree is on `2.12-docx4j.5`.**
- **`fop/CR-099`** (CR-096 phase 0c, design D plus the registry index): branch `CR-099-reread-on-demand`, worktree
  `../fop-cr099-wt`, head 026bc8825 (§12 as built at 2fd347e9c).
  - narrow-300 0.47s against 8.86s eager; narrow-600 0.95s against 35.9s.
  - fs9 found two history defects that eager re-reads expose, both in Word mode's leaders, and both fixed on the
    branch: a fixed tab's leader area not put back (e1a6992c9, `fop/CR-024` §13.10), and every leader built from the
    last breaking's area (026bc8825). Against r153 that leaves only leader areas in the text layer.
  - **Drop r156** (`~/fop-renderers/r156-CR-099-026bc8825/`, core sha256 27675c10...; r7910 `~/cp/r156/`): CI 4526/0.
    fs9 D on and D off running on r7910 (04:14 UTC). If on = off, and against r153 only leaders, hand it to
    docx4j-76's control gate against **x820/x821** (docx4j's baseline since its P2 fix fbbb4be81), with the timing
    runs. Then record §12's gate line.
- **`fop/CR-100`** (CR-096 phase 1, `docx4j:keep-on-page` body|paper, capability 54; design 0a7220649, as built §6):
  branch `CR-100-keep-on-page`, stacked on CR-099's, worktree `../fop-cr100-wt`, code 079d6827c.
  - round phase1 1947 to 2266 of 2531; §14's trial 1106 to 1327 of 1349.
  - Next: its CI, a drop, fs9, then docx4j-76's gate (the control, then docx4j writing the marker with
    `wideBoxAsObstacle`).
- **Also today:**
  - CR-096 §15 (round phase1, both Words agree) at 8efc04a33;
  - Enterprise §6.6 item 126 (c647e33): a crash in `.2` to `.4` with unmarked anchored `fox:wrap` pairs, found
    building CR-099, not its; a fix is Jason's to order;
  - P2 traced: docx4j stepped a marked drawing's offset back twice; docx4j's to fix, done at fbbb4be81.
- **Registry:** CR-100 in_progress, CR-099's notes (portfolio 5687cb2). `.5` is local past 14645b9ab; its push is
  Jason's.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 12:57. **NEXT: `fop/CR-099` (CR-096 phase 0c), ORDERED by Jason here: "CR-099 decisions 1 to 6
as recommended. 7: don't bother." (CR-099 §7.1, aae32303f).** Design D (the re-read collected on demand as the walk
reads it), the registry index as its last commit, the first build's scope of §4.1, a system-property switch kept.
- **Now:** decision 5, the read-only Fable review, running (an agent with model fable; its file
  `~/fop-session-tools/2026-12-15-cr099-0c/review-fable.md`). Read it, take each point against the code, record it as
  CR-099 §11 with what changes, then build.
- **The build:** a branch `CR-099-reread-on-demand` from `.5` in a worktree (as CR-098); the equality runs of §4.8
  (D on and off: the layout tests, fs9 on r7910, the 0b reproducer, docx4j-76's probes) before a drop; CI on r7910;
  then docx4j-76's control gate (0 movers expected) and the timing runs (CR-093 §10's documents and the 0b reproducer,
  100/200/300 pages, against §6.1's 1.5 times the plain run). The merge is Jason's.
- **CR-099 §2.5** (39920e12b): Jason asked "what if the font size was 6points or even 3 points?"; the walk's reach is
  a height, about a page a pass and half a page past the edge, at 12, 6 and 3pt (86, 174, 348 elements a page).
- Registry: CR-099 in_progress with a re-baseline, sent to docx4j-portfolio-9e. `.5` is local; its push is Jason's.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 12:47. **On Jason's word ("merge then close GitHub issue 1"): `fop/CR-098` (item 124's
fault 2) is MERGED to `2.12-docx4j.5` at 70a627df0 (a merge commit); record commit after it.** The merged head: CI on
r7910 4520/0, its core jar equal to r153's in every entry. **x816/x817 on r153 are the fork's baselines.** Enterprise
§6.6 item 124 closed in the fork (that file alone, with this record); plutext/xmlgraphics-fop issue 1 closed with a
comment; the registry's done, with the doc field and a re-baseline, to docx4j-portfolio-9e. The worktree
`../fop-cr098-wt` is removed; the branch is kept, local. `.5` holds CR-098; local, the push Jason's. Still Jason's: CR-099's
decisions (its §7), CR-096 phase 1, the push of `.5`. docx4j-76's read of `.4`'s Central jars and its pin commit go
into `.4`'s note header when they come.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 12:40. **`2.12-docx4j.4` is RELEASED** to Maven Central by Jason from the version commit
2935a3b75, verified here (68 files, 17 signatures good by C641C2A9AFA87A3B, the core's classes r152's byte for byte;
core sha256 5edb0aa0...), tagged `v2.12-docx4j.4` (annotated) and pushed by name on Jason's word ("push the tag"). The
record is on `.5` (661a8eb63: the `.4` note closed, the eleventh release in the runbook, CR-070 to CR-091, CR-094 and
CR-095 marked released). The sha256s went to docx4j-76, whose read of the Central jars against x814/x815 and its pin
move are to come (then their lines into the `.4` note's header). Registry: `fop/release-2.12-docx4j.4` done and the 24
head blocks re-baselined, sent to docx4j-portfolio-9e. `fop/CR-098` stays GATED PASS, its merge Jason's (below).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 12:35. **On Jason's word ("fix Fault 2 and in parallel Write 0c's design"):
`fop/CR-098` (item 124's fault 2, issue 1) is GATED PASS by docx4j-76 on drop r153 (x816/x817 against x814/x815:
nothing moved but by the date; rq01 and rq21 to Word's lines; CR-098 §5.1 at 2f686cce8), not merged: the merge, a
merge commit or fast-forward of `2.12-docx4j.5` to `CR-098-band-foot-carry`, is Jason's. **x816/x817 on r153 are the
branch's baselines.** `fop/CR-099`
(CR-096 phase 0c's design) is WRITTEN, proposed, nothing built. The main tree is on `2.12-docx4j.5`; CR-098 is in the
worktree `../fop-cr098-wt`.**
- **`fop/CR-098`:** branch `CR-098-band-foot-carry`, cut from `.5` at 800d45d6e; code 85f76efa9, docs 537c9ee1a (the
  CR, the README row, the `.5` release note, which is created with it).
  - (a) an end edge at the last legal break whose content fits above the foot; (b) where none does, an end edge at the
    list's start, the list read again on the next page; (c) in page-sequences with obstacles, a restart counts the
    paragraph's earlier lines toward its orphans (`LineLayoutManager.LinesBeforePosition`).
  - Word's rq01, rq03, rq21 line for line through docx4j's managers; issue 1's cut fixed. `BandFootCarryTestCase` (six,
    both modes, all fail on r152); `BandPastFootTestCase`'s widows cases tightened to the body.
  - CI on r7910 4520/0, checkstyle 0, spotbugs 0. Drop r153 (`~/fop-renderers/r153-CR-098-85f76efa9/`, core sha256
    ac8aff53...; events and util r152's; r7910 `~/cp/r153/`). fs9 r153 against r152 (00:55:52 to 01:08:08 UTC): no
    line moved, the producer string and date fields only (CR-098 §5, 9a3db03a8). r7910 keeps fs9 r152 and r153.
  - Gated (§5.1). The merge is Jason's; `.5` has moved on since the cut (CLAUDE.md and CR-099 commits only), so a
    merge commit, or a rebase of the branch onto `.5` and a fast-forward. At the merge: CR-098's head block,
    the `.5` note's gate line, Enterprise item 124's fault 2 closed in the fork (`git status` first), the registry's
    done, issue 1 closed on GitHub (Jason's word).
  - Tools: `~/fop-session-tools/2026-12-15-cr098/` (cuts, `foot.py`, `runfo.sh`, `tc/` for the test shapes).
- **`fop/CR-099`** (e78d45de7): design D, the re-read collected on demand, the index as its last commit; 9 to 13 days,
  after CR-098; seven decisions for Jason (§7), a Fable review first. Written by a forked agent, reviewed here.
- **Registry** (portfolio a582b3b): CR-098 in_progress, CR-099 proposed, CR-096's notes, `fop/release-2.12-docx4j.5`
  proposed. A COLR CR, if ordered, is `fop/CR-100`.
- **`.4`:** Central still 404 at 11:53. When Jason says it is out: verify, tag, sha256s to docx4j-76, registry done,
  and the `.4` record on `.5`.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 10:40. **Work is on `2.12-docx4j.5` (`2.12-docx4j.5-SNAPSHOT`), cut by Jason from the `.4`
version commit 2935a3b75 while Central was still publishing `.4`. Its first commit moves the `revision`, the `<scm>`
lines, CI's lists, the README and this file's branch rules to `.5`; local until Jason pushes it.**
- **`.4`'s release:**
  - Pushed on Jason's word ("push") at ec5002ee2, CI green (run 49413652363).
  - The version commit 2935a3b75, on his word ("go"), CI green (run 49415316920).
  - Jason's deploy is in progress.
  - Once Central serves it, still to do:
    - verify the files (as `.3`'s, `docs/developer/releasing.md`);
    - make the annotated tag `v2.12-docx4j.4` at 2935a3b75, pushed by name on Jason's word;
    - send the coordinates and sha256s to docx4j-76, which then gates against x814/x815;
    - send the registry's done to docx4j-portfolio-9e;
    - close `.4`'s note here, record the eleventh release in the runbook, mark CR-070 to CR-095 released, and add
      `.4` to README's Released line.
- **CR-096:** docx4j-76's phase-1 trial (its message of 2026-12-15) goes in as §14 on this branch. Phase 1's
  preconditions still open: item 124's fault 2 (issue 1) and the bound (0c). Phase 1, 0c and the index are Jason's.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 09:50. **RELEASING `2.12-docx4j.4`: Jason's word, relayed by docx4j-76 ("ok let's Release
2.12-docx4j.4 - tell the fork"). The local preparation is done; the push, the version commit's push, the deploy and
the tag wait on Jason's word in this session (asked).**
- **The branch:** 235 commits past origin's 661fbfeae, with no code change since the gated merge ae646549d. The
  release note is complete (53 capabilities, `.3`'s 41 plus 12). The `<scm>` lines and CI's lists already name `.4`.
- **The unsigned release build** at `-Drevision=2.12-docx4j.4` ran in portfolio's slot, 09:46:20 to 09:46:50, exit 0,
  lowest MemAvailable 12,257 MB.
  - Four modules, each with its main, sources and javadoc jars. Every `.flattened-pom.xml` has 0 `revision`.
  - The core's 2842 entries are r152's byte for byte but the manifest and the two `maven/` poms; events and util
    differ in their `maven/` poms only.
  - `Docx4jFop.version()` 2.12-docx4j.4, 53 capabilities, `APACHE_FOP_LINE` 2.12.
  - Tools: `~/fop-session-tools/2026-12-15-release-4/` (`jarcmp.py`, `relbuild.log`).
- **Next, on Jason's word:**
  - push `.4`; CI green;
  - the version commit (`revision` only) and its push; CI green;
  - Jason's deploy (`docs/developer/releasing.md`, key C641C2A9AFA87A3B);
  - verify from Central, the annotated tag `v2.12-docx4j.4` pushed by name;
  - the sha256s to docx4j-76, which then moves `fo.renderer.version` and commits its held `.4` items, and gates
    against x814/x815;
  - the registry's done to docx4j-portfolio-9e;
  - cut `2.12-docx4j.5`, closing the note there.
- **docx4j's side (docx4j-76):** `FopCapabilities` lacks only `exact-advances`, which comes with its CR-090 patch.
  `BUILT_FOR_LINE` is unchanged. CR-085's paint-grid writer is already committed (13550dffc). CR-086's t2p fixtures
  come in with its held items.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 09:35. **`fop/CR-096` phase 0b's profile is DONE (CR-096 §13): the re-read dominates, so the
index alone can't meet §6.1's acceptance and the bound is 0c. The index is NOT built and `fop/CR-098` is not opened;
what follows is Jason's. Nothing is running or owed; the main tree is on `2.12-docx4j.4`.**
- **The reproducer:** plain XSL through FOP's own layout (CR-093 §10's documents as FO), in
  `~/fop-session-tools/2026-12-15-cr096-0b/` (`gen.py`, `TimeFo`, `CountFo`, `jfrcat.py`, `jfrsum.py`; `cp-r152.txt`
  for FOP alone, `cp-fs9-r152.txt` for docx4j's harness). The square law holds there: narrow 1.10, 3.91, 8.86 and
  35.88s at 100, 200, 300 and 600 pages against 0.11 to 0.76s plain; wide 0.57 to 15.96s.
- **The profile (JFR):** the re-read after each edge (`handleFloatLayout`'s `getNextBlockList`) is 83 to 95% at
  every size, both shapes, and 95% of FOP's layout under docx4j (narrow-300.docx through fs9 on r152). narrow-300
  takes 601 passes and collects 7.9M elements against 26k plain; every paragraph's lines are broken again and every
  `fox:wrap` container laid out again each pass. The registry is 1.4 to 5.8% in all, and most of that
  (`deferUnreadAnchoredBands`' walk) is the re-read's reach, not the registry's size.
- **Put to Jason:** the index now, alone (1 to 2 days with its gate, for at most a few per cent), or with 0c, or after
  it; and whether to order 0c's design (a CR of its own; §13 says what a pass redoes, and estimates a two-page window
  at about 1.3 times the plain run for narrow-300).
- The registry entry is unchanged (proposed); no notes update sent. docx4j-76 told of §13 (an FYI; nothing asked).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 09:01. **NEXT: `fop/CR-096` phase 0b, ORDERED by Jason here on 2026-12-15 ("do CR-096 phase
0b"). Nothing else is running or owed; the main tree is on `2.12-docx4j.4`, clean.**
- **What phase 0b is** (CR-096 §5's table, §6.1; read both first, and CR-093 §9 finding 2 and §10):
  - profile the cost of body obstacles, to find which term dominates;
  - index `ObstacleRegistry` by holder, with a count of pending obstacles.
  The two terms to tell apart:
  - **the re-read:** each edge ends the pass (`AbstractBreaker.doLayout`), and `PageBreaker.handleFloatLayout` reads the
    flow again to its end, breaking every paragraph again;
  - **the registry's linear scans:** `register`, `hasPending` and `firstHeldBy`. `armObstacleHeldBy` runs for every box
    (`PageBreakingAlgorithm` 760, 961).
- **The measure to reproduce:** CR-093 §10, docx4j-76's on r147. With a body obstacle on every page, docx to PDF, the
  median of three: 100, 200 and 300 pages take 0.99, 1.94 and 3.15s plain; 2.49, 7.09 and 14.64s with a wide shape;
  3.92, 13.48 and 29.47s with a narrow one. That is about 0.13 to 0.29ms times pages squared.
  - Its inputs are docx4j-76's, probably `~/claude-scratch-archive/docx4j/regionobst2-20261214/` (the `a1-*`
    folders). Ask docx4j-76 for the exact files and runner.
  - Better still, make a plain-XSL reproducer in FOP's own layout (N pages, one `fox:wrap` container per page, wide and
    narrow), so the profile needs no docx4j. Check that it shows the same square law first.
  - Profile with JFR (`-XX:+FlightRecorder`, `jfr print`). Run heavy renders on r7910, wrapped in `timeout`.
- **Acceptance** (CR-096 §6.1): CR-093 §10's 100, 200 and 300 pages grow linearly, within 1.5 times the plain run.
  - The index alone, (ii), will meet that only if the registry's scans dominate.
  - If the profile shows the re-read dominates, the index won't get there, and the bound is 0c (the windowed re-read,
    its own CR, unsizable before 0b). Report that to Jason with the profile rather than stretching 0b into 0c.
- **How:**
  - The index is a code change, so it's a fork CR of its own: the next number, `fop/CR-098`. Its doc cites CR-096
    phase 0b.
  - Its own branch from `.4`, in a worktree, as CR-095 was. CI on r7910 (`~/fop-session-tools/ci-r7910/rci.sh`,
    `SRC=<worktree>`). A drop, r153. fs9 against r152 on r7910: keep two outputs, and tell docx4j-76 when runs start
    and end.
  - Then docx4j-76's gate against **x812/x813 on r152** (the baselines): 0 movers expected, since an index changes no
    decision. Add a timing run of the cost case on r152 and on r153.
  - Registry: send it to docx4j-portfolio-9e. A local Maven build asks it for a slot.
  - The merge is Jason's.
- **Today's state behind it** (the paragraph below has it in full):
  - `fop/CR-095` merged at ae646549d and gated on Linux and the Mac;
  - CR-096 §12 holds phase 0a's readings (both Words agree);
  - CR-097 (colour bitmap glyphs) is proposed;
  - still Jason's: a COLR CR or not, CR-095's JIRA, and `.4`'s release.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 08:17. **On Jason's word ("merge"): `fop/CR-095` (a font whose only Unicode cmap is the Unicode
platform's; Enterprise §6.6 item 125) is MERGED to `2.12-docx4j.4` at ae646549d (a merge commit); record commit after
it. `.4` holds CR-070 to CR-091, CR-094 and CR-095 (53 capabilities). The working tree is on `2.12-docx4j.4`.**
- **The merged head**, on r7910: CI 4514/0. Its core jar, from CI and from its unsigned release build, is equal to
  r152's entry for entry; events and util differ in the manifest only.
- **The gate:** docx4j-76's Linux gate x812/x813 on r152 against x808/x809 had 0 documents changed in 11 sets and
  events equal. **x812/x813 on r152 are the fork's baselines.**
- **The Mac bench render on r152** (docx4j-76, later the same morning): r152 draws as the experiment jar did, and
  against r151, 24 documents change to the right face with no page count changes (CR-095 §5.1). Item 125's Fork line
  has it.
- **Recorded:**
  - CR-095's head block (merged, Registry done) and the `.4` release note's gate lines;
  - Enterprise item 125 closed in the fork (76642bb);
  - the registry's done, with the doc field and a re-baseline, goes to docx4j-portfolio-9e.
  The worktree `../fop-cr095-wt` is removed; the branch is kept, local.
- **Open, Jason's:**
  - CR-095's JIRA (docx4j-76's draft) and an upstream branch;
  - `fop/CR-096` (Word-like floats) and `fop/CR-097` (colour bitmap glyphs), both proposed, with their decisions;
  - a COLR/CPAL CR, or not;
  - `.4`'s release, issue 1, CR-092 deferred, CR-093 not built.
  When `.4` is released, tell docx4j-76 (CR-090's held patch, LINE_MULTIPLE, the t2p fixtures).
- r7910 keeps fs9 r151 and r152.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-15, 07:38. **On Jason's word ("Build it"): `fop/CR-095` (a font whose only Unicode cmap is the
Unicode platform's, Enterprise §6.6 item 125) is BUILT and HANDED to docx4j-76's gate; not gated, not merged. Two CRs
are filed as proposed: `fop/CR-096` (Word-like floats) and `fop/CR-097` (colour bitmap glyphs). The main tree is on
`2.12-docx4j.4`.**
- **`fop/CR-095`:** from docx4j-76's report and patch (docx4j 6ca1141b4).
  - The fault: `OpenFont.readCMAP` refused a font with only (0,x) subtables, which covers 159 macOS faces (Helvetica,
    Geneva, Courier and others).
  - Branch `CR-095-unicode-platform-cmap` in worktree `../fop-cr095-wt`, cut from `.4` at 6fe9f9467. Code e8fe9704a
    and 8123d15cc, docs a39f3b46a.
  - No capability: docx4j asks the reader itself.
  - CI 4514/0 on r7910. Drop r152 (`~/fop-renderers/r152-CR-095-8123d15cc/`, core sha256 d0f25196...; r7910
    `~/cp/r152/`). fs9 r152 against r151 is the same but the times.
  - **The gate:** docx4j-76's, against x808/x809 on r151 (its baseline now: fs108, docx4j 39c946e1b), plus a Mac
    bench render.
  - sbix is left to the caller.
  - Upstream: Apache's too, with a JIRA drafted by docx4j-76. Filing is Jason's.
  - **The merge is Jason's.**
- **Enterprise §6.6 item 125** was added at c0537bc (that file alone).
- **Registry:** CR-095 in_progress, CR-096 and CR-097 proposed, and CR-093 now depends on CR-096 (portfolio 00bbc6a,
  2acf83d).
- **`fop/CR-096`** (053b3008b): a positioned float as Word lays it. It is docx4j-76's Fable-written design with an
  independent review, filed on Jason's word in docx4j-76's session ("file it, do the phase 0 Word probes and a review
  by an agent that didn't write it").
  - It is in phases; §9 holds twelve decisions for Jason.
  - The Word rounds floats0 and floats1 ran (both Words); their readings come from docx4j-76 as an amendment.
- **`fop/CR-097`** (715cfe229): sbix (Apple Color Emoji) and CBDT (Noto Color Emoji) glyphs drawn as pictures by
  glyph id, with invisible text under them in an empty-outline subset. Jason: "write a CR for drawing sbix bitmaps and
  Linux's Noto Color Emoji bitmap format".
  - Measured here: r152 refuses Noto Color Emoji ("'loca' table not found"); pdftotext and mutool drop an ActualText
    span that holds a picture and no glyphs.
  - Size: 6 to 9 days. Phase 0 (a Word for Mac probe, Apple Color Emoji's tables, the reach) is docx4j-76's, on
    Jason's word.
  - COLR/CPAL (Segoe UI Emoji) would be a CR of its own; whether to write it is Jason's.
- **r7910** keeps fs9 r151 and r152 (r150 removed). Its disk is 97% full (3.4 GB free), from others' data. docx4j-76
  has been told.
- Still Jason's, as before: `.4`'s release, issue 1 (item 124's fault 2), CR-092 deferred, CR-093 not built.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-14, 18:52. **On Jason's word ("merge"): `fop/CR-094` (a band crossing the body's foot ends at
it; Enterprise §6.6 item 124, fault 1) is MERGED to `2.12-docx4j.4` at 457d8e730 (a merge commit); record commit
after it. `.4` holds CR-070 to CR-091 and CR-094 (53 capabilities). The working tree is on `2.12-docx4j.4`.**
- **The merged head**, on r7910: CI 4511/0; its core jar from CI and from its unsigned release build equal to r151's
  entry for entry (events and util differ in the manifest only). Gated by docx4j-76 as r151: **x792/x793 on r151 are
  the fork's baselines** (ndb 4792f8c6c1 0.5732 to 0.9756, nothing else moved).
- **Recorded:** CR-094's head block (merged, Registry done), the `.4` release note's gate lines; Enterprise item 124's
  fault 1 closed in the fork (1e76278). The registry's done, with the doc field and baseline, goes to
  docx4j-portfolio-9e. The worktree `../fop-cr094-wt` is removed; the branch is kept, local.
- **Open:** item 124's fault 2 is plutext/xmlgraphics-fop issue 1 (a design, not ordered); `fop/CR-093` not built, on
  Jason's word; `fop/CR-092` deferred. When `.4` is released, tell docx4j-76 (CR-090's held patch, LINE_MULTIPLE, the
  t2p fixtures). The push, the version commit, the deploy and the tag are Jason's.
- r7910 keeps fs9 r150 and r151.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-14, 18:23. **On Jason's word ("lodge an issue for fault 2 at github, then fix fault 1", after
"look into item 124"): Enterprise §6.6 item 124's fault 2 is plutext/xmlgraphics-fop issue 1 (issues enabled on the
fork's repository for it), and fault 1 is BUILT as `fop/CR-094` and HANDED to docx4j-76's gate; not gated, not
merged. The main tree stays on `2.12-docx4j.4`.**
- **`fop/CR-094`** (a band crossing the body's foot ends at it): branch `CR-094-band-clipped-to-body` in worktree
  `../fop-cr094-wt`, cut from `.4` at e2498a856; code 368dc7d74, docs to 7dc32dd32. `PageBreaker.activeObstaclesAt`
  and `nextObstacleEventAfter` take a band's foot no lower than the body's. No capability, both modes.
  `BandPastFootTestCase` fails its four cases without it. CI 4511/0 on r7910; drop r151
  (`~/fop-renderers/r151-CR-094-368dc7d74/`, core sha256 b6f2cb2c...; r7910 `~/cp/r151/`), only `PageBreaker`
  differing from r150; fs9 r151 against r150 the same but the two times. **The gate:** docx4j-76's, against
  x790/x791 on r150 (its current baseline: fs100, docx4j 0e69db7bb). **The merge is Jason's.**
- **Registry:** `fop/CR-094` in_progress (portfolio 563e86d), with no doc field until the merge (tasks.py reads the
  main tree only).
- **Issue 1** (fault 2): where widows, orphans or keeps leave no legal break beside a band above the foot, that line is
  drawn up to a line's height past it. A design question, nothing built.
- r7910 keeps fs9 r150 and r151 (r142 removed).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-14, 17:24. **On Jason's word ("merge CR-090 and CR-091"): `fop/CR-091` and `fop/CR-090` are
MERGED to `2.12-docx4j.4`, each by a merge commit: CR-091 at d6e401267, then CR-090 at f77785682; record commit after
them. `.4` holds CR-070 to CR-091 (53 capabilities). The working tree is on `2.12-docx4j.4`.**
- **The merged head**, checked on r7910: CI 4507/0; drop r150 (`~/fop-renderers/r150-merge-090-091-f77785682/`, core
  sha256 e7a76410...; events and util r142's; r7910 `~/cp/r150/`), equal entry for entry to its unsigned release
  build; fs9 r150 against r142 as r148 (509 the same, 15 dates, the same 32 TOC documents, `tocx.py` 740/27). Gated as
  one by docx4j-76: **x788/x789 on r150, the fork's baselines** (x780's effect plus x784's, nothing else).
- **Recorded:** both head blocks (merged, Registry done), the `.4` release note's gate lines; Enterprise item 120
  closed in the fork (1340a5f). The registry's done with re-baselines goes to docx4j-portfolio-9e. The worktrees
  `../fop-cr090-wt` and `../fop-cr091-wt` are removed; the branches are kept, local.
- **docx4j's side of CR-090** (`WordWidthsLazyFont` implementing `ExactAdvances`) is held as a patch until a released
  renderer carries the interface: **when `.4` is released, tell docx4j-76** (also its LINE_MULTIPLE side and the t2p
  fixtures). The push, the version commit, the deploy and the tag are Jason's.
- **`fop/CR-093`** (region shapes as body obstacles, design B): not built, on Jason's word for now. Fable's review is
  §9 (build with changes; a simpler route by page-start edges). Word for Windows on both printers is as the Mac in
  regionobst. docx4j-76's r147 checks and round regionobst2 are in (to record in the CR): the edge restarts cost
  pages squared (300 pages with an obstacle a page 14.6 to 29.5s against 3.2s), and a body obstacle crossing the
  body's foot runs lines past it, losing text with widow control off (a defect in released renderers, for §6.6).
- **Enterprise §6.6 item 124** (that defect), traced on Jason's word ("look into item 124"), in every 2.12 release and
  in FOP's own layout too: the band isn't clipped to the body, so `continueBesideObstacles` opens a beside-list at
  the page's foot whose height the algorithm caps to 0, and 0 turns the float rules off. A clip sketch (overlay,
  `~/fop-session-tools/2026-12-14-item124/README.txt`) fixes the loss, rq03 as Word's, the corpus unchanged. Not
  built; the build is Jason's word, its gate docx4j-76's against x790/x791 on r150. Fault 2 (a line past the foot
  where keeps leave no break beside the band) needs a design.
- **`fop/CR-092`** deferred; Windows (both printers) as the Mac, §5.
- r7910 keeps fs9 r142 and r150.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-14, 16:52. **`.4` holds CR-070 to CR-089 (52 capabilities), merged and gated as one (x778/x779 on
r147, the fork's baselines). Two more are gated or at the gate, each in its own worktree; their merges are Jason's.**
- **`fop/CR-091`** (a table-of-contents entry's leader takes all its line's stretch; §6.6 item 120): **GATED PASS**,
  x780/x781 on r148 (`.4` merged into its branch at 136ec61f8; drop `~/fop-renderers/r148-CR-091-136ec61f8/`); TOC
  entries' text ends 745 lines nearer Word, 26 further. Worktree `../fop-cr091-wt`, head 8cbbaa7e2. **The merge is
  Jason's** (a merge commit onto `.4`).
- **`fop/CR-090`** (Word's compression cap on the font's exact advances, hook `exact-advances`, the 53rd): rebuilt on
  Jason's word to docx4j-76's round justcap (Word decides on exact advances, about half a millipoint over the cap none;
  `EXACT_CAP_TOLERANCE` 0.57, calibrated). The first build (a rounding bound) failed its corpus check and is §6 of its
  CR, now `CR-090-exact-advances.md`. Drop r149 (`~/fop-renderers/r149-CR-090-10ce53baa/`), CI 4504/0; justcap 96/96
  as Word with a scratch docx4j font; fs9 preview one mover, 3640 (a substitution case). **At docx4j-76's gate:**
  control x782/x783 equals x778/x779; candidate x784/x785 (docx4j implementing `ExactAdvances` in
  `WordWidthsLazyFont`) running. Worktree `../fop-cr090-wt`, head f93b70869.
- **`fop/CR-092`** (a page's foot with the lines' exact heights): PROPOSED, DEFERRED on Jason's word in docx4j-76's
  session; filed from its draft (48c0f08e8); §6.6 item 122. Nothing to build until ordered.
- **`fop/CR-093`** (a header's or footer's wrapped shape as an obstacle to the body on every page, CR-048's design B;
  capability `region-shape-obstacles`): PROPOSED, nothing built, filed from docx4j-76's spec (cc23cb288); §6.6 item
  123. docx4j's marking is merged behind the capability (c0417df9c). §8's decisions, the build first, are Jason's.
- **Enterprise §6.6:** items 120 (CR-091), 121 (CR-088, closed), 122 (CR-092) and 123 (CR-093) added today.
- **r7910:** CI and corpus runs there (`~/fop-session-tools/ci-r7910/rci.sh`, `SRC=<worktree>`); keep fs9 r142 (the
  base, which r147 equals but dates) and one other (now r149x). `tocx.py` (`~/fork/fs9/`) measures leader lines'
  text ends and first dots against Word.
- **When `.4` is released, tell docx4j-76** (its LINE_MULTIPLE side, the t2p fixtures).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-14, 13:06. **On Jason's word ("merge CR-088 and CR-089"): `fop/CR-088` and `fop/CR-089` are
MERGED to `2.12-docx4j.4`: a fast-forward to CR-088 (790ba4daf), then CR-089 merged on it (cd4378083); record commit
after it. The working tree is on `2.12-docx4j.4`.**
- **The merged head** is gated as one by docx4j-76: x778/x779 on r147 against r144, only CR-088's known effect;
  **x778/x779 on r147 are the fork's baselines.** (Each CR's own gate: CR-088 x772/x773 on r143, CR-089 x774/x775
  on r144.) Checked here on r7910:
  - CI 4501/0;
  - drop r147 (`~/fop-renderers/r147-merge-088-089-cd4378083/`, core sha256 81ee41f4...; events and util r142's; r7910
    `~/cp/r147/`), equal entry for entry to the merged head's unsigned release build (run on r7910);
  - fs9 r147 against r142: 540 the same, the 16 others dates.
- **`.4` holds CR-070 to CR-089**, 52 capabilities; local, past origin's 661fbfeae. The push, the version commit, the
  deploy and the tag are Jason's.
- **Enterprise §6.6:** item 120 (the TOC line's spaces, CR-091) at 3542bf0; item 121 (FOP's own underline and
  line-through formula, closed by CR-088) at 4134a01. Both agreed with docx4j-76.
- **`fop/CR-090` HELD** on Jason's word ("Ask for a Word probe first"). Its corpus check failed: 177 and 3640 went away
  from Word, lines 7 and 8 mpt over the cap taken, where Word takes dc5d0f4350's 0.5. Word seems to decide in device
  units. docx4j-76 is asked for a Word round either side of the cap (300 and 600 dpi devices, the Mac). Worktree
  `../fop-cr090-wt`.
- **`fop/CR-091`** (the TOC line's spaces): CI 4475/0, drop r146 (`~/fop-renderers/r146-CR-091-f47a5fdef/`); its fs9 run
  is next, then the hand-off (a renderer swap for docx4j-76). Worktree `../fop-cr091-wt`. It and CR-090 are cut from
  d52408130, so each needs a merge on today's `.4` when its turn comes.
- r7910 keeps fs9 r142 and r147.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-14, 12:16. **Four fork CRs are open, each on its own branch from `2.12-docx4j.4` at d52408130,
none merged. Three are in worktrees, so the main tree stays on CR-089.**
- **`fop/CR-088`** (docx4j CR-100 phase 7: change-lines, static repeats, Word's decoration rules; capabilities
  `anchor-lines`, `decoration-rules`): drop r143, **GATED clean** by docx4j-76 (x772/x773, CR-088 §5.1, 790ba4daf; one
  real2 down, 9838, read as docx4j's own, being checked). Worktree `../fop-cr088-wt`. **The merge is Jason's.**
- **`fop/CR-089`** (`docx4j:leader-grid`, a leader on the device's dots or none; a double border's parts on the paint
  grid; capability `leader-grid`): the main tree's branch, code 0c4b4d9df, docs to d54e0d18b. Drop r144 (CI 4483/0; fs9
  540 + 16 dates), **handed to docx4j-76's gate**. Registry ee6d29e.
- **`fop/CR-090`** (a justified line at Word's 25% cap within its widths' rounding; ndb dc5d0f4350; Jason: "Build after
  CR-089"): worktree `../fop-cr090-wt`, code 0882301b5 and 85ab194ad. Drop r145 (CI 4475/0). **fs9 running on r7910**;
  then the hand-off and its registry entry.
- **`fop/CR-091`** (a table-of-contents entry's leader takes all of its line's stretch; Enterprise §6.6 item 120, added
  at 3542bf0; Jason: "let's fix the table-of-contents style line issue"): worktree `../fop-cr091-wt`, code f47a5fdef.
  **CI running on r7910**; then its drop, fs9 and hand-off (a renderer swap for docx4j-76: nothing to write).
- **The merges:** the first to merge can fast-forward. The rest then need a merge or a rebase, with conflicts in
  `Docx4jFop`'s capability list and count, the README, the `.4` release note and the change notices. All Jason's word.
- **CI and corpus runs now go to r7910** (Jason's suggestion, via docx4j-76):
  - the runner is `~/fop-session-tools/ci-r7910/rci.sh <tag>`, with `SRC=<worktree>` for a worktree; it uses Maven
    3.9.16 in `~/fork/tools`, its own repository `~/fork/m2` and source `~/fork/ci/src`;
  - up to two heavy runs at once there, alongside docx4j-76's gates; tell it when a run starts;
  - a drop is the CI build's core jar, which matches this machine's byte for byte on unchanged sources;
  - keep only two fs9 outputs (now r142 and r145); watch the disk (about 20 GB free);
  - a local release build at a merge still asks docx4j-portfolio-9e for a slot.
- **Open, not built:** Word opens a leader's run up to a dot before the text's end where its grid allows; the fork opens
  it at the text's end (CR-089 §6).
- **When `.4` is released, tell docx4j-76:** it then commits its LINE_MULTIPLE side and CR-086's t2p fixtures.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-14, 05:55. **On Jason's word ("merge"): `fop/CR-087` (fs06: in static content, a block's lines wrap
around a positioned container marked fox:wrap; capability `static-content-wrap`, the 49th; Enterprise §6.6 item 119)
is MERGED to `2.12-docx4j.4` by fast-forward at 68aae0674, record 5e1b0bfc5, and joins `.4`.**
- The merged head's unsigned release build has jars equal to r142's, entry for entry. **x758 and x759 on r142 are the
  fork's baselines.** The working tree is on `2.12-docx4j.4`; the branch `CR-087-static-content-wrap` is kept, local.
- **`.4` holds CR-070 to CR-087**, all gated and merged, 49 capabilities; local, past origin's 661fbfeae. The push, the
  version commit, the deploy and the tag are Jason's (`docs/developer/releasing.md`).
- **Recorded:** Enterprise item 119 closed in the fork (8930acb); the registry's done, the re-baseline at 5e1b0bfc5 and
  `.4` "CR-070 to CR-087" with CR-087 in its depends_on (portfolio 3eab3db).
- **When `.4` is released, tell docx4j-76:** it then commits its LINE_MULTIPLE side (fop/CR-083's attribute, no
  capability) and CR-086's t2p fixtures, both held because docx4j's tests run against the released `.3`.
- The release build started at 6.83 GB, under the portfolio's 7 GB line (harmless, told; memory
  `memory-slot-before-corpus-run`). Wait for 7 GB before any Maven start.
- r7910 keeps my last two fs9 outputs (r141, r142); delete the older when the next drop's run starts.
- Also Jason's, as before: an upstream report of the XMLWhiteSpaceHandler defect.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-13, 23:00. **`fop/CR-087` (fs06: in static content, a block's lines wrap around a positioned
container marked fox:wrap; capability `static-content-wrap`, the 49th) is BUILT on Jason's standing order (about 22:05,
below) from docx4j-76's spec (docx4j CR-099 phase 6 step 2), and HANDED to docx4j-76's gate as drop r142; not gated,
not merged.** The working tree is on branch `CR-087-static-content-wrap`, cut from `2.12-docx4j.4` at 232b3e7f6
(tasks.py reads the doc from it).
- **The change:**
  - `BlockContainerLayoutManager.registerLinesObstacle` keeps an absolute container marked `fox:wrap="square"` in
    static content, held by a block-container child of an `fo:block`, on the block
    (`BlockLayoutManager.addLinesObstacle`); with no stated width it is as wide as its laid-out lines (`contentExtent`).
  - Word mode's greedy breaker narrows each line after the holder whose text crosses the band (`bandIntrusions`, each
    line's top from the committed lines' `wordLine`); its position carries the width and start.
- **Commits:** code dd8090d45, docs f79eeb6cb and e115b9db2. Drop r142: `~/fop-renderers/r142-CR-087-dd8090d45/`, core
  sha256 b529d2ff...; r7910 `~/cp/r142/`.
- **Measured:**
  - CI 4472/0;
  - docx4j-76's 23 frshapes FOs (`~/claude-scratch-archive/docx4j/frshapes-fo-for-fork/`): fs06 marked at Word's first
    line, three lines within 0.33pt; the other 22 as on r141;
  - fs9 on r7910 against r141: 554 of 556 the same (the two times).
- **Found:** Word's second line is beside the frame because the frame holds its paragraph's 8pt after. docx4j writes
  none; with it added by hand, every line breaks as Word's. Put to docx4j-76 (CR-087 §3).
- **Recorded:** registry `fop/CR-087` in_progress (portfolio 8fe72bc), docx4j/CR-099.6 depending on it (313f0e3).
  Enterprise §6.6 item 119 added at cd46ade (on docx4j-76's yes, that file alone); CR-087's head block still says
  "proposed", for the merge's record commit to change.
- **GATED by docx4j-76 on r142 (2026-12-14; CR-087 §5.1):** x758/x759 (docx4j's steps 1 and 2, f3742190a and
  8b3b1c884, on r142) against x756/x757 (on r141), and x760/x761 (step 3): events equal, probe sets unchanged, **no
  movers from the renderer** (three footer page-number frames, docx4j's step 1, the same on r141). The 23 frame probes
  within 0.33pt of Word's. Enterprise item 119's Gated line at 6b28ebc. **The merge is Jason's:** a fast-forward of
  `2.12-docx4j.4` to `CR-087-static-content-wrap`. **x758/x759 on r142 are the branch's baselines.**
- **At the merge (Jason's):** the head block (merged, Serves item 119, Registry done), the `.4` release note's gate
  line (the entry and the 49-capability line are in), item 119's merged line, the registry's done with a re-baseline and
  `.4` "CR-070 to CR-087".
- **r7910's disk:** on Jason's word ("remove your old output from the r7910", 2026-12-14 04:48) my superseded output
  is deleted: fs9 r119 to r139, g139, g140, the one-off renders, and the old harness's `out118` and `root`. Kept:
  `~/fork/fs9/r141` and `r142` (the current baselines), the scripts and classpath files; `~/cp/` (drops, shared with
  docx4j-76's class sets) untouched. 13 GB free (87%), from 1.9 GB. Keep only the last two fs9 outputs from here.
- **Tools:** `~/fop-session-tools/2026-12-13-cr087-build/` (`ov.sh`, `t.sh`, `runfo.sh`, `probecmp.py` for the probes
  against Word, `extents.py` for line extents).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-13, 22:00. **On Jason's word ("merge"): `fop/CR-086` (Word mode's auto leading on a picture's
line taken of the line's text; Enterprise §6.6 item 118) is MERGED to `2.12-docx4j.4` by fast-forward at e692a3274,
record 9fbe95603, and joins `.4`.**
- The merged head's unsigned release build has jars equal to r141's, entry for entry. **x754 and x755 on r141 are the
  fork's baselines.** The gate's two real3 downs (13383, 12630) were put to Jason and read as pagination (CR-086
  §5.1).
- The working tree is on `2.12-docx4j.4`; the branch `CR-086-picture-line-leading` is kept, local, at e692a3274.
- **`.4` holds CR-070 to CR-086**, all gated and merged, 48 capabilities; local, past origin's 661fbfeae. The push, the
  version commit, the deploy and the tag are Jason's (`docs/developer/releasing.md`).
- **Recorded:**
  - Enterprise item 118 closed in the fork (5a71d5e, committed here at docx4j-76's request, that file alone);
  - the registry: done with a re-baseline at 9fbe95603 and `.4` retitled "CR-070 to CR-086", CR-086 in its
    depends_on (portfolio 330cda0).
- docx4j needs no change for CR-086 (its workaround 1bb5708f2 stays unshipped, on Jason's word); its CR-085 paint-grid
  side is still uncommitted in docx4j-76's tree, held for Jason's word there.
- **Standing order (Jason, here, 2026-12-13 about 22:05):** "if the docx4j agent send you a spec for \"fs06: a long
  footer paragraph next to a wrap-around frame should have its first line narrowed, as Word draws it.\" please proceed
  to implement without waiting for any further word from me." So on docx4j-76's fs06 spec: read §6.6, then build it
  as a fork CR on its own branch through to docx4j-76's gate. The merge, a push and anything outward stay Jason's.
- **When `.4` is released, tell docx4j-76:** it holds the t2p fixtures (test and docx from 1bb5708f2, without the
  workaround code) for its move to a released `.4`, since docx4j builds against the released `.3` and they would fail
  there.
- Also Jason's, as before: an upstream report of the XMLWhiteSpaceHandler defect; r7910's disk cleanup (97% full; my
  fs9 outputs r127 to r137 hold about 4.9 GB).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-13, 21:15 (the gate's result added later). **`fop/CR-086` (Word mode's auto leading on a picture's line taken of the line's text,
not the picture; Enterprise §6.6 item 118) is BUILT on Jason's word through docx4j-76 (about 20:47: "don't ship the
docx4j workaround; instead send the fix to the FOP fork session and leave docx4j as it is until a fork jar with it
arrives") and HANDED to docx4j-76's gate as drop r141; not gated, not merged.** The working tree is on branch
`CR-086-picture-line-leading`, cut from `2.12-docx4j.4` at 72351b3a7 (tasks.py reads the doc from it).
- **The fix** (`WordLineLayoutManager.wordLine`, `multipliedBox`):
  - where a box whose bottom sits on the baseline raises a line above its text, the multiple is taken of the text's
    line;
  - where the line holds no text, of the block's own line;
  - docx4j's picture-only paragraphs (line-box == baseline) are left as they were. No capability.
- **Commits:** code cdf4dfc16, docs 3f26dc6e3 and 188d36c2e. Drop r141: `~/fop-renderers/r141-CR-086-cdf4dfc16/`, core
  sha256 1089aed5...; r7910 `~/cp/r141/`.
- **Measured:**
  - CI's command 4465/0 (portfolio's standing slots);
  - docx4j-76's six probe FOs within 0.16pt of Word's (`~/claude-scratch-archive/docx4j/t2p-fo-for-fork/`);
  - fs9 on r7910 against r139: 528 of 556 the same, the movers' lines on Word's page 13160 to 13284 (CR-086 §4).
- **Gated by docx4j-76** (x754/x755 on r141 against x752/x753 on r139, events equal; CR-086 §5.1): up 5743, 9454,
  5625 to 1.0000, 11257, 7320, two ndb; DOWN real3 13383 (-0.0046) and 12630 (-0.0006), so not a clean pass by the
  no-down rule. Read here page-independently (`gapcheck.py`): every line gap r141 changed in them is nearer Word's, 13
  of 13 over 11 documents; both were already off Word's pages on r139 (mean offsets 78 and 156pt, a page short), so
  the losses are pagination. **docx4j-76 puts the merge call to Jason**; it is his.
- **Recorded:** Enterprise item 118 (0a1a266, the gate at 86183da; committed here at docx4j-76's request, that file
  alone); registry `fop/CR-086` in_progress (portfolio 5956d70), not linked to `.4`.
- **At the merge (Jason's):** the head block (merged, Registry done), the `.4` release note's gate line (its entry is
  in), item 118's Gated and merged lines (`git status` first), the registry's done with a re-baseline, and `.4`'s
  title to "CR-070 to CR-086" if it joins `.4`.
- **Tools:** `~/fop-session-tools/2026-12-13-cr086-build/`:
  - `ov.sh`, `t.sh` (an overlay on r139, without `Docx4jFop`);
  - `runfo.sh` (RenderFo on a drop);
  - `pagecheck.py` (on r7910 too: each line on Word's page, and its offset; the measure for a vertical change, where
    `wordcheck.py` sees only line texts);
  - `gapcheck.py` (on r7910 too: consecutive lines' baseline gaps against Word's, whatever page they are on).
- r7910's disk is 97% full (3.3 GB free at 20:58). My old fs9 outputs r127 to r137 hold about 4.9 GB; the machine's
  cleanup policy is Jason's.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-13, 15:08. **On Jason's word ("Remove the sizes-only form then merge"): `fop/CR-085` (Word for
Mac's paint grid, capability `paint-grid`, the 48th) is MERGED to `2.12-docx4j.4` by fast-forward at 1cadcb9ae, record
193186a4a, and joins `.4`.**
- **The sizes form** (§7, r140's `"0.24pt sizes"`) was removed first (1cadcb9ae reverts 18e15d777's code). The merged
  code is r139's byte for byte, and the merged head's unsigned release build has jars equal to r139's, entry for entry.
- **x728 and x729 on r139 are the fork's baselines.** The working tree is on `2.12-docx4j.4`; the branch
  `CR-085-mac-paint-grid` is kept, local, at 1cadcb9ae.
- **`.4` holds CR-070 to CR-085**, all gated and merged, 48 capabilities; local, past origin's 661fbfeae. The push, the
  version commit, the deploy and the tag are Jason's (`docs/developer/releasing.md`).
- **Recorded:**
  - Enterprise §6.6 item 117, added and closed in the fork (Enterprise 1655930, by docx4j-76 from this session's text);
  - the registry: done, re-baselined at 193186a4a, `.4` retitled "CR-070 to CR-085" (portfolio 47e4976).
- **docx4j's side is uncommitted:** `docx4j:paint-grid` under target=mac (`LayoutMasterSetBuilder`,
  `FopCapabilities.PAINT_GRID`, the target rename) is in docx4j-76's tree, held for Jason's word there. The gates ran
  from that tree.
- **Open, the layout's, not ordered:** whether Word for Mac rounds a line's pitch to the grid (3ad98f3623, CR-085 §8).
- Also Jason's, as before: an upstream report of the XMLWhiteSpaceHandler defect.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-13, 14:25. **`fop/CR-085` is GATED by docx4j-76 on r139 and read here as a PASS (CR-085 §8,
05d45883d); not merged.** The merge is Jason's, and so is a decision put to him: remove the sizes form (§7, 18e15d777)
before the merge, since Jason judged the Windows experiment of little value and docx4j writes only `"0.24pt"`, under
target=mac.
- **The gate:**
  - x728/x729: no attribute, identical.
  - The Mac A/B on 999 documents: 71.84 to 72.17 (+0.33), clean +0.70; 584 up, 408 down.
- **The ten largest drops, read here:**
  - 5 are the bench's single-issue drift bonus flipping, with strict scores within ±0.3; over 758 documents the flips
    cancel, and the strict score alone is +0.40;
  - 2 are the scorer's alignment;
  - 3 are a line the layout put more than half a unit from Word's, which then snaps to the next unit, a pixel row off
    at 144 dpi.
  - None is the grid's sizes, glyph correction, rules or fills.
- **Tools:** `~/fop-session-tools/2026-12-13-cr085-build/drops/`:
  - `score1.py`, `align.py`, `rows.py`: the bench's scorer, run with `~/ndb_upstream_2612/.venv/bin/python`;
  - `gx.py`, `lines.py`, `sizes.py`, `pages.py`, `drift.py`, `strict.py`.
- **At the merge:** as in the paragraph below, with §8's gate line in the `.4` release note.
- **Also today:** an orphaned `python3 -` of mine on r7910 ran 2.5 hours after its ssh timed out; stopped. On r7910,
  wrap remote work in `timeout`.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-13, 12:42. **`fop/CR-085` (Word for Mac's paint grid) is BUILT on Jason's word ("build CR-085") and
HANDED to docx4j-76's gate; not gated, not merged.** It is on branch `CR-085-mac-paint-grid`, cut from `2.12-docx4j.4` at
41df0a555, and **the working tree is on it** (tasks.py reads the doc from it).
- **Commits:** code c251ba195, docs c8bcc4cad, corpus record 3f3ffa3a7.
- **The hook:** `docx4j:paint-grid="0.24pt"` on the master, capability `paint-grid`, the 48th.
- **The painting**, in `IFRenderer`, in content space before CR-082's transform:
  - sizes rounded half up, each glyph kept where it was painted;
  - baselines on the grid;
  - borders: the top or left edge to the nearest unit and the width TRUNCATED (Enterprise CR-001 batch 49);
  - fills, leaders and decorations on the grid;
  - a sub- or superscript keeps its size; anything scaled or rotated is left alone.
- **Drop r139:** `~/fop-renderers/r139-CR-085-c251ba195/`, core sha256 f518c4d4...; events and util are r138's. r7910
  has it at `~/cp/r139/`.
- **Measured:**
  - CI's command 4458/0, checkstyle 0, spotbugs 0 (portfolio's slot).
  - fs9 on r7910 against r138: 540 of 556 the same, 16 dates.
  - r138's 556 FOs with and without the attribute: text and pages the same; glyph x within 0.002pt, or 0.0041pt from
    mutool's floats; every baseline on the grid; off-grid paths only in docx4j's SVG shapes and rotated cells (CR-085
    §6).
- **The gate:** docx4j-76 has r139 and writes the attribute under its Mac target (its side being built).
  f0070fef24 is at 99.20 (from 86.9). The 1000-document Mac render against 71.52 is being scored on r7910.
- **At the merge (Jason's):** in the record commit:
  - the head block (merged, Registry done);
  - the `.4` release note's gate line (its entry and the 48-capability line are in);
  - Enterprise §6.6 item 117's text to docx4j-76, which holds the file.
  Then the registry's done with a re-baseline (docx4j-portfolio-9e re-baselined at c8bcc4cad, e6dadb2).
- **§7, the sizes-only form, BUILT on Jason's word ("yes", 12:00):** docx4j-76's request for a Windows experiment.
  - `docx4j:paint-grid="0.24pt sizes"`: sizes and glyph origins only; no new capability. Word for Windows rounds
    sizes to the grid, but its baselines are not on it.
  - Code 18e15d777, records ee326973d and ac8bf846c. Drop r140 (`~/fop-renderers/r140-CR-085-18e15d777/`, core
    sha256 0183cd6e...; r7910 `~/cp/r140/`), CI 4459/0.
  - r140 equals r139 on the 556 FOs without the attribute and with the full form. The sizes form moves no baseline or
    path. Handed to docx4j-76 for its experiment; the Mac gate on r139 holds for r140.
  - The merge takes both.
- **Learnt:**
  - Under docx4j the layout's font metrics are `WordWidthsLazyFont` (Word's widths, rounded at the size). The PDF
    advances by the embedded font's widths, so the glyph correction uses `IFRenderer.getTypeface`'s widths.
  - Run `mvn -B checkstyle:check` alone before CI's command.
  - Measure with the jar, or with an overlay without `Docx4jFop`. An overlay of it reports "development" and docx4j
    turns its hooks off; a baseline 3mpt off was that, not the change.
- **Tools:** `~/fop-session-tools/2026-12-13-cr085-build/` (README in its scripts' headers).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-13, 10:22 (commit time). **NEXT: build `fop/CR-085` (Word for Mac's 1/300-inch paint grid), ORDERED by Jason here
on 2026-12-13 ("build CR-085"), after its measurement and draft (ae5b8230a; read
`docs/developer/change-requests/CR-085-mac-paint-grid.md` first: §2 the measurements, §3 the design, §5 open).**
- **Steps:**
  1. Tell docx4j-portfolio-9e before switching branches; ask it for CI slots, since the standing ones ended with
     CR-083/084.
  2. Cut `CR-085-mac-paint-grid` from `2.12-docx4j.4`.
  3. Build text first (§3 items 1 to 3: sizes snapped half up, glyph origins kept, baselines snapped in content space
     before the paint transform), then rules, borders and fills (items 4 and 5).
  4. Add `docx4j:paint-grid` (on `fo:simple-page-master`, read as fop/CR-082's `paint-transform` is) and the
     capability `paint-grid`, the 48th.
  5. Run CI's command, make a drop (next r139), run fs9 on r7910 (it should be the same: no FO carries the attribute),
     and hand over to docx4j-76's gate: f0070fef24 to about 97, then a 1000-document Mac render against 71.52.
- **Rules learnt on CR-083/084:** prove a new attribute neutral on ordinary content before the hand-off. fs9 can't, so
  render docx4j-76's FOs with the attribute too. Bisect gate losers on the gate's own FOs (score/<run>/fop/).
- Tools `~/fop-session-tools/2026-12-13-macgrid/` (the measurers) and `~/fop-session-tools/2026-12-13-bench/` (runfo.sh,
  runat.sh, mvnwatch.sh with the lowest MemAvailable, lines.py, imgs.sh). The oracle and bench files are private: keep
  them out of repositories.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-13, 09:30. **On Jason's word ("merge"): `fop/CR-083` (docx4j:line-multiple) and `fop/CR-084` (a
page-anchored picture's holder kept with its line at a band's foot, its band armed on the page it lands on) are
MERGED to `2.12-docx4j.4` by fast-forward at 10feb6891, record cc3334b58, and join `.4`.** The merged head's unsigned
release build has jars equal to r138's, entry for entry. **x726 and x727 on r138 are the fork's baselines.** **The
working tree is on `2.12-docx4j.4`.**
- **`.4` holds CR-070 to CR-084**, all gated and merged, 47 capabilities (CR-083 and CR-084 add none); local, past
  origin's 661fbfeae. The push, the version commit, the deploy and the tag are Jason's (`docs/developer/releasing.md`).
- Enterprise §6.6 items 115 and 116 are committed by docx4j-76 (2a810ab); it adds "MERGED" to their Fork lines from the
  merge commit sent to it. docx4j commits its LINE_MULTIPLE side on Jason's word in its session.
- Registry: both done with re-baselines, `.4` "CR-070 to CR-084" (sent to docx4j-portfolio-9e).
- Also Jason's: an upstream report of the XMLWhiteSpaceHandler defect.
- **`fop/CR-085` (Word for Mac's 1/300-inch paint grid) is DRAFTED from measurements, not ordered** (ae5b8230a;
  registry proposed, portfolio 9f5931c). On docx4j-76's brief; Jason: "Measure first". Word for Mac paints text sizes
  (rounded to the nearest 0.24pt), baselines, rules, borders and shading on the grid, in content space before CR-082's
  scale; not line starts, not images. Design: `docx4j:paint-grid` on the master, capability `paint-grid`; 3 to 5 days.
  Building is Jason's word; then ask portfolio for CI slots. Tools `~/fop-session-tools/2026-12-13-macgrid/`.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-13, 09:00. **`fop/CR-083` and `fop/CR-084` are GATED PASS together on drop r138
(`~/fop-renderers/r138-CR-084-cd9a51a06/`, core sha256 457fd318...; docx4j-76's x726/x727, fs71 against x720/x721 on
r134). x726/x727 on r138 are the branch's baselines. Not merged: the merge, a fast-forward of `2.12-docx4j.4` to
`CR-084-holder-keep-band-foot` (which carries both; head 10ceb6eca or later), and whether they join `.4`, are Jason's.
The working tree is on that branch.**
- The road: r136 failed x722. CR-083 took a multiple below 1 as stated, and docx4j's rounding moved ordinary lines;
  CR-084 re-armed clearing bands page after page (e1047ee31c, 6 pages to 16). r137 failed x724 on a raised blank line
  (4571). r138 passed.
- CR-083's code is on `CR-083-line-multiple` (head 3aae96e54); its gate records (§8, head block) are only on the CR-084
  branch. A worktree `../fop-cr083-wt` holds the CR-083 branch; remove it after the merge.
- **At the merge**, in its record commit:
  - both head blocks (merged, Registry done);
  - the `.4` release note's gate lines and capability count (still 47: no capability);
  - Enterprise §6.6 items 115 and 116: their texts went to docx4j-76 on 2026-12-13, and their Fork lines want "MERGED".
  
  Then the registry's done with re-baselines, through docx4j-portfolio-9e. docx4j-76 commits docx4j's LINE_MULTIPLE side
  on Jason's word.
- Also Jason's: an upstream report of the XMLWhiteSpaceHandler defect; `.4`'s push and release.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-13, 06:25. **On Jason's word here ("Build both", 2026-12-13 05:43, after docx4j-76's CR-100 bench
briefs): `fop/CR-083` and `fop/CR-084` are BUILT, stacked, and handed to docx4j-76's gate; not gated, not merged. The
working tree is on `CR-084-holder-keep-band-foot` (tasks.py reads both docs from it).**
- **`fop/CR-083`** (branch `CR-083-line-multiple` from 47a9cb032; code afec102e0; drop r135): Word mode takes the auto
  multiple from `docx4j:line-multiple` (`WordLayoutElementMapping.LINE_MULTIPLE`), not line-height over line-box, which
  is wrong where docx4j sizes a block from a sub- or superscript run (bench 9082a99ee8, c5b63f5273, baselines 3.9pt
  high). No capability. CI 4446/0; fs9 on r7910 against r134 540 of 556 the same, 16 date fields. docx4j holds its
  constant's commit for the fork's.
- **`fop/CR-084`** (stacked; code 547217eab; drop r136 carries both): a page-anchored picture's holder goes with its
  line at a band's foot (the page-foot test reads past the holder, CR-038's rule at CR-036's test), and a page-relative
  obstacle armed for a page its holder doesn't land on is taken up again there (bench 30aaf19677). Known limit:
  the wrongly armed band still narrows the first page's lines (0.6pt there). CI 4449/0; fs9 against r135 554 of 556.
- Registry: both in_progress (portfolio 6c8cd40, cdc91e7, e12de95). Enterprise §6.6 items 115 and 116 proposed to
  docx4j-76; their text goes with the gates' results. CR-083's §5 corpus record is committed on the CR-084 branch
  (961ae3cfa): if CR-083 merges alone, cherry-pick it.
- Tools `~/fop-session-tools/2026-12-13-bench/`; standing CI slots from portfolio for both CRs (start and end lines with
  `date`'s times, counts, lowest MemAvailable).
- `.4` (CR-070 to CR-082) unchanged, local at 47a9cb032; its push and release are Jason's; the XMLWhiteSpaceHandler
  upstream report too.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-11, 22:30. **On Jason's word ("merge"): `fop/CR-082` (docx4j CR-100's comment balloons, Word's
markup page; capabilities `page-paint-transform`, `anchor-positions`, `page-overlays`, the 45th to 47th) is MERGED to
`2.12-docx4j.4` by fast-forward at 4fb2219bc, record 65bf59b97, and joins `.4`.** The merged head's unsigned release
build has jars equal to r134's, entry for entry. **x687 and x688 on r134 are the fork's baselines.** **The working tree
is on `2.12-docx4j.4`.**
- **Registry:** `fop/CR-082` done with a re-baseline at the record, `.4` to "CR-070 to CR-082" (sent to
  docx4j-portfolio-9e).
- **`.4` holds CR-070 to CR-082**, all gated and merged, 47 capabilities; local, past origin's 661fbfeae. The push, the
  version commit, the deploy and the tag are Jason's (`docs/developer/releasing.md`). Nothing is ordered.
- **Jason's, open:** an upstream report of the `XMLWhiteSpaceHandler` defect (CR-082 §14; Apache's, not sent).
  docx4j's phase 2b (listener, measuring layout, placement, overlays) is docx4j-76's, put to Jason.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-11, 19:35. **`fop/CR-082` is GATED PASS in both drops: drop 1 r132 (x682, x683), drop 2 r134
(x687 control identical; x688 about 1440 markers neutral). r134 is the branch's baseline. Not merged: the merge (a
fast-forward of `2.12-docx4j.4` to `CR-082-markup-page`, head d3e5c9be0 or later), whether it joins `.4`, and an
upstream report of the XMLWhiteSpaceHandler defect are Jason's. At the merge, in its record commit: the head block
(merged, Registry done), the `.4` release note's capability count (47) and gate lines; then the registry's done with a
re-baseline. docx4j's phase 2b (listener, measuring layout, placement, overlays) is docx4j-76's, put to Jason.**

The paragraph that follows is the state before it, kept.

Last updated 2026-12-11, 19:20. **`fop/CR-082` drop 2: r133 FAILED docx4j-76's gate x685 (markers on): an Apache
`XMLWhiteSpaceHandler` defect dropped a run's trailing space before an id-only wrapper (six documents; r131 the same with
plain wrappers). Fixed at 18b5de515 (any call seeing text clears the pending inlines); drop r134
(`~/fop-renderers/r134-CR-082-18b5de515/`, r7910 `~/cp/r134/`, core sha256 93735d89...), CI 4442/0, fs9 553 of 556
the same, the one mover 7235's TOC space before a leader, toward Word (CR §14). Handed to docx4j-76's re-gate. Its
upstream report is Jason's.**

The paragraph that follows is the state before it, kept.

Last updated 2026-12-11, 18:45. **`fop/CR-082`: drop 1 (r132) GATED PASS by docx4j-76 (x682 control byte-identical,
x683; k and the top as Word's on 692 pages). Drop 2 BUILT: code 898e9186c, docs c582ba54f (CR §13), drop r133
(`~/fop-renderers/r133-CR-082-898e9186c/`, r7910 `~/cp/r133/`, core sha256 e1884c87...), CI 4441/0, fs9 554 of 556
the same; handed to docx4j-76's gate (docx4j 1507c7fca writes the markers). Not merged: the merge, a fast-forward of
`2.12-docx4j.4` to the branch, and whether CR-082 joins `.4`, are Jason's. At the merge: the head block (merged,
Registry done), the `.4` release note's gate line and capability count (47), the registry's done with a re-baseline.**
Drop 2's build corrected the CR's §3.3: the marker has no height inside a run (not a letter-space rule; CR §13).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-11, 17:58. **On Jason's word here ("CR-082 decisions as recommended"): `fop/CR-082` (docx4j
CR-100's comment balloons: Word's markup page) is being BUILT in two drops on branch `CR-082-markup-page`, cut from
`2.12-docx4j.4` at 6fce6e977. The working tree is on it (tasks.py reads the doc from it; tell docx4j-portfolio-9e
before switching back).**
- **Drop 1** (§3.1 transform, §3.2 pane; capability `page-paint-transform`, the 45th): code 61add624e, docs to
  ef008abb5. Drop r132 (`~/fop-renderers/r132-CR-082-61add624e/`, r7910 `~/cp/r132/`, core sha256 636b0ab1...). CI's
  command 4424/0; fs9 on r7910 against r131 540 of 556 the same, 16 date fields. **Handed to docx4j-76's gate x682**
  (control, then CR-100 phase 2a). Not merged; the merge and whether it joins `.4` are Jason's.
- **Drop 2** (§3.3 anchors `FOUserAgent.setAnchorListener`, markers `fo:wrapper id` with `docx4j:anchor="true"`; §3.4
  overlays `docx4j-overlay-<page index>`; capabilities `anchor-positions`, `page-overlays`): next, not built. The CR's
  §9 decisions 6 to 10 and §11 (Fable's review, its findings measured) say how.
- Registry `fop/CR-082` in_progress (portfolio dcf5a56). Tools `~/fop-session-tools/2026-12-11-cr082-build/` (`fop.sh
  ov`, `mvnwatch.sh` for Maven under the memory watcher; a slot from docx4j-portfolio-9e for each local build).
- `.4` (CR-070 to CR-081) is unchanged, local at ad6aa8315 plus CR-082's docs commits bd5e5bc66 and 6fce6e977; its push
  and release are Jason's.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-10, 20:34. **On Jason's word ("merge"): `fop/CR-081` (item 113) is MERGED to `2.12-docx4j.4` by
fast-forward at f3b9c1f3a, record 96ff14667, and joins `.4`.** The merged head's unsigned release build has jars equal
to r131's, entry for entry. **x661 on r131 is the fork's baseline.** **The working tree is on `2.12-docx4j.4`.**
- **Closed:** Enterprise item 113 in the fork (34f2a82, CR-001 alone). Registry: `fop/CR-081` done, re-baselined at
  96ff14667, and `.4` retitled "CR-070 to CR-081" with CR-081 among its dependencies (portfolio 30c2389; the r131
  notes at db3a204). docx4j-76 was told.
- **`.4` holds CR-070 to CR-081**, all gated and merged, 44 capabilities; local, past origin's 661fbfeae. The push, the
  version commit, the deploy and the tag are Jason's (`docs/developer/releasing.md`). Nothing is ordered.
- **Unread, not blocking:** e1047ee31c keeps +1 of r130's +19 on r131 (from the deferred edge; FOs on r7910
  `~/fidelity-ndb/score/n660/fop/`, `n661/fop/`). Also, as before: CR-078's few 1.5-spaced lines, CR-080's K4 2.3pt,
  and the latent pitch compounding (CR-080 §6).
- **Memory-slot watcher:** ssd-mate runs long-lived `mvn cargo:run` servers on this machine, so a watcher that kills by
  the pattern `plexus.classworlds` would kill them. Watch and kill only the build's own PID.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-10, 12:26. **`fop/CR-081` (item 113): r130 FAILED docx4j-76's gate x660; revised, drop r131
GATED PASS (x661 against x659). Not merged: the merge, a fast-forward of `2.12-docx4j.4` to this branch, and whether it
joins `.4`, are Jason's.** The working tree is on `CR-081-page-top-band` (tasks.py reads the doc from it).
- **x660** (against x659): gold-w21 at Word's, the corpora and probes 0 movers, the ndb cut 4 up, but two ndb losses,
  the fork's: 30aaf19677 (a second picture met in the float list beside the first, armed as first, lost at its foot,
  the lines run over it) and 7dfa52fb98 (a second page-top edge in the re-read list; the restart lost a heading's
  retained 18pt). Both from r130 taking the page-top edge mid-way through arming the page's obstacles.
- **c4726f232:** the edge is wanted when a band meets the first line and taken once the page's obstacles are armed as
  one set (r128's arming); a page begun mid-list arms the rest of the page first; r130's scan stop and second edge
  removed; a marked drawing below a clearing band waits for it (x12). CI 4413/0. Record f363de685 (CR §3 to §8, README
  row, `.4` note).
- **Drop r131** (`~/fop-renderers/r131-CR-081-c4726f232/`, r7910 `~/cp/r131/`, core sha256 fa4012c0...): equal to
  the verified overlay on gold-w21 (45/45, 55/55), the variants and x660's two documents (30aaf19677 identical to r128,
  7dfa52fb98 one line 0.1pt); fs9 against r130 540 of 556 the same, 16 date fields only.
- **Gate x661 on r131, PASS** (docx4j-76, CR §8, record 1e81029e1): 0 movers on the corpora and probes, events as
  x660's, gold-w21 and the variants at Word's, ndb 6 up and 0 down, x660's three at x659's. **x661 on r131 is the
  branch's baseline.** e1047ee31c keeps +1 of r130's +19 (untraced; FOs on r7910 `~/fidelity-ndb/score/n660/fop/`,
  `n661/fop/`). Enterprise 3cd467e (item 113 Gated), docx4j 434469b42. Registry notes sent to docx4j-portfolio-9e.
- **At the merge**, in its record commit: CR-081's head block (merged, Registry done), the `.4` release note's gate
  line, Enterprise item 113 closed with the merge (`git status` first; docx4j-76 asked for it); then the registry's
  done with a re-baseline.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-10, 10:30. **On Jason's word ("build it then have fable review it"):**
- **`fop/CR-081`** (Enterprise §6.6 item 113, docx4j-76's, Word's round gold-w21: a page-anchored band over a page's
  first line left that line under it) is BUILT on branch `CR-081-page-top-band`, cut from `2.12-docx4j.4` at
  4e3947118; **the working tree is on it** (tasks.py reads the doc from it). Code 1d51cda03 and f1faa9d77, docs to
  c020d53c4. CR-050's first-line edge widened to page-relative obstacles; a page a break-before starts read again from
  its block (CR-050's test never matched). No capability (docx4j-76 agreed).
- **A Fable session reviewed r129 (1d51cda03) read-only and found a severe regression:** a second page-anchored
  obstacle on the page given up, the lines run over it. Fixed at f1faa9d77 (the scan stops at the page-top edge; a
  rewind to a list's start keeps `initialize`'s width count, a bug in every 2.12 release; a second obstacle takes the
  page top too). CR-081 §3, §7. r129 never handed over.
- **Drop r130** (`~/fop-renderers/r130-CR-081-f1faa9d77/`, r7910 `~/cp/r130/`): CI 4410/0; gold-w21 45/45 and 55/55
  at Word's; corpus fs9 against r128 549 of 556 the same, 3475's page 6 space only. **Handed to docx4j-76's gate
  x660** against x659. The merge, and whether it joins `.4`, are Jason's. Registry in_progress (portfolio a4e3633);
  docx4j CR-032.6 depends on it.
- `.4` (CR-070 to CR-080) is unchanged, local, past origin's 661fbfeae; its push and release are Jason's.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-09, 20:35. **On Jason's word ("Merge CR-078"):**
- **`fop/CR-078` MERGED** to `2.12-docx4j.4` by fast-forward at 96b74c60d, record 0b0949b25; release jars equal r128's;
  item 111 closed (Enterprise 1d70140); registry done and joined to `.4` ("CR-070 to CR-080"; portfolio
  d06f129). **x652 and x653 on r128 are the merged baselines.** docx4j's `docx4j:footnote-line-leading`
  writer is committed there at 6993aefaf on VERSION_17_3_9 (unpushed), with the clear breaks (b221ab64a) and the
  header-row keep (03b452829). **The working tree is on `2.12-docx4j.4`.**
- **`.4` holds CR-070 to CR-080**, all gated and merged, 44 capabilities; local, past origin's 661fbfeae. The push, the
  version commit, the deploy and the tag are Jason's (`docs/developer/releasing.md`). Nothing is ordered.
- **Unread, not blocking:** the few 1.5-spaced lines left in gold-w14/w15 under CR-078; CR-080's K4 2.3pt; the latent
  pitch compounding for a Word-mode run with no `docx4j:font` (CR-080 §6).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-09, 19:00. **On Jason's word ("Merge CR-080 and Revise CR-078"):**
- **`fop/CR-080` MERGED** to `2.12-docx4j.4` by fast-forward at 0f2b98d82, record ab04aeb62; release jars equal r127's;
  registry done and joined to `.4` ("CR-070 to CR-077, CR-079, CR-080"; portfolio aca6d88); item 112 closed (Enterprise
  873fca1). Local; the push is Jason's. **x650 on r127 is the merged baseline; docx4j-76's current is x651 (fs19).**
- **`fop/CR-078` REVISED:** rebased onto ab04aeb62 (cherry-picked, its CLAUDE.md commit dropped; the old head kept as
  local branch `CR-078-pre-rebase`, aa956d929); the worktree `../fop-cr078-wt` is removed and **the main working tree
  is on `CR-078-footnote-line-leading`** (tasks.py reads the doc from it). The rule counts the leading above a footnote
  area only where fo:root carries `docx4j:footnote-line-leading="true"` (docx4j writes it from mode 15, gold-w18),
  capability `footnote-line-leading`, the 44th (code fc45d5ff2). CI 4402/0; drop r128
  (`~/fop-renderers/r128-CR-078-fc45d5ff2/`) corpus 554 of 556 the same; 689072d58f with the attribute as r124. Handed
  to docx4j-76 for a two-part gate: GATED PASS (control x652 0 movers; candidate x653, docx4j writing the attribute,
  uncommitted there: the ndb cut +120, all mode 15; **x653 on r128 is the branch's baseline**). The merge, a
  fast-forward of `2.12-docx4j.4` to this branch, and whether it joins `.4`, are Jason's. Registry
  re-baselined at edb326d83 (portfolio d42b883). real3 7320 p8's reading retracted (a mismatched pairing; CR-078 §8,
  Enterprise c042a3d).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-09, 18:00. **Since the block below:**
- **`fop/CR-080` GATED PASS** (x650 on r127 against x648: ndb +3, nothing down). Gate x649 on r126 had found
  559dcf675c −2 from change 2 (the edge's height holds the glue after the break, which the flow drops between two
  blocks); revised to the flow's height (6dd7a735d), drop r127 (`~/fop-renderers/r127-CR-080-6dd7a735d/`). **x650 on
  r127 is the branch's baseline.** The merge (a fast-forward of `2.12-docx4j.4` to `CR-080-clear-beside-band`) and
  whether it joins `.4` are Jason's. At the merge: CR-080's head block (its code line names 5a83f7db0; add 6dd7a735d),
  merged, Registry done; the `.4` release note's gate line; item 112 closed (`git status` first).
- **Item 111 settled by Word's round gold-w18:** the compatibility mode decides. Mode 15 counts the leading (r124);
  modes 11 and 14 fit by the text (r123). Proposed revision of CR-078: `docx4j:footnote-line-leading="true"` on fo:root
  from mode 15, capability `footnote-line-leading` (agreed with docx4j-76); real3 7320 p8 (mode 14, Word moves the
  line) to trace first. Not ordered. Enterprise 6fa70c3, CR-078 §5.4 (aa956d929).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-09, 17:00. **On Jason's word ("Build the clear fix as fop/CR-080; Merge CR-079; trace why 4899's
page 21/22 boundary moves"):**
- **`fop/CR-079` MERGED** to `2.12-docx4j.4` by fast-forward at 5750272f7, record 793005924; release jars equal r125's;
  registry done and joined to `.4` ("CR-070 to CR-077, CR-079"; portfolio ea3ca78); item 110 closed (Enterprise
  c77069f). Local; the push is Jason's. **x646 on r125 is the baseline.**
- **`fop/CR-080`** (item 112) BUILT on branch `CR-080-clear-beside-band` from 793005924 (code 5a83f7db0, docs
  acdc5c0f7, 4491e97e5); the working tree is on it. Drop r126 (`~/fop-renderers/r126-CR-080-5a83f7db0/`, r7910
  `~/cp/r126/`) handed to docx4j-76 for the gate against x648 (fs17, clear breaks, on r125). Two changes: the first
  block after an edge beside obstacles clears the bands its `clear` names; an end edge at an obstacle's top records
  the content's height where a space-after carried it past the top. gold-w17 K1, K3 to K5 and a4a4ad540d within 0.7
  to 2.8pt of Word; CI 4397/0; corpus (fs9, no clear breaks) 554 of 556 the same. Registry in_progress (portfolio
  98d974c), not linked to `.4`. Found, not fixed (CR-080 §6): a run with no `docx4j:font` grows its pitch at each
  restart in Word mode; docx4j's FOs don't reach it.
- **4899 traced:** CR-078 §5.2's "page boundary at blank paragraphs" RETRACTED (wrong list pages). r124's rule acts on
  page 22 itself (2.3pt spare, 5.0pt over with the leading); Word keeps the line with about 3.7pt free, half its
  leading. CR-078 §5.3 (d085a1e62, worktree), item 111 (Enterprise 076bd13). A cut-down Word round of 4899 p22 (widow
  control, separator, fonts) put to Jason, not ordered. CR-078 stays held.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-09, 16:30. **Since the block below:** CR-079 GATED PASS (x646), its a4a4ad540d question resolved
(Word's round gold-w16: Word uses the gap; the document's `w:br w:clear="all"`). docx4j now writes clear breaks
(uncommitted there; its gate x648, real3 2331 +2), and the fork does not honour them beside a band where the clearing
block opens the list read beside it, or names `end`: **Enterprise §6.6 item 112** (68f80bb, agreed with docx4j-76),
from Word's round gold-w17. A sketch (`~/fop-session-tools/2026-12-09-square-pair/clr80`, `-Dsketch.clr=true`:
`continueBesideObstacles` clearing for a first block whose `clear` names an active side) fixes K3, K4 and
a4a4ad540d, double-counts K5. **Proposed to Jason as fop/CR-080, not ordered.** Item 111: gold-w14 and gold-w15 read
(r124's rule is Word's); 4899's loss is a page boundary at blank paragraphs, its trace waiting on Jason's word.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-09, 15:30. **On Jason's word ("Item 111: yes to both; Item 110's fault 1: build the fix"):**
- **`fop/CR-079`** (item 110's fault (1)) is BUILT on branch `CR-079-obstacle-pair-column`, cut from `2.12-docx4j.4`
  at afa98a513 (code ebf5bfe46, docs 64ce18509, 038c3ad20); the working tree is on it. Drop r125
  (`~/fop-renderers/r125-CR-079-ebf5bfe46/`, r7910 `~/cp/r125/`) GATED PASS by docx4j-76 (x646 against x645: only
  5604 −2 in the corpora, probes 0 movers; record 9aa39833b). **x646 on r125 is the baseline.** The merge, a
  fast-forward of `2.12-docx4j.4` to this branch (afa98a513 is its base), is Jason's. a4a4ad540d (found at the gate)
  is resolved by Word's round gold-w16: Word uses the gap after an empty anchor paragraph; the document's anchor
  paragraph ends with `w:br w:clear="all"`, which docx4j writes as a plain break (docx4j's; Enterprise bbd269e).
  gold-w16 also showed Word never divides a repeated header row: docx4j writes keep-together on header rows (its
  gate x647, 0 movers), CR-074 and CR-075 covering the over-tall case.
  - `PageBreakingAlgorithm`: a paragraph-anchored obstacle measured against its column's own width;
    `scanObstaclesOfFirstPage` arms the box in hand before the page's later boxes. gold-w12 162 of 162 lines at Word's;
    the corpus 549 of 556 the same, four pictures at or toward Word's places, 5604's heading two lines off through 17
    preserved spaces Word hangs (CR-079 §6, untraced). CI 4392/0. Registry in_progress (portfolio ada88be).
- **Item 111:** the "phantom notes" were a misreading (an element list's page 2 is 4899's document page 5, which has
  the note; the contents page moves with its printed page numbers): retracted in CR-078 §5 (96fbce7aa, in the
  worktree `../fop-cr078-wt` on `CR-078-footnote-line-leading`) and the registry (portfolio 4224b13). Read again, the
  rule is broader than Word's at breaks inside a paragraph. Word's rounds gold-w14 (mid-paragraph, 1.5 spacing,
  notes cited later) and gold-w15 (tall notes) are READ: Word's rule is r124's (211 of 216 and 36 of 36 pages). 4899
  p22 traced (CR-078 §5.2, 62959dd1f): r124's page 22 begins at an earlier break among page 21's blank paragraphs, so
  the corpus loss is the page breaker's choice there, not the threshold; why is the next trace. Item 111 at Enterprise
  4523aec. A widow-control probe is with Jason through docx4j-76.
  CR-078's registry `doc:` is out while its branch isn't checked out here (portfolio f007e8a).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-09, 15:15. **On Jason's word ("merge CR-076 and CR-077 into 2.12-docx4j.4; do A Word round for
item 110's other fault (fault 1); fix item 111"):**
- **`fop/CR-076` and `fop/CR-077` are MERGED** to `2.12-docx4j.4` by fast-forward at 6cc0ccd85; record commit afa98a513
  (head blocks, §7, the `.4` release note's gate lines); the merged head's release jars equal r123's. Registry done
  (portfolio 817ba73); `.4` "CR-070 to CR-077", all done, local afa98a513, 37 past origin's 661fbfeae: the push, version
  commit, deploy and tag are Jason's. Enterprise 109 closed, 110 updated (ab3614e). **x645 on r123 is the baseline.**
- **Word's round gold-w12** (docx4j-76) for item 110's fault (1): Word wraps the anchor paragraph's lines, its first
  included, around both pictures, and measures the second against the full column on a later page as on the first.
  An overlay of fault (1)'s fix (the column's own width) plus `scanObstaclesOfFirstPage` arming the box in hand first
  (`~/fop-session-tools/2026-12-09-square-pair/fix3`, `-Dfix.scan=true`) matches Word on all 9 pages; 5604's
  remaining line 1 difference is its 17 preserved trailing spaces, which Word hangs (untraced). Enterprise 9c687de.
  The fix is NOT built, nor ordered.
- **`fop/CR-078` (item 111) is BUILT and HELD:** branch `CR-078-footnote-line-leading` from afa98a513, code
  e4bb7f640, drop r124; `computeDifference` counts the `LeadingGlue` after the break where the page places notes.
  gold-f4 18 of 18 and 689072d58f +265 lines, but the corpus on r7910 moved nine documents, most away from Word
  (4899 -753 lines and a page more; 2451 and 5743 a page more). Not handed to the gate (CR-078 §5, §7, d321070a3):
  - the rule fires on 4899's contents page, where every break carries 36.6pt of notes pending though none is drawn
    and the first citation is far later (`totalFootnotesLength` 36621; the same on r123, untraced);
  - where notes are drawn Word keeps some lines it drops (breaks inside a paragraph, 1.5 spacing); gold-f4 tested
    only double-spaced paragraph-final lines.
  - Registry `fop/CR-078` in_progress (portfolio e54c217), not linked to `.4`; its `.4` release note entry is on the
    branch only. Put to Jason: trace the phantom notes, and a Word round for those shapes.
- The working tree is on `CR-078-footnote-line-leading` (tasks.py reads CR-078's doc from it).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-09, 14:30. **Two drops at or headed for docx4j-76's gate, both on Jason's word here; the working
tree is on `CR-077-obstacle-beside-band`, stacked on `CR-076-lb15-quote-bracket` (tasks.py reads both CRs' docs from
it). Keep it there until both merge.**
- **`fop/CR-076`** (item 109): r121 GATED PASS (x644 against x643; 14 movers all up, +112 lines). The merge, a
  fast-forward of `2.12-docx4j.4` to 34cf936f9 or to CR-077's head after its gate, is Jason's. Details below.
- **`fop/CR-077`** (item 110, 008e54e6e2's square obstacles), ordered by Jason ("fix item 110 (the square
  obstacles)"): fault (2) only, `PageBreaker.continueBesideObstacles` setting the intrusions back where a start edge
  clears to a band's foot with nothing beside. Drop r123 (code 8295f51fc, docs 565d58bc2;
  `~/fop-renderers/r123-CR-077-8295f51fc/`, r7910 `~/cp/r123/`) GATED PASS by docx4j-76 (x645 against x644: 0 movers
  on the corpora and 366 probes, events equal; 008e54e6e2 7 to 6 pages, 110 to 157 of Word's 159 matched lines;
  record c75c88052). **x645 on r123 is the fork's baseline.** CI 4389/0. The merge is Jason's: a fast-forward of
  `2.12-docx4j.4` to this branch's head takes CR-076 and CR-077 together. At it, both CRs' head blocks (merged,
  Registry done; CR-076's "Ordered" line to form (a)), the `.4` release note's gate lines and "Gate:" lines, items 109
  and 110 closed in the fork (110's fault (1) stays open), then the registry's done with re-baselines.
  - **Fault (1) open:** r122 (d7f702a4a, never handed over) also measured a paragraph-anchored obstacle against the
    column's own width, and moved real2 5604 away from Word through a further fault: `scanObstaclesOfFirstPage` arms
    the page's later boxes before the box in hand, so a logo first in its paragraph is armed later, at the wrong
    height. Arming the box in hand first draws 5604's logos as Word's but breaks the band's first line where Word
    doesn't. A Word probe is proposed (CR-077 §6), not ordered.
  - Registry: `fop/CR-077` in_progress, baselined at ac3552b4b, depends on CR-076; `.4` "CR-070 to CR-077" waits for
    both (portfolio 39eb3a5). The notes update (r123, fault (2) only) goes with the gate's result.
- **Item 111 recorded** (Enterprise e6b309f, agreed with docx4j-76): above a footnote area Word mode doesn't count the
  last body line's leading (its `LeadingGlue` behind the break), where Word counts the line's whole height; an overlay
  counting it puts gold-f4 auto480 at 18 of 18 and 689072d58f 1186 to 1449 lines on Word's page. Nothing built, nor
  ordered. Tools `~/fop-session-tools/2026-12-09-footnote-fit/`.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-09, 13:30. **`fop/CR-076` (Enterprise §6.6 item 109: a break at the space between a quotation
mark and an opening bracket) is BUILT on Jason's word here ("order the item 109 table fix, if docx4j-76 agrees"), on
branch `CR-076-lb15-quote-bracket` cut from `2.12-docx4j.4` at af53d1102. Drop r121 (code 4f5c1514c, docs 3b5a041bc;
`~/fop-renderers/r121-CR-076-4f5c1514c/`, r7910 `~/cp/r121/`) is handed to docx4j-76 for the gate against x641 on
r119; not gated, not merged.**
- **The change (r121, form (a), Word's rule):** QU x OP an indirect break in `LineBreakPairTable.txt` and
  `LineBreakUtils.PAIR_TABLE` (by hand, as CR-070), both modes, nothing else; Apache's `testNextChar` expectation for
  `' (In Quotes) '` moves. No capability. Word's round gold-f4 (docx4j-76) breaks after an initial quotation mark that
  follows a space too, departing from Unicode 15.1's LB15a.
- **r120** (1228bc5f2, docs 7aa3545de, 67a375ec1) had form (b), LB15a's exception in `LineBreakStatus`, which
  docx4j-76 first agreed to; gold-f4 superseded it. r121 equals r120 on every corpus document but two time fields.
- **Measured:** CI's command 4386/0; 547e741fe3 +26 lines on Word's page (r7910); the corpus r121 against r119 on
  r7910 523 the same, 16 dates, 17 quote-bracket seams in 13 documents, 25 groups closer to Word, 0 further (CR-076
  §5; `harness-fs9/qbclass.py`, `wordcheck.py`).
- **Upstream, Jason's:** JIRA draft `docs/upstream/lb15-quote-bracket.txt`; branch `FOP-lb15-quote-bracket` (7c4b6a3a5)
  in `../fop-upstream-wt`, Unicode 15.1's rule (form (b)), fop-core 3734/0 on main deadc1c7e. Which form the pull
  request carries is Jason's. The worktree's target classes are main's after the without-fix check.
- **Registry:** `fop/CR-076` in_progress, baselined at 7aa3545de; `fop/release-2.12-docx4j.4` "CR-070 to CR-076",
  blocked on it (portfolio 86af8d9). The notes update (r121, form (a)) goes to docx4j-portfolio-9e with the gate's
  result. Enterprise item 109 at c5c1e0a (gold-f4, r121). **Keep the working tree on
  `CR-076-lb15-quote-bracket` until the merge:** tasks.py reads the doc from it.
- **At the merge**, in its record commit: CR-076's head block (merged, Registry done; its "Ordered" line still says
  form (b), so correct it to (a) after gold-f4), the `.4` release note's gate line and "Gate:" line, Enterprise item
  109 closed (`git status` first). Then the registry's done, with a re-baseline.
- **Also today, on Jason's word ("cut down shape (1) and trace it here"):** ndb2 cause 11 (008e54e6e2's square
  obstacles) reduced and traced, recorded as Enterprise §6.6 item 110 (be9b5f9, agreed with docx4j-76): fop/CR-024
  §11.8, two obstacles anchored in one paragraph on a page after their list's first; the second armed against the
  column the first narrowed (1), and the first's intrusion never set back at the second's start edge (2), so every
  later line is narrowed until a forced break. In every 2.12 release. A sketch for (2) gives 008e54e6e2 Word's 6
  pages. Nothing built or ordered; docx4j-76 asks Jason. Tools `~/fop-session-tools/2026-12-09-square-pair/`.
- **Causes 6 and 24, read in gold-f4:** 24 (row-split-leading) not reproduced, not to be recorded. 6
  (footnote-fit-line-extent, 689072d58f) confirmed: at double spacing Word keeps a page's last line above a footnote
  area only with its whole line box (text bottom 27 to 29pt above the note's first line), docx4j-and-fork 13 to 15pt,
  the ≈13.8pt double spacing adds below a line; at a plain foot Word drops it; single and exact spacing agree.
  docx4j-76 proposes a §6.6 item; the fork's mechanism is untraced (a guess: Word mode's trailing leading moved behind
  the break, CR-031/CR-041), and tracing it is put to Jason.
- **Long documents:** `Fidelity render` (the fork's corpus runs) ignores `-Dfidelity.long`; the fork keeps all 556
  (docx4j-76 agreed).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-09, 08:05, after CR-075's merge and r7910's acceptance.
- **`2.12-docx4j.4`** holds CR-070 to CR-075, all gated and merged, 43 capabilities. It was pushed at 661fbfeae (CR-070
  to CR-073); the local branch is past it (CR-074, CR-075, their records, CLAUDE.md), and that push is Jason's. No `.4`
  release is planned yet (Jason via docx4j-76: "tell the fork not to hold its breath"). x640 and x641 on r119 are the
  gate baselines. The working tree is on `2.12-docx4j.4`.
- **`fop/CR-075`** (contentLoss, Jason's rule) is MERGED to `.4` by fast-forward at 9292d5ea5 on Jason's word ("merge
  CR-075 into 2.12-docx4j.4"); record commit 7492da370; the merged head's release jars equal r119's.
  - What it does: `docx4j.convert.out.fo.wordLayout.contentLoss=word|keep` (default `word`). Below mode 15, under
    docx4j's `docx4j:kept-row-overflow="true"` (capability `kept-row-overflow`, the 43rd), a `w:cantSplit` row taller
    than the page is set whole as Word sets it at mode 14 (`word`) or divided (`keep`). One WARN either way, once a
    row. The log shows the messages, not the keys: grep "Word loses it" and "Word would lose is kept".
  - Gate (docx4j-76, r7910): x640 (no flag) 0 movers, events equal; x641 (docx4j b8c7e0d6c's flag) 0 line movers,
    gold-w7 mode 14 at Word's pages. CR-075 §6.
  - Enterprise item 108: merged line and Open tally at b6cca47. Registry (portfolio e1cca84): `fop/CR-075` done,
    re-baselined at 7492da370; `fop/release-2.12-docx4j.4` retitled "CR-070 to CR-075", depending on CR-070 to CR-075,
    all done, nothing blocking it.
- **Item 108's fix (b)** (mode 15: omit the repeated header on a page whose first row is a kept row that doesn't fit
  under it) is not built, nor ordered.
  - Word's round gold-w8 (docx4j-76; Enterprise 6f7fe02) adds two readings:
    - (b)'s rule where the header and the first row fit no page: the table starts on the next page, the header alone
      there.
    - Mode 14 keeps the header after a heading and moves only the kept first row; the fork moves the header with the
      row (FOP's design). A further difference, neither built nor ordered.
  - ndb 5fbd8a7228 is mode 14 yet follows mode 15's rule, cause unmeasured. docx4j-76's reduction probe waits on
    Jason's word.
- **docx4j-76's ndb2 triage** (2026-12-09; `~/fidelity-ndb/triage/ndb2.md`, parts A and B) named four fork causes:
  - LB15, recorded as Enterprise §6.6 item 109 (3490fb3). The pair table's QU x OP is `^`, the rule as it stood
    before Unicode 15.1; 547e741fe3, 26 lines. Nothing built.
  - The other three are put to Jason, not recorded (their fork mechanisms are untraced):
    - square-obstacles-narrow-flow: 008e54e6e2, 47 lines and a page; two zero-height square obstacles leave no room,
      and the flow stays narrowed for pages (CR-024's code);
    - footnote-fit-line-extent: 689072d58f, about 77 lines; Word wants the last line's whole box above a note;
    - row-split-leading: aeb0ace263, 8 lines, one row read.
- **Corpus runs go to r7910 now** (accepted by docx4j-portfolio-9e on 2026-12-09, no slot needed; its rules are in the
  memory note `r7910-offload-machine`).
  - The harness is `~/fop-session-tools/harness-fs9/`: docx4j-76's fs9 class set (docx4j d63e58438, deterministic
    font discovery), `runall.sh <cp> <out-root> [java] [threads]` through `org.docx4j.fidelity.Fidelity render` on the
    four corpora, writing each document's FO and PDF. `runall.sh` is the same file on r7910 (`~/fork/fs9/`). It pins
    TZ=UTC and en_US.
  - The corpora hold 556 docx, md5-identical on both machines. 2432 was moved to `~/fidelity-real3/dropped/` at
    07:21:30 on Jason's word.
  - **The baseline:** r119 on r7910, `~/fork/fs9/r119/`, recorded as "fs9 (d63e58438) + r119, 556 docx (2432 dropped
    07:21:30)". Compare drops only against it, never across machines, and never against the old harness's `out113` to
    `out119`. Record the mutool version.
  - **The test is identical layout** (`cmpfs9.py`: every line's text and position). There are three known
    differences: the ICC platform tag; lcms's image ICC header in 5 documents; and date and time fields in 12
    documents, with 5361 and 11875 always differing, being times.
    - A fourth, put down at first to zlib, was retracted: it was the XMP stream's length, from its dates' time zone,
      and is gone with the pin.
    - Results: `RESULT-r119-local-vs-r7910.txt`, `cmp-datecheck-vs-r7910.txt`.
  - Re-check against a fresh local run when either machine's fonts, JDK, zlib, lcms, mutool or the harness changes.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-08, later. **Enterprise §6.6 item 108 (a `w:cantSplit` row under a repeated header, divided in
Word mode) fix (a) is BUILT as `fop/CR-074` on Jason's word ("Build fop/CR-074 with fix (a) now"), on branch
`CR-074-kept-row-whole` cut from `2.12-docx4j.4` at 19e4db545 (code ee2fe95be, docs fe2cde29b). Drop r118
(`~/fop-renderers/r118-CR-074-ee2fe95be/`, core sha256 7212ffe4...) GATED PASS by docx4j-76 on r7910: x636 against
x635 (0 movers on the corpora and probes; gold-w6 at modes 12/14 at Word's pages; ndb 5fbd8a7228 152 to 129 pages,
Word 132). x636 on r118 is the fork's baseline. MERGED to `2.12-docx4j.4` by fast-forward at e0bb76267 on
2026-12-09 on Jason's word ("yes"); the release jars equal r118's.**
- **The change:** `WordFlowLayoutManager.boundKeepChains` judges a chain made only of breaks inside a row kept
  together (`TableHFPenaltyPosition.insideKeptRow`, set by `TableStepper`) by the row's own height, the break's width
  and the table's header and footer boxes left out: the row is set whole under the header, past the foot, as FOP's own
  layout does and Word does at modes 12 and 14. A row taller than the page alone still divides.
- **Measured:** CI 4375/0; gold-w6 at modes 12/14 at Word's pages (line for line but p1, where Word leaves the header
  alone); mode 15 closer (fix (b), the header omitted, not built); the corpus against r117 all 556 the same.
- **Recorded at the merge:** CR-074's head block (merged, Registry done) and the `.4` release note's gate line in the
  record commit; Enterprise item 108 narrowed to fix (b); the registry's done with a re-baseline.
- **Then, on Jason's word ("yes, and please log whenever the contentLoss property is triggered either way"):**
  `fop/CR-075` DRAFTED (331bf2a39, `docs/developer/change-requests/CR-075-content-loss.md`): a general
  `docx4j.convert.out.fo.wordLayout.contentLoss=word|keep` (default `word`), first used for Word's mode-14 kept row
  taller than the page (gold-w7: Word never divides it and loses its last lines), with two WARN events either way
  (`wordContentLost`, `wordContentKept`). docx4j's flag `docx4j:kept-row-overflow="true"` below mode 15, capability
  `kept-row-overflow`, agreed with docx4j-76. Not ordered: building waits on Jason's word.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-08, end. **`2.12-docx4j.4` is PUSHED** to origin at 661fbfeae on Jason's word ("push"), a
fast-forward of 31 commits from 433edd4c0: CR-070 (and its §9), CR-071, CR-072, CR-073 and their records. CI green on
Java 8, 11, 17, 21 and 25 (run 48032479701). The feature branches are local, not pushed. **Still unreleased:** the
version commit, the deploy and the tag are Jason's (`docs/developer/releasing.md`); x633 on r117 is the baseline, and
the merged head's release jars equal r117's. Jason, relayed by docx4j-76 the same evening: no `.4` release planned
yet ("tell the fork not to hold its breath"); docx4j stays on `.3` and moves when `.4` is on Central.
- **Waiting on others, nothing for the fork:** docx4j-76's table-cantsplit-auto-header round (a repeated header over
  cantSplit rows; Word sets the header alone, then the kept rows with no header), on Jason's word in its session.
- **Jason's, as before:** the JIRAs, pushes and pull requests of the upstream branches (CR-070's
  `FOP-lb24-letter-prefix-postfix` and the older ones listed below).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-08, late. **Enterprise §6.6 items 106 and 107 (Word mode's emergency break at a run boundary and
at a measure of zero or less; docx4j-76's compare-merged-table probes) are BUILT as `fop/CR-073` on Jason's word here
("yes", with CR-072's merge), on branch `CR-073-emergency-break-runs` cut from `2.12-docx4j.4` at f7ef1a53b (code
b03a29ee1 and 7976a4494, docs fcea7de3a). Drop r117 (`~/fop-renderers/r117-CR-073-7976a4494/`, core sha256
46308f58...) GATED PASS by docx4j-76 on r7910: x633 against x630 (the corpora 9 up, 0 down, +49 lines; the ndb cut
+229 lines, 10 up, 1 down (docx4j's unrotated btLr cell); 6fffde4ae2 and 2b479f55f8 to Word's page counts or near).
x633 on r117 is the fork's baseline. MERGED to `2.12-docx4j.4` by fast-forward at 8ae92b850 on Jason's word
("yes"); the release jars equal r117's.**
- **The change (`WordLineLayoutManager.emergencyBreaks`):** a zero-width break between two text runs of an over-long
  word (`isRunBoundary`, `isTextBox`; never at a glue, a refused solidus join or beside a field); at a measure of 0 or
  less every word broken, one glyph a line, the space kept on its glyph's line (`lineHoldsNothing`), except in a list
  item (`inListItem`) or a hanging first line with room.
- **How it got there:** CI's first run caught a break at the solidus join (`SolidusBreakTestCase`). r116's corpus run,
  read line by line against Word's goldens (`corpus/wordcheck116.py`), found 5 groups worse: a page number beside an
  unresolved citation (3765) and a list label of no width (6116). Both are excepted now. r116 never went to the gate.
- **Measured:** CI's command 4371/0; Word's two probes through docx4j at Word's lines; corpus r117 against r115 544
  the same, 12 changed, 27 groups closer to Word, 0 further, 5 neither (11257: Word breaks after an inline picture,
  not handled). CR-073 §4, §6.
- **Recorded at the merge:** CR-073's head block (merged, Registry done) and the `.4` release note's gate line in the
  record commit; Enterprise items 106 and 107 closed in the fork (cd41e64); registry `fop/CR-073` done, re-baselined at
  de9f25163 (portfolio 823f95a); `fop/release-2.12-docx4j.4` proposed, nothing blocking it. The working tree is on
  `2.12-docx4j.4`.
- **`.4` is ready for release:** CR-070 (and its §9), CR-071, CR-072 and CR-073, all gated and merged, 42
  capabilities. Local, past origin's 433edd4c0: the push, the version commit, the deploy and the tag are Jason's
  (`docs/developer/releasing.md`).
- **Lesson:** read a corpus run's movers against Word's goldens before handing a drop over; a mover can be a loss the
  scoreboard would show only as a small number.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-08, night. **Enterprise §6.6 item 105 (docx4j-76's float loss, ndb be1fd554f4) is BUILT as
`fop/CR-072` on Jason's word here ("fix the disappearing floating tables once the probe result is to hand"), after
Word's rounds float-empty-anchor and float-bare-anchor (Word splits a text-anchored table at the foot, the anchor
after the last part, a kept heading above the first). Branch `CR-072-float-anchor-edge`, cut from `2.12-docx4j.4` at
8c1fa9b1c (code cd27fb2a4, docs eec519474); drop r115 (`~/fop-renderers/r115-CR-072-cd27fb2a4/`, core sha256
b130a4c1...). GATED PASS by docx4j-76 on r7910: x630 on r115 against x629 (real2 6705 +1 line, the ndb cut +92 lines,
be1fd554f4's table drawn, nothing down, events equal or fewer). x630 on r115 is the fork's baseline. MERGED to
`2.12-docx4j.4` by fast-forward at 99b5de342 on Jason's word ("yes"); the release jars equal r115's.**
- **The fix (`PageBreakingAlgorithm`, `BreakingAlgorithm.setLastTooShort`):** where a float's anchor opens its block,
  the anchor's block is found from the anchor box itself (B: the block read again after a split was the next one, the
  later parts never drawn) and the edge is the break right before that block, whatever its penalty (D: a kept heading
  dropped at a split; A: a float that must move restarts there behind a keep, where it was drawn on no page).
- **Measured:** CI's command 4365/0, checkstyle 0, spotbugs 0; `FloatAnchorEdgeTestCase` 6 of 6 fail without it. The
  corpus against r114: 555 the same, real2 6705 regaining a heading every release since `.1` dropped (Word's y to
  0.2pt). Word's eight probes through docx4j at Word's rows. CR-072 §7.
- **Not addressed (§6):** be1fd554f4's table can't split through an inherited keep-together (docx4j's, pending its
  keepLines probes); offset 0's fit test against the anchor's space-before (docx4j-76's space-before probe staged).
- **Recorded at the merge:** CR-072's head block (merged, Registry done) and the `.4` release note's gate line in the
  record commit; Enterprise item 105 closed in the fork; the registry's done with a re-baseline. Unreleased, local:
  `.4` (CR-070, its §9, CR-071, CR-072) is past origin's 433edd4c0; the push is Jason's.
- **Then, on Jason's word ("yes", the same answer as the merge):** Enterprise items 106 and 107 as `fop/CR-073` (the
  paragraph above). Corpus runs go to r7910 once its reproducibility check against a local drop is done (memory note).
- The two comments in `WpJustificationTestCase` and `WordLineLayoutManager.wpJustifies` calling the last line
  unmeasured are stale since gold-w2; fix with the next Java change.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-08, evening. **Enterprise §6.6 item 104 (docx4j-76's: Word's WordPerfect justification) is BUILT
as `fop/CR-071` on Jason's word here ("yes to both", which also merged CR-070 §9 at f1038666f, record 4e6fdfd17), on
branch `CR-071-wp-justification` cut from `2.12-docx4j.4` at 4e6fdfd17 (code 7ce7b60cf, docs 0b465e061), with Word's
0.25 space floor (`WordLayoutSettings.DEFAULT_MAX_SPACE_SHRINK`, was 0.245) in the same drop. Drop r114
(`~/fop-renderers/r114-CR-071-7ce7b60cf/`, core sha256 1733fdd1...). GATED PASS by docx4j-76 on r7910: x628 (r114
alone against x627, the 0.25 default: 49 up, 4 down at x624's knife edge, nothing below mode 15 moved) and x629
(docx4j's half, 74e7d0e79: the ndb cut +1,728 lines, 5 up, 0 down, the statutes to Word's pages; the probes to
1.0000). x629 on r114 is the fork's baseline. MERGED to `2.12-docx4j.4` by fast-forward at 0eb24bb2a on Jason's word
("yes"); the release jars equal r114's.**
- **What it does:** `docx4j:wp-justification` on fo:root (a length or a percentage of the line), capability
  `wp-justification` (the 42nd): a justified line keeps its next word within the allowance (its last line too), squeezed
  spaces first (to a quarter of a space, through the ratio) and letters the rest (`LayoutContext.letterSqueeze`, negative
  letter spacing in `TextLayoutManager`); no overflow reported. docx4j writes it once a drop carries the capability, and
  moves its own 0.25 constant then. Interface agreed with docx4j-76; Word's last line, the allowance's form and
  Courier's distribution unmeasured (CR-071 §6).
- **Measured:** CI's command 4359/0, checkstyle 0, spotbugs 0; `WpJustificationTestCase` 5 of 8 fail with the rule off.
  The corpus against r113: 541 of 556 the same, the 15 others mode-15 documents moved by the 0.25 default alone (no FO
  carries the new attribute), line breaks with the text the same, 8814 a page fewer (CR-071 §7; `corpus/run114.sh`,
  `cmp114.py`, `out114/` for the next drop).
- **Registry:** `fop/CR-071` in_progress, baselined at 0b465e061; `fop/release-2.12-docx4j.4` depends on CR-070 and
  CR-071 (portfolio cf6bf59, af3c990).
- **Recorded at the merge:** CR-071's head block (merged, Registry done) and the `.4` release note's gate line in the
  record commit; Enterprise item 104 closed in the fork (c1b08cd); registry `fop/CR-071` done, re-baselined at 8d89fe488
  (portfolio 8963115); `fop/release-2.12-docx4j.4` proposed, nothing blocking it. The working tree is on `2.12-docx4j.4`. Unreleased, local: `.4` (CR-070, its §9, CR-071) is
  past origin's 433edd4c0; the push is Jason's.
- **Open:** Word's round gold-w2 (the allowance's form, the last line) may refine CR-071; item 105 (the float loss)
  waits on docx4j-76's probe float-empty-anchor-* and Jason's word for a fix.
- **Also read 2026-12-08, nothing built:** docx4j-76's float loss (ndb be1fd554f4). An fo:float whose anchor paragraph
  holds only the float loses content at the page's foot: moved behind a keep, never drawn (A); split with a block after,
  the parts after the first never placed, silently, in every release since `.1` (B); taller than a page, cut below its
  edge (C). Notes `~/fop-session-tools/2026-12-08-float-loss/README.txt`; §6.6 item 105 proposed to docx4j-76, not
  added; a fix is Jason's word.
- Report times from `date`, not from memory (docx4j-portfolio-9e corrected a start time).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-08. **Enterprise §6.6 item 103 (docx4j-76's: a line broken between a letter and a following $, €,
£, ¥, % or °) is BUILT as `fop/CR-070` on Jason's word here ("yes"), on branch `CR-070-letter-before-prefix-postfix`
cut from `2.12-docx4j.4` at 433edd4c0 (code cf337f2d0, docs a1ac03c11), and GATED PASS by docx4j-76 on drop r112:
b615 against b613 (docx4j `VERSION_17_3_9` at a0a5cb735 on `.3`), 14 movers, all gains (+57 lines), every event count
equal; Word's round w1 111 of 111 cells; 4801 and 6298 keep their edge break. b615 on r112 is the fork's baseline. Not
merged: the merge, a fast-forward of `2.12-docx4j.4` to the branch's head, is Jason's.** The pass is in CR-070 §7.
**MERGED 2026-12-08** to `2.12-docx4j.4` by fast-forward at ca18f841b on Jason's word ("merge"); record commit a202f7b33,
the merged head's release jars equal r112's; registry `fop/CR-070` done (portfolio 277356f). Item 103's close sent to
docx4j-76. **Then, on Jason's word, CR-070 §9:** Word mode's backslash and per-cent rules (`noBreakBetween`'s backslash
clause, `noBreakBeforePerCent`) retired on branch `CR-070-retire-word-rules` (bb7078096), docx4j reaching only
`breakBefore`; drop r113 equal to r112 on all 556 corpus documents and the probe; MERGED to `2.12-docx4j.4` by
fast-forward at f1038666f on Jason's word ("yes", no gate), the release jars r113's. Ask
docx4j-portfolio for a memory slot before any corpus run (memory note).
- **The fix, Apache's:** FOP's pair table is from before Unicode 9.0 (UAX #14 revision 37 added `(AL|HL) x (PR|PO)` to
  LB24; not 8.0, as docx4j's notes said). AL x PR and AL x PO are now indirect, both modes, edited by hand in
  `LineBreakPairTable.txt` and `LineBreakUtils.PAIR_TABLE`: never regenerate, the generator downloads current
  Unicode data. In Word mode a too-wide letter-sign token now breaks at the edge, as Word's round dx17-lb24-w2 does.
- **Before the build,** Jason held it ("Not yet", then "docx4j-76's round first") until Word's round w2 settled a
  conflict: docx4j's September reading that Word breaks before a `$` (corpus real 4801 and 6298's
  `$table.temps_ligne$`) was Word's edge break of a token 1.25pt wider than its cell.
- **Measured:** CI's command 4351/0, checkstyle 0, spotbugs 0. Word's round w2 197 of 207 cells (r111 96; the misses
  docx4j's cell measure at a knife edge). The 556 corpus documents against r111: 540 the same, 16 changed, all breaks at
  a letter-sign seam (CR-070 §5; `corpus/run112.sh`, `cmp112.py`, `out112/` for the next drop).
- **Upstream, Jason's:** JIRA draft `docs/upstream/lb24-letter-prefix-postfix.txt`; branch
  `FOP-lb24-letter-prefix-postfix` (fac941b0f) in `../fop-upstream-wt`, local (main 3734/0); the worktree's target jars
  are that branch's now.
- **Recorded:** item 103's Fork line sent to docx4j-76 (it holds the Enterprise file). Registry: `fop/CR-070`
  in_progress, baselined at a1ac03c11, and `fop/release-2.12-docx4j.4` proposed on it (portfolio c8042b3).
- **Keep the working tree on `CR-070-letter-before-prefix-postfix` until the merge:** tasks.py reads the doc from it.
- **At the merge**, in its record commit: CR-070's head block (merged, Registry done), the `.4` release note's gate
  line, item 103 closed (`git status` first). Then the registry's done, with a re-baseline.
- **Tools:** `~/fop-session-tools/2026-12-08-cr070/` (`topdf.sh`, `cmpprobe2.py`, `linediff.py`, `probe/`).

The paragraph that follows is the state before it, kept.

Last updated 2026-12-06, after the release. **`2.12-docx4j.3` is RELEASED** to Maven Central (CR-055 to CR-069), by
Jason from the pushed branch at the version commit 1ebcdfac1, tagged `v2.12-docx4j.3` there (annotated, made here,
pushed on Jason's word). **Work is now on `2.12-docx4j.4`** (`2.12-docx4j.4-SNAPSHOT`), cut here on Jason's word from
1ebcdfac1; its first commit closes the `.3` release note, records the tenth release in `docs/developer/releasing.md`,
marks CR-055 to CR-069 released and adds the branch to CI's lists. Jason pushed it at 433edd4c0 (CI run 47628132540,
green on JDK 8 to 25).
- **Verified from Central:** the classes are r111's (b610) byte for byte, core, events and util; 41 capabilities;
  17 signatures by `C641C2A9AFA87A3B`. Core sha256 67590494....
- **docx4j 17.3.8 takes `.3`** (Jason: "3 will be on Central first"). docx4j-76's read of the Central jars, b611
  against b610, had 0 movers and every event count equal. **b610 and b611 (byte for byte the same) are the
  baseline.** docx4j's commit moving
  the pin is 5c5773b3c on `VERSION_17_3_8` (pushed there), named in the `.3` release note's header.
- **Registry:** `fop/release-2.12-docx4j.3` done (portfolio 5c27fa5; its note amended for the pushed tag, b611 and
  `.4` at 431c8e0). CR-055 to CR-069 re-baselined at 556510244, their head blocks marked released (portfolio 431c8e0).
- **Nothing is ordered for `.4`.** Still open, not ordered: Word's float-gap-words case 4; round 5's V2 losses; round
  4's V2 (item 95) and cb56cc892d (item 94); round 8's page counts against Word's; CR-068 §6's limit.
- **Jason's:** the push of `2.12-docx4j.4`; the JIRAs, pushes and pull requests for CR-063 and CR-064 (and whether item
  96's JIRA joins CR-061's), CR-061 and CR-062, U5 and CR-054.
- **The next drop's corpus check:** against r111's PDFs, `~/fop-session-tools/2026-11-18-cr050/corpus/out111/`.

The paragraph that follows is the state before the release, kept.

Last updated 2026-12-02, after the merge. **`fop/CR-069` (Enterprise §6.6 item 102, docx4j-76's 9775 %GASSAFE%) is
MERGED to `2.12-docx4j.3` by fast-forward at c2cbf1a67**, on Jason's word here ("merge"), after docx4j-76's gate b610 on
r111. **b610 on r111 is the fork's baseline.** Unreleased, local: `2.12-docx4j.3` (CR-055 to CR-069) is unpushed.
- **The merged head's unsigned release build** (`-Prelease clean verify -DskipTests -Dgpg.skip=true`, `JAVA_HOME` set)
  has jars equal to r111's, entry for entry.
- **Recorded in the merge's record commit:** CR-069's head block (merged, Registry done) and the `.3` release note's
  entry and gate line. Enterprise item 102 closed in the fork (89644b7). Registry: `fop/CR-069` done, re-baselined at
  378691e12 (portfolio 81e9b21); `fop/release-2.12-docx4j.3` proposed, nothing blocking it.
- **Git:** the working tree is on `2.12-docx4j.3`; the feature branches are local.
- **Still open, not ordered:** Word's float-gap-words case 4 (a word wider than the column beside a float set all
  below it: CR-023's mark for a line wider than the column); round 5's V2 losses (set aside by Jason); round 4's V2
  (item 95) and cb56cc892d (item 94); the page counts of round 8's documents against Word's; CR-068 §6's limit.
- **Jason's:** the push of `2.12-docx4j.3`; the `.3` release; the JIRAs, pushes and pull requests for CR-063 and CR-064
  (and whether item 96's JIRA joins CR-061's), CR-061 and CR-062, U5 and CR-054.
- **The next drop's corpus check:** against r111's PDFs, `~/fop-session-tools/2026-11-18-cr050/corpus/out111/`.

The paragraph that follows is the state before the merge, kept.

Last updated 2026-12-02, later that night. **Enterprise §6.6 item 102 is BUILT as `fop/CR-069` on Jason's word here
("build it"), on branch `CR-069-emergency-break-read-again` cut from `2.12-docx4j.3` at d3b4d0e59 (code f8ec07f59, docs
79f248fec), and GATED PASS by docx4j-76 on drop r111: b610 against b609, four movers, all gains (8371 +3, 9775 +2,
2451 +4 in real3 and real-c2), `linebig` 115 to 76 and `line` 7127 to 7125, every other event count equal. b610 on
r111 is the fork's baseline. Not merged: the merge, a fast-forward of `2.12-docx4j.3` to the branch's head, is
Jason's.** The pass is recorded in CR-069 §7 (af9ec57e8) and item 102 (Enterprise fa8ced4).
- **The fix:** `WordLineLayoutManager.brokenBefore`: the emergency break leaves a word an earlier pass already marked
  as it is. Tests `EmergencyBreakReadAgainTestCase` (Word mode, four shapes fail without it, a guard), and
  `OverflowBesideFloatTestCase`'s wider-than-the-column case rewritten (broken beside the float, the rest below).
  CR-031 §6 and §10 carry the corrected cause.
- **Drop r111:** `~/fop-renderers/r111-CR-069-f8ec07f59/` (core sha256 f5ec84c2b8d4...; util and events r110's).
  - CI's command 4345/0, checkstyle 0, spotbugs 0.
  - 9775 at Word's break; 556 corpus against r110: 553 the same, 2451 and 8371 the URLs (`corpus/run111.sh`,
    `cmp111.py`, `out111/` for the next drop); r111 equals the overlay on all 556.
  - Rounds 4, 5, 8, 9 as r110 but round 4's 4a9d695a5e (three ellipsis runs, 18 characters r110 put off the page).
  - Pass: 9775 at Word's break, movers only words broken within their measure, others unchanged, events equal but
    overflow warnings falling.
- **Recorded:** Enterprise bf24d4d (item 102) and a60d452 (its Fork line). Registry: `fop/CR-069` in_progress,
  baselined at 79f248fec; release `.3` depends on it, retitled "CR-055 to CR-069", still proposed (portfolio 52dea1e).
- **Keep the working tree on `CR-069-emergency-break-read-again` until the merge:** tasks.py reads the doc from it.
- **At the merge**, in its record commit: CR-069's head block (merged, Registry done), the `.3` release note's gate
  line and entry, Enterprise item 102 closed (`git status` first). Then the registry's done, with a re-baseline.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-02, night. **docx4j-76's %GASSAFE% report (corpus real3 9775, page 2) is READ and RECORDED as
Enterprise §6.6 item 102 (Enterprise bf24d4d, agreed with docx4j-76), nothing built.** Jason's word in docx4j-76's session
was an investigation ("have a look ... feel free to do some probes"), not an order; docx4j-76 puts the fix to him and
relays his word.
- **The fork's own,** Word mode's emergency break (`WordLineLayoutManager.emergencyBreaks`, since `fop/CR-031`, in every
  release since `2.12-docx4j.1`). A line manager keeps its paragraphs; a block laid out again (handleFloatLayout's re-read
  at a float's or obstacle's edge, a change of page width) is broken again from them. The second pass reads its own
  earlier split as one over-long word (the breaks between the characters are auxiliary), marks the boxes as a new word
  while the breaks keep the old mark, and `emergencyUsable` refuses them all: the word is set whole, past its measure.
- **Silent loss in released renderers:** 2451's and 8371's reference-list URLs, 170 and 84 characters off the page.
  CR-031 §10's open float case (Enterprise item 8) is this fault; its recorded cause was wrong.
- **Fix sketch** (overlay `~/fop-session-tools/2026-12-02-gassafe/fork/fix/`): skip a word an earlier pass already marked.
  9775 breaks as Word; corpus 553 of 556 the same, the other three those URLs; a 60-FO sweep's 24 fixed. Building it
  waits on Jason's word. If built: rewrite `OverflowBesideFloatTestCase.aWordWiderThanTheColumnStaysBesideTheFloat`
  (the word is then broken beside the float, the rest below; Word's case 4 still needs CR-023's mark, not proposed).
- **Tools:** `~/fop-session-tools/2026-12-02-gassafe/fork/` (README.txt; cut-down `cut/r0.fo`, plain XSL plus `fox:wrap`).
  Corpus: `corpus/rungassafe.sh`, `cmpgassafe.py`, `outgassafe/`.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-02, after the merge. **`fop/CR-068` (docx4j CR-089 round 9's BA, Enterprise §6.6 item 101) is
MERGED to `2.12-docx4j.3` by fast-forward at 86466083e**, on Jason's word here ("merge"), after docx4j-76's gate b604
on r110. **b604 on r110 is the fork's baseline.** Unreleased, local: `2.12-docx4j.3` (CR-055 to CR-068) is unpushed.
- **The merged head's unsigned release build** (`-Prelease clean verify -DskipTests -Dgpg.skip=true`, `JAVA_HOME` set)
  has jars equal to r110's, entry for entry.
- **Recorded in the merge's record commit:** CR-068's head block (merged, Registry done) and the `.3` release note's
  entry and gate line. Enterprise item 101 closed in the fork (eb6ed8f). Registry: `fop/CR-068` done, re-baselined at
  ef45c4b5c (portfolio ec1d9f9); `fop/release-2.12-docx4j.3` proposed, nothing blocking it.
- **Git:** the working tree is on `2.12-docx4j.3`; the feature branches are local.
- **Still open, not ordered:** round 5's V2 losses (set aside by Jason); round 4's V2 (item 95) and cb56cc892d (item
  94); the page counts of round 8's documents against Word's (AW 2 to 1, AX 6 to 14, AY 6 to 16), unread; CR-068 §6's
  limit (a less even balance where the best one ends a column right after carried rows), unmeasured.
- **Jason's:** the push of `2.12-docx4j.3`; the `.3` release; the JIRAs, pushes and pull requests for CR-063 and CR-064
  (and whether item 96's JIRA joins CR-061's), CR-061 and CR-062, U5 and CR-054.
- **The next drop's corpus check:** against r110's PDFs, `~/fop-session-tools/2026-11-18-cr050/corpus/out110/`.

The paragraph that follows is the state before the merge, kept.

Last updated 2026-12-02, later. **docx4j CR-089 round 9's BA (Enterprise §6.6 item 101) is BUILT as `fop/CR-068` on
Jason's word here ("build fop/CR-068"), on branch `CR-068-trial-carried-elements` cut from `2.12-docx4j.3` at 5fb8f3c8c
(code 7a14f252f, docs 8ebf74105), and GATED PASS by docx4j-76 on drop r110: b604 against b603, 0 movers, every event
count equal; a621727bdf complete under strict. b604 on r110 is the fork's baseline. Not merged: the merge, a
fast-forward of `2.12-docx4j.3` to the branch's head, is Jason's.** The pass is recorded in CR-068 §7 (6d24feb5e) and
item 101 (Enterprise 04166b6).
- **The fix:** `UnequalColumnBalancer.readAgain` declines a break whose position is not on the trial's tree (one among
  the elements carried over to the list), as it declines one in a table: the cap counts as infeasible. Test
  `BalancingTrialCarriedElementsTestCase` (both modes).
- **Drop r110:** `~/fop-renderers/r110-CR-068-7a14f252f/` (core sha256 d33c0ae5eb84...; util and events r109's).
  - CI's command 4340/0, checkstyle 0, spotbugs 0.
  - a621727bdf converts (2 pages, Apache's characters); the 1,188-render sweep all laid out.
  - Rounds 4, 5 and 8 as on r109.
  - The 556 corpus documents all the same as r109's (`corpus/run110.sh`, `cmp110.py`, `out110/`).
  - docx4j-76 ran a621727bdf under strict on r110 before the hand-off: complete.
  - Pass: a621727bdf complete under strict, nothing else moves against b603, events equal.
- **Recorded:** Enterprise 86d3148 (item 101) and 15630ec (its Fork line). Registry: `fop/CR-068` in_progress, baselined
  at 8ebf74105, release `.3` depending on it, retitled "CR-055 to CR-068" (portfolio b98a099). The gate is b604.
- **Keep the working tree on `CR-068-trial-carried-elements` until the merge:** tasks.py reads the doc from it.
- **At the merge**, in its record commit: CR-068's head block (merged, Registry done), the `.3` release note's gate line
  and entry, Enterprise item 101 closed (`git status` first). Then the registry's done, with a re-baseline.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-02. **docx4j CR-089 round 9's BA (a621727bdf) is READ and RECORDED as Enterprise §6.6 item 101
(Enterprise 86d3148, agreed with docx4j-76), nothing built.** On docx4j-76's hand-off of Jason's "Send BA to the fork
for a reading" (`~/fop-session-tools/2026-12-02-cr089-r9/`, README.md; my tools and notes in `fork/`, README.txt).
- **The fork's own,** from `fop/CR-026` phase B (1d6dd8be6, in every release since `2.11-docx4j.6`). A table cut at
  page 1's columns' end carries its remaining elements into page 2's list. Page 2's balancing trial
  (`UnequalColumnBalancer.replayOrigin`) puts those same elements, whose positions name the page breaker's managers, at
  the head of its own list. A capped trial breaking right after them sends `RestartAtLM` walking the trial's chain for the
  page's flow manager: NPE at :108.
- **Reproduce** with `Docx4J.toPDF` (`fork/topdf.sh`), not RenderFo (its mapper misses Source Han Sans CN and the break
  moves). Plain XSL `fork/cut/b32.fo` fails in both modes on r109; r25 lays it out, r26 and r103 fail.
- **No silent variant** (a sweep of 1,188 renders, `fork/sweep/`). No docx4j workaround (near-equal widths written
  equal avoid the document, not the class).
- **Fix sketch** (`fork/fix/`, overlay): `readAgain` declines a break not on the trial's tree, as it does a break in a
  table. Building, as `fop/CR-068`, waits on Jason's word here.

The paragraph that follows is the state before it, kept.

Last updated 2026-12-01, after the merge. **`fop/CR-065` to `fop/CR-067` (docx4j CR-089 round 8: AY, AW, AX;
Enterprise §6.6 items 100, 98, 99) are MERGED to `2.12-docx4j.3` by fast-forward at fd9e74812**, on Jason's word here
("merge"), after docx4j-76's gate b601 on r109. **b601 on r109 is the fork's baseline.** Unreleased, local:
`2.12-docx4j.3` (CR-055 to CR-067) is unpushed.
- **The merged head's unsigned release build** (`-Prelease clean verify -DskipTests -Dgpg.skip=true`, `JAVA_HOME` set)
  has jars equal to r109's, entry for entry.
- **Recorded in the merge's record commit:** the three head blocks (merged, Registry done) and the `.3` release
  note's entries and gate line. Enterprise items 98 to 100 closed in the fork (372f157). Registry: the three done,
  re-baselined at 24cf4a345 (portfolio 3d96f9e); `fop/release-2.12-docx4j.3` proposed, nothing blocking it.
- **Git:** the working tree is on `2.12-docx4j.3`; the feature branches are local.
- **Still open, not ordered:** round 5's V2 losses (set aside by Jason); round 4's V2 (item 95) and cb56cc892d (item
  94); the page counts of round 8's documents against Word's (AW 2 to 1, AX 6 to 14, AY 6 to 16), unread.
- **Jason's:** the push of `2.12-docx4j.3`; the `.3` release; the JIRAs, pushes and pull requests for CR-063 and CR-064
  (and whether item 96's JIRA joins CR-061's), CR-061 and CR-062, U5 and CR-054.
- **The next drop's corpus check:** against r109's PDFs, `~/fop-session-tools/2026-11-18-cr050/corpus/out109/`.

The paragraph that follows is the state before the merge, kept.

Last updated 2026-12-01, later. **docx4j CR-089 round 8's AW, AX and AY (Enterprise §6.6 items 98 to 100, all the
fork's own and in released `.2`) are BUILT as `fop/CR-065` (AY), `fop/CR-066` (AW) and `fop/CR-067` (AX), stacked on
`2.12-docx4j.3` (ea87b033d), and GATED PASS by docx4j-76 on drop r109: b601 against b600 (r108), 0 movers, every
event count equal; the three complete under strict. b601 on r109 is the fork's baseline. Not merged: the merge into
`2.12-docx4j.3`, a fast-forward to `CR-067-nested-anchor-restart`'s head, is Jason's.** Ordered by Jason
here: "build the fixes; you pick the order" (AY first: a table silently not drawn since `2.11-docx4j.6`; then AW,
two lines silently joined; then AX). Read first by three forks of this session, each re-checked here
(`~/fop-session-tools/2026-12-01-cr089-r8/fork/`, README.txt; aw/, ax/, ay/).
- **`fop/CR-065`** (branch `CR-065-balancing-trial-grid-units`, code 9be580055), from `fop/CR-026` phase B: the
  balancing trials' table managers left their cell managers and elements on `PrimaryGridUnit`, and the page drew its
  cells from the last trial's. The trials now run as a layout trial of the grid units' (`beginLayoutTrial`), which
  gives the state back. Test `BalancingTrialGridUnitsTestCase`.
- **`fop/CR-066`** (stacked, code 2f7e0c3f6), from `fop/CR-024` phase B: Word mode's soft-return merge indexes were
  cleared only at sequence 0, which a band's edge restart can cut. Now cleared at each pass's start (seam
  `LineLayoutManager.beforeLineBreaks`). Test `SoftReturnMergeRestartTestCase`.
- **`fop/CR-067`** (stacked, code 51ccbf2be), from `fop/CR-024` §11.12: a nested float's anchor box carries no
  position, and `handleFloatLayout` made the inner block its own restart child. A block now restarts at the child its
  following elements name (`childNamedAfter`). Test `NestedFloatAnchorRestartTestCase`.
- **Drop r109:** `~/fop-renderers/r109-CR-067-51ccbf2be/` (core sha256 44c5ce0c13cc...; util and events r108's).
  - CI's command 4337/0.
  - Round 8's three convert (2, 6, 6 pages); rounds 4 and 5 as on r108.
  - The 556 corpus documents all the same as r108's (`corpus/run109.sh`, `cmp109.py`, `out109/`).
  - Pass: the three complete under strict, nothing else moves against b595, events equal. A mover may be a silent
    variant now right; read it before calling a fail.
- **Recorded:** Enterprise 8e6ae44 (items 98 to 100) and 809cdad (Fork lines). Registry: the three in_progress,
  baselined at 7daae0609, `.3` depending on them, retitled "CR-055 to CR-067" (portfolio 468e1f0).
- **Keep the working tree on `CR-067-nested-anchor-restart` until the merge:** tasks.py reads the docs from it.
- **At the merge**, in its record commit: the three head blocks (merged, Registry done), the `.3` release note's gate
  line and entries, Enterprise items 98 to 100 closed (`git status` first). Then the registry's done, with a
  re-baseline.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-30, after the merge. **`fop/CR-063` and `fop/CR-064` (docx4j CR-089 round 5: AD, item 96; V3,
item 97) are MERGED to `2.12-docx4j.3` by fast-forward at cc2465b9a**, on Jason's word here ("merge"), after
docx4j-76's gate b595 on r108. **b595 on r108 is the fork's baseline.** Unreleased, local: `2.12-docx4j.3` (CR-055 to
CR-064) is unpushed.
- **The merged head's unsigned release build** (`-Prelease clean verify -DskipTests -Dgpg.skip=true`, `JAVA_HOME` set)
  has jars equal to r108's, entry for entry.
- **Recorded in the merge's record commit:** both head blocks (merged, Registry done) and the `.3` release note's
  entries and gate line. Enterprise items 96 and 97 closed in the fork (096246a). Registry: both done, re-baselined at
  90b30b676 (portfolio 3cf24a9); `fop/release-2.12-docx4j.3` proposed, nothing blocking it.
- **Git:** the working tree is on `2.12-docx4j.3`; the feature branches are local.
- **Still open, not ordered:** round 5's V2 losses (f3e7a54724, 4346e5a5d7, set aside by Jason); round 4's V2 (item
  95) and cb56cc892d (item 94, Apache's mark-to-base); CR-063 §6 and CR-064 §6's limits, unmeasured.
- **Jason's:** the push of `2.12-docx4j.3`; the `.3` release; the JIRAs, pushes and pull requests for CR-063 and
  CR-064 (`FOP-recovery-node-positions` e9c4ca691, `FOP-png-profile-colour-type` f628777bc), and whether item 96's
  JIRA joins CR-061's; CR-061 and CR-062's (`FOP-footnotes-after-restart` 741d6e3e9, `FOP-ligature-anchor-components`
  a2f5d3382), U5's and CR-054's.
- **The next drop's corpus check:** against r108's PDFs, `~/fop-session-tools/2026-11-18-cr050/corpus/out108/`.
- `../fop-upstream-wt`'s target jars are `FOP-png-profile-colour-type`'s or `FOP-recovery-node-positions`', not
  `main`'s: rebuild `main` there before using round 4's or round 5's `syn/cli.sh main`.

The paragraph that follows is the state before the merge, kept.

Last updated 2026-11-29, late night. **docx4j CR-089 round 5's AD and V3 are BUILT as `fop/CR-063` and `fop/CR-064`,
stacked on `2.12-docx4j.3` (bb26ddd81), and GATED PASS by docx4j-76 on drop r108: b595 against b594, 0 movers,
every event count equal; both documents complete under strict. b595 on r108 is the fork's baseline. Not merged: the
merge into `2.12-docx4j.3`, a fast-forward to `CR-064-png-profile-colour-type`'s head, is Jason's.** Ordered by Jason
here: "build a fork fix for item 96 and item 97".
- **`fop/CR-063`** (branch `CR-063-recovery-node-positions`, code 098bbdf8f), item 96, Apache's. Where
  `recoverFromTooLong` inserts its penalty, the nodes made before move on with their elements
  (`BreakingAlgorithm.elementInsertedAtHead`), and `KnuthNode.position` is no longer final. Tests:
  `RecoveryNodePositionsTestCase` (both modes) and `footnote_tall-first-box.xml`.
- **`fop/CR-064`** (stacked, code 3920af8b0), item 97. A colour PNG's model built on a non-RGB profile has its profile
  ignored, with a warning, and its samples read as RGB (`render.RawPNGColorModel`, used by the PDF adapter and the
  PostScript path). Test: `RawPNGProfileColourTypeTestCase`.
- **Drop r108:** `~/fop-renderers/r108-CR-064-3920af8b0/` (core sha256 ec51ff0c4fda...; util and events r107's files).
  - CI's command: 4330 tests, 0 failures.
  - Both round 5 documents convert, and round 4's eleven as on r107.
  - r108 against r107 on the 556 corpus documents: all the same (`corpus/run108.sh`, `cmp108.py`, `out108/` for the
    next drop).
  - Pass: the two documents complete under strict, nothing else moves against b591, and events are equal.
- **Upstream, Jason's:**
  - JIRA drafts `docs/upstream/recovery-node-positions.txt` and `png-profile-colour-type.txt`.
  - Branches `FOP-recovery-node-positions` (e9c4ca691; fop-core 3735/0 on `main`) and `FOP-png-profile-colour-type`
    (f628777bc) in `../fop-upstream-wt`, local.
  - CR-061's draft is revised for item 96.
  - The worktree's target jars are no longer `main`'s.
- **Recorded:** Enterprise 2683dfc, items 96 and 97's Fork lines. Registry: `fop/CR-063` and `fop/CR-064`
  in_progress, head blocks baselined at c1f9d4ff6. `fop/release-2.12-docx4j.3` depends on them and is retitled "CR-055
  to CR-064", still proposed (portfolio de688df). docx4j-portfolio-9e baselined only the two keys, not `accept`, which
  would also accept identifier/CR-001's change.
- **Keep the working tree on `CR-064-png-profile-colour-type` until the merge:** tasks.py reads the docs from it.
- **At the merge**, in its record commit: both head blocks (merged, Registry done), the `.3` release note's gate line,
  and Enterprise items 96 and 97 closed (`git status` first). Then the registry's done, with a re-baseline.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-29, night. **docx4j CR-089 round 5 (AD de9e9b36cc, V3 dfa5245504) is REPRODUCED and RECORDED, nothing
built**, on docx4j-76's hand-off of Jason's "send AD and V3 to the fork" (`~/fop-session-tools/2026-11-29-cr089-r5/`,
README.md; my tools in `fork/`, README.txt). Enterprise §6.6 items 96 and 97 (Enterprise 11de49c). Building waits on
Jason here.
- **AD, item 96, Apache's:** `BreakingAlgorithm.recoverFromTooLong` inserts a zero penalty at index 0, and every node
  made before it, `lastRecovered` among them, keeps a position one short. The roll-back after `getMaxRecoveryAttempts`
  restarts from `lastRecovered`. Where its stale position names the box citing a note, the note's list is removed and
  the node keeps the note as placed: an IOOBE in `getFootnoteList`. `syn/tall1.fo` (11 lines) fails on Apache 2.12,
  main 8c1244295 and r107's stock layout. The document reaches it only in Word mode: `boundKeepChains`' 900 penalty
  puts a legal break right after its 757.8pt box.
  - **CR-061's JIRA draft must be revised before posting.** It says the `updateData2` guard was found only through the
    fork's extension, but plain FOP reaches that read by this route; a note is at the head of the draft.
- **V3, item 97:** xmlgraphics-commons' `PNGFile` builds an RGB PNG's colour model on its CMYK `iCCP` profile (4
  components); FOP's `ImageRawPNGAdapter` reads 4 bytes a pixel from rows of 3. Apache 2.12, main and r107 alike.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-29, after the merge. **`fop/CR-060` to `fop/CR-062` (docx4j CR-089 round 4: AE, T2, AD, AF) are
MERGED to `2.12-docx4j.3` by fast-forward at f79271f78**, on Jason's word here ("merge"), after docx4j-76's gate b591
on r107. **b591 on r107 is the fork's baseline.** Unreleased, local: `2.12-docx4j.3` (CR-055 to CR-062) is unpushed.
- **The merged head's unsigned release build** (`-Prelease clean verify -DskipTests -Dgpg.skip=true`, `JAVA_HOME` set)
  has jars equal to r107's, entry for entry.
- **Recorded in the merge's record commit:** the three head blocks (merged, Registry done) and the `.3` release
  note's entries and gate line. Enterprise items 90 to 93 closed in the fork (23691d9). Registry: the three done,
  re-baselined at c6bd3c720 (portfolio f146a10); `fop/release-2.12-docx4j.3` proposed, nothing blocking it.
- **Still open, not ordered:** cb56cc892d (item 94, Apache's mark-to-base) and V2 (item 95, docx4j's picture
  pre-check, which docx4j-76 puts to Jason).
- **Jason's:** the push of `2.12-docx4j.3`; the `.3` release; the JIRAs, pushes and pull requests for CR-061 and
  CR-062 (`FOP-footnotes-after-restart` 741d6e3e9, `FOP-ligature-anchor-components` a2f5d3382), U5 and CR-054.
- **The next drop's corpus check:** against r107's PDFs, `~/fop-session-tools/2026-11-18-cr050/corpus/out107/`.

The paragraph that follows is the state before the merge, kept.

Last updated 2026-11-29, evening. **docx4j CR-089 round 4's fork classes are BUILT as `fop/CR-060` to `fop/CR-062`,
stacked on `2.12-docx4j.3` (333719050), and GATED PASS by docx4j-76 on drop r107: b591 against b589 (docx4j 9ef7fdf60
on r106), 0 movers, every event count equal; round 4's eleven documents complete under strict. b591 on r107 is the
fork's baseline. Not merged: the merge into `2.12-docx4j.3`, a fast-forward to `CR-062-ligature-anchor-components`'s
head, is Jason's.** At the merge, in its record commit: the three CRs' head blocks (Status merged, Registry done),
the `.3` release note's entries and gate line, Enterprise items 90 to 93 closed (`git status` first); then the
registry's done and one re-baseline through docx4j-portfolio-9e. Ordered by Jason
here ("Fork's 7, then Apache AD (Recommended)": the fork's seven documents, then Apache's four AD, Enterprise §6.6
items for all, upstream ones too). Round 4: 15 documents FOP loses on r106 (`~/fop-session-tools/2026-11-29-cr089-r4/`).
- **`fop/CR-060`** (branch `CR-060-list-start-edge-replay`, code 5bd439abb), AE and T2, the fork's:
  - AE (4a9d695a5e, 5c18f780e3): a deferred band (CR-024 phase B) in a list begun mid-page took the list's start for
    its landing page; the box is now measured from the page's top (`pageTopInList`).
  - T2 (9ea3eebcc6): CR-050's list-start edge restarts a line manager twice at the same position, and the paragraph
    was cut twice: an IOOBE, or with a longer paragraph words lost without a message. **The silent loss is in released
    `.2`** (CR-050 shipped there); no corpus document is known to show it. A replayed restart now puts the paragraph
    back first.
- **`fop/CR-061`** (stacked, code bfeaa59f6), all seven AD, Apache's: `recoverFromTooLong`'s empty-page node held the
  current footnote state; a restart from it kept removed notes' length, and the footnote split read past the last
  list. Apache FOP 2.12 and `main` fail four of them. Plus `updateData2`'s empty-list guard (b1356d9c76).
- **`fop/CR-062`** (stacked, code 270e6b514), AF 18c599f08e: `getLigatureAnchor` read past a ligature's own
  components. Apache's code; the fork's font changes reach it.
- **Upstream, Jason's:** JIRA drafts `docs/upstream/footnotes-after-restart.txt` and `ligature-anchor-components.txt`;
  branches `FOP-footnotes-after-restart` (741d6e3e9) and `FOP-ligature-anchor-components` (a2f5d3382) in
  `../fop-upstream-wt`, local.
- **Recorded only:** cb56cc892d (Apache's mark-to-base past the glyph buffer, Noto Sans Khmer) and V2 (pictures
  xmlgraphics-commons can't read). Not ordered.
- **Drop r107:** `~/fop-renderers/r107-CR-062-270e6b514/` (core sha256 4623570a046a...; util and events r106's). CI's
  command 4320/0; r107 against r106 on the 556 corpus documents, all the same (`corpus/run107.sh`, `cmp107.py`,
  `out107/` for the next drop). Keep the working tree on `CR-062-ligature-anchor-components` until the merge; tasks.py
  reads the docs from it.
- **Recorded:** Enterprise §6.6 items 90 to 95 (f5d433a). Registry: `fop/CR-060` to `fop/CR-062` in_progress, head
  blocks baselined at 48b01f767, `fop/release-2.12-docx4j.3` depending on them, retitled "CR-055 to CR-062"
  (portfolio b660721).
- **Tools:** `~/fop-session-tools/2026-11-29-cr089-r4/fork/` (README.txt). Memory: `cr060-cr062-round4`.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-29, after the merge. **`fop/CR-058` and `fop/CR-059` (docx4j CR-089 phase 5's W and T) are MERGED
to `2.12-docx4j.3` by fast-forward at aaedb99a4**, on Jason's word here ("merge"), after docx4j-76's gate b584 on r106.
**b584 on r106 is the fork's baseline.** Unreleased, local: `2.12-docx4j.3` (CR-055 to CR-059) is unpushed, and origin
has no such branch.
- **The merged head's unsigned release build** (`-Prelease clean verify -DskipTests -Dgpg.skip=true`, JDK 21.0.12.1)
  has jars equal to r106's, entry for entry. It needs `JAVA_HOME` set: without it the javadoc step fails in util and
  the other modules are skipped uncleaned, so their old jars in `target/` compare equal to anything built before.
- **Enterprise:** items 87 and 88 closed in the fork (858df09).
- **Registry:** `fop/CR-058` and `fop/CR-059` done, baselined at 3e57536dc (portfolio 52a0955, registered straight as
  done). `fop/release-2.12-docx4j.3` proposed with no open dependencies, retitled "CR-055 to CR-059" (portfolio
  72e1dd5).
- **The next drop's corpus check:** against r106's PDFs, `~/fop-session-tools/2026-11-18-cr050/corpus/out106/`.
- **Git:** the working tree is on `2.12-docx4j.3`; the feature branches, CR-050 to CR-059, are local.
- **X: Enterprise §6.6 item 89** (2c7058b, on Jason's word: "record the footnote §6.6 line"), open, Apache's. FOP
  refuses a block in an `fo:inline` anywhere under `fo:footnote`, where XSL 1.1 §6.6.7 restricts only the citation
  (the footnote's inline child) and leaders. docx4j's workaround is 5a2d20619 (U+2028 in a note's tables and text
  boxes too). Nothing built, no JIRA. V: ignored, on Jason's word.
- **Jason's:** the push of `2.12-docx4j.3`; the `.3` release; U5's and CR-054's JIRAs, pushes and pull requests.

The paragraph that follows is the state before the merge, kept.

Last updated 2026-11-29, afternoon. **docx4j CR-089 phase 5's fork classes T and W, built as `fop/CR-058` (W) and
`fop/CR-059` (T), are GATED PASS by docx4j-76 on drop r106: b584 against b583 (r105), 0 movers, every event count
equal, the 326 probes identical; round 3 at 0 lost. b584 on r106 is the fork's baseline. Not merged: the merge into
`2.12-docx4j.3`, a fast-forward to `CR-059-trial-replay-widths`'s head, is Jason's.** Ordered by Jason through
docx4j-76 ("do phase 5"). Round 3 (20,000 catalogue documents under strict on r105) lost three documents to the fork.
- **At the merge:** in its record commit, both CRs' head blocks (Status merged, Registry done), the README rows as
  they are, Enterprise items 87 and 88 closed (`git status` first); then the registry's done and one re-baseline
  through docx4j-portfolio-9e. The pass is recorded in CR-059 §7's body and items 87 and 88 (0b1a717).
- **W, `fop/CR-058` (Enterprise §6.6 item 87):** Word mode's `WordLeaders.setLeaderPattern` replaced a tab's leader
  by a run of underscores (hyphens, middle dots) in a `FilledArea` with no adjusting info. A justified line's
  `LineArea.finish` then threw an NPE. The run now takes the replaced area's info.
  - Branch `CR-058-word-leader-adjusting-info`, cut from `2.12-docx4j.3` at 51a28117a; code 646c0a7ad.
- **T, `fop/CR-059` (item 88):** Word mode's emergency break splits an over-long word in place, so CR-026's
  balancing trial, priming its copy at its own column's width, cut it at an index past its end. The breaker now
  records each list's width with each restart, and the trial primes and replays there; a trial that still can't
  read its list again declines.
  - Branch `CR-059-trial-replay-widths`, stacked on CR-058; code 5fff5f8c8, docs 1fff97d03.
- **Drop r106:** `~/fop-renderers/r106-CR-059-5fff5f8c8/` (core sha256 9d9a597186e5...). CI 4308/0; r106 against
  r105 on the 556 corpus documents, all the same (`corpus/run106.sh`, `cmp106.py`, `out106/` for the next drop).
- **Recorded:** Enterprise items 87 and 88 (6b18387; the pass at 0b1a717). Registry: both in_progress, release .3
  depending on them, sent to docx4j-portfolio-9e (no reply yet). Keep the working tree on `CR-059-trial-replay-widths` until the merge;
  tasks.py reads the docs from it.
- **Jason's:** V (an xmlgraphics-commons and JDK fault on a PNG's zTXt method 9; docx4j has an uncommitted workaround):
  a §6.6 item and an XGC JIRA or not. X (FOP's `fo:inline` check stricter than XSL 1.1 §6.6.7 in a footnote body;
  docx4j needs nothing): a §6.6 line or not. The merge, and the older items below.
- **Tools:** `~/fop-session-tools/2026-11-29-cr089-p5/`. Memory: `cr058-cr059-phase5-t-w`.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-29, before Jason's /clear. **Nothing is ordered or running; nothing is owed to another session.**
**`fop/CR-057` is MERGED to `2.12-docx4j.3` by fast-forward at 98f3ca2dc**, on Jason's word here ("merge"), after
docx4j-76's gate b579 on r105. **b579 on r105 is the fork's baseline.** Unreleased, local: `2.12-docx4j.3` (CR-055 to
CR-057) is unpushed, and origin has no such branch. The merged head's unsigned release build has jars equal to r105's,
entry for entry. Enterprise item 85 is closed in the fork (1dd9b38).
- **Registry:** `fop/CR-057` done (portfolio 708a9bb), its head block re-baselined at 51f25af23 (portfolio 7cb34a9);
  `fop/release-2.12-docx4j.3` proposed with no open dependencies. The registry baselines a CR's whole head block,
  Status to Registry: make every change to it in the merge's record commit, and put no portfolio hash in it (memory
  `registry-tracked-head-block`).
- **Git:** the working tree is on `2.12-docx4j.3`, clean but for `.pom.xml.kate-swp` (someone's editor file; leave it).
  The feature branches, CR-050 to CR-057, are local.
- **The next drop's corpus check:** compare against r105's PDFs, `~/fop-session-tools/2026-11-18-cr050/corpus/out105/`
  (`run105.sh`, `cmp105.py`, `cp-r105.txt`; copy them for r106).
- **Jason's:** the push of `2.12-docx4j.3`; the `.3` release; P1's decision (docx4j's, through docx4j-76); U5's and
  CR-054's JIRAs, pushes and pull requests.

The paragraph that follows is the state before the merge, kept.

Last updated 2026-11-29, latest. **docx4j CR-089 phase 4's class O, `fop/CR-057`, is GATED PASS by docx4j-76 on drop
r105: b579 against b578, 0 movers, every event count equal, the 326 probes identical; 7823cf1f and 74c96437 complete
under strict. b579 on r105 is the fork's baseline. Not merged: the merge into `2.12-docx4j.3`, a fast-forward to
`CR-057-measured-header-list`'s head, is Jason's.** Enterprise item 85 records the pass (e786a05). Ordered by Jason through docx4j-76: "go on [with] the rest of phase 4".
- **O, corpus 7823cf1f, the fork's own (from CR-018):** a list in a measured header whose master is first used
  after page 1 overflowed the stack and lost the PDF. The list item asked the page provider for the page being made,
  which was made and measured again without end.
  - The fix: no current element list while a master's regions are measured.
  - Branch `CR-057-measured-header-list`, cut from `2.12-docx4j.3` at 4d2bd16e9; code 204d22ca1, docs 62928af10.
  - Drop `~/fop-renderers/r105-CR-057-204d22ca1/` (core sha256 7f303e58c0c4...).
  - CI 4303/0; r105 against r104 on the 556 corpus documents, all the same.
- **P1, 59355cb3:** not a layout fault. Its 16 linked pictures are fetched with no timeout (Enterprise item 86).
  docx4j's to decide; nothing built here.
- **P2, 74c96437:** U5's shape (53 header rows), fixed by CR-056. It converts on r104.
- **Recorded:** Enterprise items 85 and 86, and P2's line under item 84 (a3534d7). Registry: `fop/CR-057`
  in_progress, and `fop/release-2.12-docx4j.3` depends on it (portfolio 9714578). Keep the working tree on the CR-057 branch until the merge; tasks.py reads the doc from it.
- **Next:** the merge on Jason's word; then the registry's done, with a re-baseline of CR-057's Status line (changed
  at the pass; docx4j-portfolio not yet told, as with CR-055 and CR-056). P1's decision is with Jason through docx4j-76.
- **Jason's, as before:** the push of `2.12-docx4j.3`; the upstream items below.
- **Tools:** `~/fop-session-tools/2026-11-29-cr089-p4/`. Memory: `cr057-measured-header-list`.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-29, end. **docx4j CR-089 U5 and U6 (`fop/CR-055`, `fop/CR-056`) are MERGED to `2.12-docx4j.3`
by fast-forward at 711b21baa**, on Jason's word here ("merge"), after docx4j-76's gate b574 on r104 against b572: 0
movers, every event count equal, the five probes at Word's. **b574 on r104 is the fork's baseline.** Unreleased,
local: `2.12-docx4j.3` is unpushed. The merged head's unsigned release build has jars equal to r104's, entry for
entry. Enterprise items 83 and 84 are closed in the fork. Registry: both done, `fop/release-2.12-docx4j.3` proposed
with no open dependencies (portfolio f9a1d12).
- **Jason's:** the push of `2.12-docx4j.3`; U5's JIRA, the push of `FOP-table-header-taller-than-page` (76894705b)
  and its pull request; CR-054's likewise.

The paragraph that follows is the state before the merge, kept.

Last updated 2026-11-29, later. **docx4j CR-089 U5 and U6 are GATED PASS by docx4j-76 on drop r104: b574 against
b572, 0 movers, every event count equal, the five probes at Word's. b574 on r104 is the fork's baseline. Not merged:
the merge into `2.12-docx4j.3`, a fast-forward to `CR-056-tall-header-once`'s head, is Jason's.** Enterprise items 83
and 84 record the pass (8b3b7eb). Ordered by Jason through docx4j-76 ("yes, send U5 and U6"), after docx4j 17.3.7, as he scheduled.
- **`fop/CR-055` (U6, Enterprise §6.6 item 83), Word mode only:** a repeated table header's footnotes are placed once,
  on the table's first page. Branch `CR-055-header-footnotes-once`, cut from `2.12-docx4j.3` at eb5b8f300, code
  38f69f9aa.
- **`fop/CR-056` (U5, item 84), both modes:** a header taller than the page is laid out once, its rows broken as the
  body's, and the table begins on a new page. Branch `CR-056-tall-header-once`, stacked on CR-055, code 3335ae2f2.
  - Apache's too. The JIRA is drafted (`docs/upstream/table-header-taller-than-page.txt`) and the upstream branch
    `FOP-table-header-taller-than-page` (76894705b) is local; both are Jason's.
- **Measured:**
  - the five probes through docx4j's own FOP path at Word's rows and notes on every page;
  - CI's command 4297/0, checkstyle 0, spotbugs 0;
  - r104 against r103 on the 556 corpus documents, all the same.
- **Drop:** `~/fop-renderers/r104-CR-056-3335ae2f2/` (core sha256 e86047452b27...).
- **Registry:** `fop/CR-055` and `fop/CR-056` in_progress, and `fop/release-2.12-docx4j.3` proposed on both
  (portfolio 1053a81), baselined at 13293fe28. Keep the working tree on `CR-056-tall-header-once` until the merge;
  tasks.py reads the docs from it. (Merged since: the docs are on `2.12-docx4j.3`.)
- **Next:** the merge on Jason's word; then the registry's done, with a re-baseline of both Status lines.
- **Unmeasured, left as they are:** a header that fits but leaves no room for a row; a repeated footer's footnotes.
- **Tools:** `~/fop-session-tools/2026-11-29-u5u6/`. Memory: `cr055-cr056-u5u6`.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-27, after the release. **`2.12-docx4j.2` is RELEASED** to Maven Central, by Jason from the pushed
branch at the version commit ad42bc3c9.
- **Verified from Central:** the classes are r103's (b558) byte for byte; 41 capabilities. The record is in
  `docs/developer/releasing.md`, the ninth release.
- **The tag:** `v2.12-docx4j.2` is on origin, lightweight. Jason kept it ("can stay lightweight").
- **Work is now on `2.12-docx4j.3`** (`2.12-docx4j.3-SNAPSHOT`). Jason cut it from ad42bc3c9. Its first commit adds it
  to CI's lists, closes the `.2` release note, marks CR-039 to CR-054 released, and corrects CR-054 §5 to Word's
  reading.
- **Registry:** `fop/release-2.12-docx4j.2` is done (portfolio 7be2de5).
- **docx4j's read of the Central jars passed:** gate b559 against b558, 0 movers, events equal.
- **docx4j builds on `.2`** from e39dd7ddf on VERSION_17_3_7 (unpushed there, 2026-11-28), for docx4j 17.3.7. Its 33
  stale tests now run with each capability off and on, and its copy of the attribute names has `.2`'s 10 new ones. The
  `.2` release note names the commit. Nothing more is needed from the fork for 17.3.7.
- **Nothing is ordered for `.3`.** After 17.3.7, docx4j CR-089 U5 and U6 (Jason: "U6 after 17.3.7, with U5"):
  - U5: a table header taller than a page;
  - U6: a footnote in a repeated header, placed once (Enterprise §6.6 item 83).
- **Jason's:** CR-054's JIRA, the push of `FOP-footnote-fixed-block-container` and its pull request; the older upstream
  items below.

The paragraph that follows is the state before the release, kept.

Last updated 2026-11-27, end. **`fop/CR-053` and `fop/CR-054` are MERGED to `2.12-docx4j.2` by fast-forward at
b31eca0c6**, on Jason's word here ("merge"), after docx4j-76's gates (the control b556 on r101; b557 on r102; b558 on
r103). **b558 on r103 is the fork's baseline.** Unreleased, local: the branch is past origin's e888ec74f.
- **`.2` is ready for release.** The merged head's unsigned release build matches r103's jars entry for entry. The
  readiness summary went to docx4j-76.
- **Enterprise:** items 81 and 82 are closed in the fork.
- **Registry:** `done` for both, and the release entry's notes, went to docx4j-portfolio-9e.
- **Jason's:**
  - the push, the version commit, the deploy and the tag (`docs/developer/releasing.md`);
  - CR-054's JIRA (`docs/upstream/footnote-fixed-block-container.txt`), the push of `FOP-footnote-fixed-block-container`
    (cbc2163e0) and its pull request;
  - a Word probe of a note cited in a repeated header row (CR-054 §5), which docx4j-76 offers.
- **Not for `.2`:** docx4j CR-089 U5, a table header taller than a page; docx4j-76 sends Word's probes after 17.3.7.

The paragraph that follows is the state before the merge, kept.

Last updated 2026-11-27, later. **`.2` is HELD for `fop/CR-053` (class H) and `fop/CR-054` (class I), both from docx4j
CR-089. Jason ruled through docx4j-76 that both go into `.2`: "yes, H should go into 2.12-docx4j.2" and "class I should go
into 2.12-docx4j.2". Both are GATED PASS by docx4j-76: the control b556 on r101, b557 on r102 and b558 on r103, each 0
movers with every event count equal, and both documents convert. b556 to b558 are the fork's baselines. Neither is
merged: the merge, a fast-forward of `2.12-docx4j.2` to CR-054's head, is on Jason's word.**
- **CR-053:**
  - The fault: Word mode's `fixLetterSpaces` asked `MinOptMax.mult` for a negative factor on a letter-spaced ligature or
    conjunct.
  - The fix: the merged letter spaces come off, one per glyph as painted. Word's spacing is unmeasured.
  - Branch `CR-053-letter-spaces-per-glyph`, cut from `2.12-docx4j.2` at a4c311b32. Code 3d15d3b17.
  - Drop `~/fop-renderers/r102-CR-053-3d15d3b17/`. CI 4279/0.
- **CR-054:**
  - The fault: a footnote in a fixed-bpd block-container hit an NPE in `handleFootnotes`. Apache's too.
  - The fix: the container's box carries the footnotes.
  - Branch `CR-054-footnote-in-fixed-container`, stacked on CR-053. Code 40aff6be3.
  - Drop `~/fop-renderers/r103-CR-054-40aff6be3/`, with both fixes. CI 4286/0.
  - Upstream: branch `FOP-footnote-fixed-block-container` (cbc2163e0) and the JIRA draft
    `docs/upstream/footnote-fixed-block-container.txt`. Both are local; filing, the push and the pull request are Jason's.
- **The corpus:** r102 against r101 and r103 against r102, all 556 documents the same.
- **Enterprise:** items 81 and 82 (582693f, 209398b).
- **Registry:** `fop/CR-053` and `fop/CR-054` sent to docx4j-portfolio-9e.
- **Next:**
  - the merge of CR-054's head into `.2` by fast-forward, on Jason's word;
  - then the release note, Enterprise items 81 and 82, the registry's done, and a fresh readiness summary to docx4j-76.
- **Not for `.2`:** docx4j CR-089 U5, a table header taller than a page, which FOP repeats on every page and Word
  doesn't. docx4j-76 sends Word's probes after 17.3.7.
- **Tools:** `~/fop-session-tools/2026-11-27-lmiter/` (`h/`, `i/`). Memory: `cr053-cr054-phase0-renderer-cases`.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-27, latest. **`fop/CR-052` is MERGED to `2.12-docx4j.2` by fast-forward at 985a2e606**, on Jason's
word through docx4j-76 ("tell the fork to merge"), after docx4j-76's gate on r101. **b552 and b553 on r101 are the
fork's baselines.** Unreleased, local: the branch is 8 commits past origin's e888ec74f.
- **`.2` is ready for release again.** The merged head's unsigned release build matches r101's jars entry for entry.
  The fresh readiness summary went to docx4j-76.
- **Jason's:** the push, the version commit, the deploy and the tag (`docs/developer/releasing.md`).

The paragraph that follows is the state before the merge, kept.

Last updated 2026-11-27. **`fop/CR-052` (Enterprise §6.6 item 80, docx4j CR-089's `LMiter` `NoSuchElementException`)
is GATED PASS by docx4j-76 on drop r101: control b552 (r100) and candidate b553 (r101), both 0 movers with events
equal, and both documents convert. **b552 and b553 are the fork's baselines.** Built on branch
`CR-052-edge-restart-resolves`, cut from `2.12-docx4j.2` at f82d1753e (code 295c20ee2), drop
`~/fop-renderers/r101-CR-052-295c20ee2/`. Not merged: the merge is on Jason's word.**
- **Ordered by Jason through docx4j-76:** "tell the fork to fix now for this release, FOP's LMiter as described in
  CR-089". So **`2.12-docx4j.2` waits for it**, and the readiness summary sent the same morning is withdrawn.
- **The two faults, both the fork's:**
  - a list item's label left to be read again at a restart after Word mode's trailing leading;
  - a page's start between a table's rows taken as a band's edge.
  See CR-052.
- **Measured:**
  - CI 4278/0;
  - both documents lay out through `Docx4J.toPDF`;
  - r101 against r100 on 556 corpus documents: all the same.
- **Next:**
  - the merge on Jason's word (Enterprise item 80 records the pass, c59e4dc);
  - then a fresh readiness summary to docx4j-76.
  - The `.2` release note already has the entry. Registry: `fop/CR-052` sent to docx4j-portfolio-9e.
- **Also on the branch:** the README row for `fop/CR-051`, which `.2` was missing.
- **Tools:** `~/fop-session-tools/2026-11-27-lmiter/`.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-19, before Jason's /clear. **Nothing is ordered or running; nothing is owed to another session.**
- **Git:** `2.12-docx4j.2` is clean. The CLAUDE.md commits after e888ec74f (67839551a and this one) are local; they go
  up with Jason's next push.
- **Registry:** `fop/CR-050` and `fop/CR-051` are done; nothing is pending for docx4j-portfolio.
- **Open, Jason's:** the `.2` release (`docs/developer/releasing.md`); CR-049 part A's JIRA, upstream push and pull
  request; the older upstream items below.
- **/tmp:** cleaned on 2026-11-19, about 708 MB; every session scratchpad is deleted. No tool here names /tmp any more:
  - CR-050's overlay scripts and their classpaths are in `~/fop-session-tools/2026-11-18-cr050/build/`;
  - the corpus classpaths `corpus/cp-r*.txt` name docx4j's jars, copied to `corpus/docx4j-jars/`;
  - the PDF comparer is `corpus/bytes93.py`.
  - The older paragraphs' scratchpad paths are gone.
- **CR-049's rule is not a line-height rule** (docx4j-cc's question for docx4j CR-082, 2026-11-19). It sets only a PDF
  font descriptor's `/Ascent` and `/Descent`. Word's line height is docx4j's `org.docx4j.fonts.WordLineMetrics`.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-18, after the push. **`2.12-docx4j.2` is PUSHED** to origin at e888ec74f on Jason's word ("push").
It went from 693886f8b, a fast-forward of 69 commits: CR-046 to CR-051 and CR-050's §16 and §17. CI is green on Java 8,
11, 17, 21 and 25 (run 44219297372). The feature branches are local. **Still unreleased:** the `.2` release is
Jason's (`docs/developer/releasing.md`).

The paragraph that follows is the state before it, kept.

Last updated 2026-11-18, closing. **`fop/CR-051` and CR-050 §17 are MERGED to `2.12-docx4j.2` by fast-forward at
32014f31a**, on Jason's "yes", after docx4j-cc's gates on drop r100: control b544 0 movers, events equal; candidate
b545 0 movers. **b544 and b545 on r100 are the fork's baselines.** Unreleased, local. docx4j 40eaeeee0 fixed f01 (its
frames), so every probe of Word's CR-050 rounds is at Word's place but s05 (the font's label wrap). Nothing is
ordered. Open, Jason's: the push of `2.12-docx4j.2` and the `.2` release.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-18, end. **Drop r100** (branch `CR-051-frame-band-share`, 38d6a68e0,
`~/fop-renderers/r100-CR-051-38d6a68e0/`) is handed to docx4j-cc for one gate; not merged. Jason: "Both in one drop".
- `fop/CR-051` (cbd2378ec): a paragraph an unmarked band (a frame's) pushes keeps only its share of the gap. Word's
  f02.
- CR-050 §17 (38d6a68e0): an allowOverlap move fits on the page, not only in the column. Word's cr050-fits.
- CI 4275/0; the corpus against r93 all the same; every probe of Word's rounds at Word's places but the known four.
- Also 2f178a233: §16's merge date corrected to 2026-11-18. The registry is re-baselined there (portfolio 8ca77cc), and
  CR-051 is registered (portfolio 9df2f8f).

The paragraph that follows is the state before it, kept.

Last updated 2026-11-18, latest. **CR-050 §16 is MERGED to `2.12-docx4j.2` by fast-forward at adda172dc**, on Jason's
"yes", after docx4j-cc's gates on drop r99 (control b539 0 movers; candidate b540 0 movers against b538). **b539 and
b540 on r99 are the fork's baselines.** Unreleased, local. Next: `fop/CR-051`, drafted and ordered to build now.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-18, later still. **CR-050 §16 is at drop r99** (branch `CR-050-side-by-side`, 1bd1ad59f,
`~/fop-renderers/r99-CR-050-1bd1ad59f/`), handed to docx4j-cc for one gate; not merged.
- **What it is:** the stacking fix (sb02) and Word's allowOverlap="0" (right edge, else left edge, else below).
- **Measured:** every probe of Word's rounds cr050-overlap and cr050-overlap2 at Word's places; CI 4273/0; the corpus
  against r93 all the same.
- **Then:** the merge on Jason's word, and `fop/CR-051` (the share below an unmarked band, from Word's f02;
  `docs/developer/change-requests/CR-051-frame-band-share.md`), drafted and ordered, to build after §16 merges.
- **Tools:** after the CR-050 merge, overlays build on r97 (`ov97.sh`, `build/render97.sh`).

The paragraph that follows is the state before it, kept.

Last updated 2026-11-18, late night. **`fop/CR-050` is MERGED to `2.12-docx4j.2` by fast-forward at 16e1f6e39** on
Jason's word ("yes"), after docx4j-cc's gates on drop r97: control b534 0 movers, events equal; candidate b535 four movers
toward Word. **b534 and b535 on r97 are the fork's baselines.** Unreleased, local.
- Enterprise items 78 and 79 are closed in the fork (Enterprise 56f82b9). The registry's done went to
  docx4j-portfolio-9e with a re-baseline at 2474a1475. The .2 release note has the entries.
- **Open:**
  - docx4j's writer change (docx4j-cc's: tests, a Fable review, its commit on the capability);
  - the frame round f00 to f02 (Jason's word in docx4j-cc's session; a fork CR of its own if Word keeps the share
    below a frame);
  - the push of `2.12-docx4j.2` and the `.2` release, Jason's.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-18, night. **`fop/CR-050` is at drop r97** (952df3e7b,
`~/fop-renderers/r97-CR-050-952df3e7b/`), handed to docx4j-cc for both gates; not merged.
- **The share, decided by Jason:** build it now, for marked drawings (CR-050 §14). Word's round cr050-share confirmed
  it in all six probes.
- **Measured:** every probe of four Word rounds at Word's places but for the substitute font's label wraps; r97
  against r93 on 556 corpus documents all the same; CI 4270/0.
- **Frames:** unmarked, CR-024's. docx4j-cc has a frame round (f00 to f02) for Jason's word. If Word keeps the share
  below a frame, that is a fork CR of its own.
- **Next:** docx4j-cc's gates on r97, then the merge on Jason's word, with Enterprise items 78 and 79's Fork lines and
  the registry's done with a re-baseline.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-18, end of the day. **`fop/CR-050` is at drop r96** (branch `CR-050-anchored-drawing-band`,
87f3d1a19; `~/fop-renderers/r96-CR-050-87f3d1a19/`). Not gated, not merged.
- **Since r94:**
  - docx4j-cc's candidate gate b533 found 3236 laid in one column. That was the fork's fault, in a `span="all"` block
    (CR-050 §12, 967b452ad, r95). The control b532 passed.
  - Word's round cr050-space (Jason's order) confirmed the space-before kept below a band.
  - Its s03 showed a drawing measured from its paragraph's top above its space-before. Jason: "Fork now, probe in
    parallel" (§13, r96).
- **Open:** cr050-mid's m02 (§13) fits a "share" model: the paragraph's own share of the gap above it is its
  space-before less the previous paragraph's space-after. Jason: "Probe first, then decide".
  - docx4j-cc's round cr050-share (p00 to p05) is built, not staged: the bridge is stopped on Jason's word.
  - r96's readings of it are in `~/fop-session-tools/2026-11-18-cr050/build/out96-share.txt`.
  - **docx4j-cc's gates on r96 are held** until the round and Jason's decision on the share.
- **Measured:** r96 against r93 on 556 corpus documents: all the same; CI 4269/0.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-18, latest. **`fop/CR-050` (Enterprise §6.6 items 78 and 79) is BUILT on branch
`CR-050-anchored-drawing-band`, cut from `2.12-docx4j.2` at dae465776 (code 6db117ba2). Drop r94 is handed to
docx4j-cc for the gate; not merged.**
- **Before the build:** Fable's review (CR-050 §9) and docx4j-cc's Word round cr050-probes (§10) revised the design:
  - square wrap is in, its lines beside the band;
  - the clamp's edge is the body's top as laid out;
  - a paragraph's drawings are placed in turn.
- **Built (§11):**
  - `docx4j:anchored-band="word"` and `docx4j:top-clamp`, capability `anchored-drawing-band`, the 41st;
  - the page's top an edge for a marked band, at a list's start too, the list read again from its `ListOrigin` by a
    plain restart;
  - the drawing settled once and drawn fixed there.
- **Measured:**
  - CI's command: 4266 tests, 0 failures;
  - the 18 marked probes on r94 at Word's places but for the substitute font's label wraps;
  - r94 against r93 on 556 corpus documents: all the same.
- **For docx4j:** `anchorTextBox` left the effect extent out of a text box's band. docx4j-cc fixed an08's and an09's FOs
  and takes the writer change to Jason.
- **Tools:** `~/fop-session-tools/2026-11-18-cr050/build/`.
- **Next:** docx4j-cc's gate on r94, then the merge on Jason's word. Enterprise items 78 and 79's Fork lines at the
  merge.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-18, later. **`fop/CR-050` (Enterprise §6.6 items 78 and 79: an anchored drawing's band) is
ORDERED** (Jason: "CR-050 §8 decisions as recommended"), nothing built
(`docs/developer/change-requests/CR-050-anchored-drawing-band.md`).
- **NEXT, in order:**
  1. A Fable review of CR-050's design, read-only, as for CR-048 §9. It goes in as CR-050 §9.
  2. The build on a branch `CR-050-anchored-drawing-band` cut from `2.12-docx4j.2`. It starts by tracing which CR-024
     rule keeps the label in place (§2).
  3. Ask docx4j-cc for the an01 to an09 FOs in the marked form (it offered).
  4. CI's command, drop r94, the corpus against r93, and the hand-off.
- **Tools:** `~/fop-session-tools/2026-11-18-cr050/` (README.txt).
  - `repro/`: the reproducers of CR-050 §2.
  - `corpus/`: the 556-document runner, r93's classpath, and r93's PDFs as the baseline.
  - Its classpath names docx4j jars in docx4j-cc's `/tmp` scratchpad, which a reboot clears.
- Word's PDFs: `~/vbShares/Office 2016/bridge/portfolio/an0*`. docx4j-cc raised it
from docx4j CR-082's round anchor-top (Jason there: "raise it with the fork session").
- **Word:** a wrapped drawing anchored in its paragraph is placed once, from where the paragraph lies before its own
  band applies, and kept below the top margin less its stated effect top. Every line meeting its band goes below it,
  the preceding label too.
- **The fork on r93:**
  - no line before the anchor moves;
  - a band starting at or above its holder drags the drawing down with it.
- **Design:** `docx4j:anchored-band="word"` (drawings only; frames keep CR-024's "nothing moves", which docx4j-cc
  confirmed), `docx4j:top-clamp`, capability `anchored-drawing-band`. 4 to 6 days.
- **Decided (§8.5):** as recommended. The probe round waits on the bridge's pause for the VM's dry run.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-17, later. **`fop/CR-049` (Enterprise §6.6 item 77: a font descriptor's ascent and descent) is
MERGED to `2.12-docx4j.2` by fast-forward at 416861e42**, on Jason's word ("Merge now"), after docx4j-cc's gate b525 on
r93 (0 movers, events equal; Cambria extracts 12.9pt tall, not 37.5). **b525 on r93 is the fork's baseline.**
Unreleased, local.
- **Ordered by Jason here:** "do both as per your recommendation".
- **Part A, upstream-bound:** a CID font's descriptor declares the font's ascent and descent, not its box's. It is on
  branch `FOP-cid-descriptor-ascent` (c9a25dc19, local) in `../fop-upstream-wt`, with the JIRA drafted in
  `docs/upstream/cid-descriptor-ascent.txt`.
- **Part B, the fork:** Word's values, hhea's ascender and the OS/2 typo descender, for TrueType and OpenType fonts.
- **Measured:**
  - CI's command: 4250 tests, 0 failures.
  - r93 against r92 on 556 corpus documents: descriptors only.
- **Jason's:** the JIRA, the upstream push and the pull request; `2.12-docx4j.2`'s push and the `.2` release.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-17. **`fop/CR-048` is MERGED to `2.12-docx4j.2` by fast-forward at ff79057d3**, on Jason's word
("Merge now").
- **What it does:** a wrapped header or footer shape (`fox:wrap` on a positioned container in measured static content)
  moves the body's edge. It is design A, on Jason's "D6: A as recommended".
- **The control gate:** docx4j-cc's b520 on r92 against b519 on r91, 0 movers and events equal.
- **Baseline:** b523 on r92, docx4j 97a318f39 marking the shapes (docx4j-cc's choice). **b523 on r92 is the fork's
  baseline.**
- **Enterprise §6.6 item 76** is closed at f8b8941.
- **The candidate gate passed the same day:** docx4j CR-086 phase 4b (97a318f39) writes the marker. Its b523 on r92
  against b520 had one mover, 12363, whose page 1 body came to within 2pt of Word's.
- Unreleased, local: `2.12-docx4j.2` is 26 commits and more past origin's 693886f8b. The push and the `.2` release are
  Jason's.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-16, later. **`fop/CR-048` (a header's or footer's wrapped shape in CR-018's measured extents) is
DRAFTED, not ordered, nothing built** (`docs/developer/change-requests/CR-048-region-wrapped-shapes.md`). It was
drafted at docx4j-cc's request for docx4j CR-086 phase 4b, whose docx4j side Jason agreed there.
- **Word** (findings §13): a wrapped header shape puts the body below its foot, and the header's text stays put. A
  wrapped footer shape, moved up to the page's foot, bounds the body's foot.
- **The design:**
  - `fox:wrap` on a positioned container in static content;
  - its band counts where it reaches the body's edge;
  - the region keeps its text's extent, and the body's margin takes the reach;
  - two guards, since `fox:wrap` in a header today flags the whole page-sequence as holding obstacles and leaves a
    never-started obstacle pending.
- **Capability:** `region-wrapped-shapes`, the 40th. Size: 2.5 to 3 days.
- **§8 decided by Jason the same day (§8.6):**
  - `fox:wrap` is the marker, and the fork decides reach;
  - CR-045's interaction is to be measured;
  - Word's probes and a Fable review come before the build.
- **Fable's review is in (§9).** It revised §3.4 to §3.6 and §5 to §7:
  - the walk's origin is the nearest viewport or reference area, table cells included;
  - the recorded height is `vpContentBPD`;
  - CR-045 reads the body two ways, both from one rectangle;
  - a marked container with `docx4j:margin-y` is not counted.
- **Registry:** `fop/CR-048` proposed, depending on `docx4j/CR-086.4b0`, docx4j-cc's Word round cr086-phase4b.
- **Word's round is in (§10, 2026-11-17).**
  - A header's wrapped shape is an obstacle to the body wherever it lies: below the margin, mid-page, and beside a
    narrow square box.
  - CR-045 stays on the text's edges.
  - A box in a header table's cell doesn't move the body.
  - §2's latent floating-table claim is retracted.
- **Decision 6, Jason 2026-11-17:** "D6: A as recommended". B is a later CR if the corpus calls for it.
- **BUILT** on branch `CR-048-region-wrapped-shapes`, cut from `2.12-docx4j.2` at 4401c4b78, code 83d1e75a7.
  - `RegionWrappedShapesTestCase`: 19 tests on Word's page. 13 fail on the old code, and four walk mutations are
    each caught.
  - CI's command: 4247 tests, 0 failures; checkstyle 0; spotbugs 0.
  - Drop r92 at `~/fop-renderers/r92-CR-048-83d1e75a7/` (core sha256 d5bd5498...). Against r91 on the 556 corpus
    documents, the PDFs are the same.
  - **Handed to docx4j-cc for the gate; not merged.** Then the merge, on Jason's word.
- `2.12-docx4j.2`'s push and the `.2` release are still his.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-16. **`fop/CR-047` is MERGED to `2.12-docx4j.2` by fast-forward at 2f2577163**, on Jason's word
("Merge now"), after docx4j-cc's gate b509 on r91 (0 movers, events equal, WordArt.docx right). **b509 on r91 is the
fork's baseline.** Unreleased, local: `2.12-docx4j.2` is past origin's 693886f8b.
- **Upstream, on Jason's word ("Push and post"):** FOP-3345 pushed 696830652..db076fdbc, which updates #116. The
  comment was posted (#116, comment 6899201453).
- **Open, Jason's:**
  - the push of `2.12-docx4j.2` and the `.2` release;
  - docx4j's side, `w14:ligatures` on SVG text (CR-047 §3.3), in docx4j-cc's session.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-15, night. **`fop/CR-047` is BUILT on branch `CR-047-svg-ligatures`, cut from `2.12-docx4j.2` at
5fa78b06b (code 4c60bbb55). Drop r91 is handed to docx4j-cc for the gate; not merged.**
- **Ordered by Jason:** "CR-047 §8 decisions as recommended; Fable to review before build".
- **Fable's review** (CR-047 §10) changed no decision. It found:
  - a test gap: no mark was reordered, so the permutation went untested;
  - ov3's size test, which was not today's;
  - text inside a `use`, whose walk must climb the CSS parents;
  - the empty-value rule;
  - Java2D and AFP dropping the delta, now documented.
- **Measured:**
  - CI's command: 4228 tests, 0 failures.
  - r91 against r90 on 556 corpus documents (25 with SVG text): 0 change.
  - The reproducers and docx4j-cc's WordArt read right, the drawing byte-identical.
  - The new tests fail on r90's code.
- **FOP-3345:** the follow-up is db076fdbc in `../fop-upstream-wt`, local. The comment for #116 is drafted in
  `../fop-upstream-prs/FOP-3345-reorder-comment.md`. Pushing and posting are Jason's.
- **Gated PASS by docx4j-cc:** b509 on r91 against b508 on r90: 0 movers, events equal; WordArt.docx reads right,
  the page pixel-identical. **b509 on r91 is the fork's baseline.**
- **Next:** the merge, on Jason's word.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-15, latest. **`fop/CR-047` (Enterprise §6.6 item 75: SVG text with a ligature publishes the wrong
letters in ToUnicode) is DRAFTED, not built** (`docs/developer/change-requests/CR-047-svg-text-ligatures.md`).
- **Ordered by Jason:** "write a fork CR for the fix and include SVG ligature work in it". Building needs his word.
- **The cause** is ours, from `fop/CR-002`:
  - `MultiByteFont.reorderCombiningMarks` pairs substitution's associations (the original text's indexes) with the
    substituted characters;
  - so after a ligature, `recordGlyphMeaning` gives a glyph its neighbour's text (e as "c").
  - FO text passes no associations and is clean.
  - The CMap is one per document, so FO body text in the same font is garbled too.
- **Pull request #116 (FOP-3345)** carries it, measured over Apache `main`.
- **Part A, the fix:** the pass reads in step and records no meanings. No capability.
- **Part B, the hook:** `fox:gsub-features` on SVG `text`, `tspan` and their ancestors, read through Batik's
  `TEXT_COMPOUND_ID`. Capability `svg-gsub-features`, the 39th.
- **Measured as scratch overlays on r90:** every reproducer and docx4j-cc's WordArt.fo read right, content streams
  byte-identical. Tools: `~/fop-session-tools/2026-11-15-item75/`.
- **Open, Jason's:** CR-047 §8. That covers the name, the capability, inheritance, part A's form, a Fable review, and
  the #116 follow-up and any comment there.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-15, later. **`fop/CR-046` is MERGED to `2.12-docx4j.2` by fast-forward at 0e3c70a39**, on
Jason's word ("Merge now"), after docx4j-cc's gate b508 on r90 (against b507 and b496: 0 movers, events equal).
**b508 on r90 is the fork's baseline.** Unreleased, local: origin is at 693886f8b.
- **The PDF/A-1 rule, Jason's:** "Ignore + warn", as built.
- **Word's measurement behind it:** Word 365's "PDF/A compliant" writes PDF/A-3a and keeps the alpha (`ca .6`, then
  `ca 1` back), as r90 does under PDF/A-2b and 3b. Word writes no PDF/A-1.
- **Open, Jason's:** the upstream branch and the JIRA (`docs/upstream/color-alpha-state.txt`).

The paragraph that follows is the state before it, kept.

Last updated 2026-11-15. **`fop/CR-046` (Enterprise §6.6 item 74: a colour's alpha in PDF output never set back) is
BUILT on branch `CR-046-color-alpha`, cut from `2.12-docx4j.2` at 66d745d7c (code 0c569060d), drop r90 handed to
docx4j-cc for the gate; not merged.**
- **Ordered by Jason:** "draft a CR for the fix, have fable review it, then implement". This came after docx4j-cc's
  report from CR-083 phase 7.
- **The fault** is Apache's since FOP-3091, the same on `main`. `PDFColorHandler.writeAlpha`:
  - wrote a `gs` only for a transparent colour, so the rest of the page kept its alpha;
  - put a stroke colour's alpha in `ca`;
  - ignored PDF/A-1 and PDF/X-3;
  - wrote no alpha for ICC, Separation or Lab colours.
- **Fable's review** found the draft's hole: those colour spaces would never set the alpha back. So the alpha is now
  written once, in `establishColor`, from the colour itself.
- **The fix:** the alpha is tracked in `PDFPaintingState` through `q`/`Q` and written where it changes, in `CA` for a
  stroke. Under a forbidding profile it isn't written, and the new event `PDFEventProducer.transparencyIgnored` fires
  once per document. No capability.
- **Measured:**
  - CI's command: 4213 tests, 0 failures.
  - r90 against r89 on 556 corpus documents: 0 change, the PDFs byte for byte but for dates and IDs.
  - docx4j's wb50-02 and wb91-02 FOs from before D32: the plain words at Word's 0, where they were 101.
- **Jason's:**
  - the profile rule (CR-046 §8: ignore with an event, as built, or fail);
  - the upstream branch, and the JIRA, drafted in `docs/upstream/color-alpha-state.txt`.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-14, after the push. **`2.12-docx4j.2` is PUSHED** to origin at 693886f8b on Jason's word ("push
2.12-docx4j.2").
- It went from a6af8f737, a fast-forward of 75 commits: CR-039 to CR-045, CR-043.1 and CR-024 phase B.
- CI is green on Java 8, 11, 17, 21 and 25 (run 43581603712).
- The feature branches are local, not pushed.
- **Still unreleased:** the `.2` release is Jason's (`docs/developer/releasing.md`).

The paragraph that follows is the state before it, kept.

Last updated 2026-11-14, last. **`fop/CR-045` (docx4j CR-083 phase 4b: a shape positioned relative to the margin
follows the body as laid out) is MERGED to `2.12-docx4j.2` by fast-forward at 5beea3b2d**, on Jason's word ("Merge
now").
- **Ordered:** "let's do it, delegating to fable as appropriate". Designed here; a Fable session reviewed it
  read-only (CR-045 §7); docx4j-cc's Word round (cr083-phase4b-margin, 23 probes) settled the rule.
- **The hint:** `docx4j:margin-y="top|center|bottom"` with `docx4j:margin-box="<top> <bottom>"`.
  - In the `docx4j:` namespace by Jason's rule: "fox is appropriate for fop and for PRs fop might accept".
  - It moves a fixed container by the body as laid out less the box docx4j aligned to.
  - The `margin-box` base came from gate b495, where 1806's clamped master body showed r88's base wrong.
- **Gates:** b495 on r88, b496 on r89. **b496 on r89 is the fork's baseline.**
- Enterprise item 73 is closed in the fork.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-14, later still. **`fop/CR-044` (a Word-mode list label on its paragraph's first baseline,
Enterprise §6.6 item 72) is MERGED to `2.12-docx4j.2` by fast-forward at 182624cb0**, on Jason's word ("Merge now").
- **Ordered:** Jason's "fix it", after the measurement he asked for ("measure that gap please", CR-043 §11.1). 70 of
  19,083 corpus list items, in 10 documents, had the number 0.26 to 11pt above a taller first line's baseline, where
  Word's is on it.
- **The fix:** `WordListItemLayoutManager.labelOnFirstBaseline` moves the label's block down to the body's first
  baseline, by 0.05pt or more, never up.
- **Gate:** b493 on r87 against b492: 13383 +2 in two corpora, events equal, PDFs changed only in the measured
  documents. **b493 on r87 is the fork's baseline.**
- **Tools:** `~/fop-session-tools/2026-11-14-list-label-gap/`.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-14, end of the day. **`fop/CR-043.1` (CR-043 §10, a run's text-effect group across its chunks
and tabs) is MERGED to `2.12-docx4j.2` by fast-forward at 20fd4fd4c**, on Jason's word ("Merge now").
- **Built** on branch `CR-043-group-across-inlines`, code 80f9ce4ab, drop r86.
- **Gated by docx4j-cc:** the control b485 on r86 against b482 (0 movers, events equal, PDFs the same), and docx4j's
  step 2 b486 (its painter on r86, the probes' frames and pictures as Word's).
- **b485 on r86 is the fork's baseline.**
- Unreleased, local.
- **Enterprise §6.6 item 70's status** (CR-043 merged) and the Open tally are to be updated. The file holds
  docx4j-cc's uncommitted item 71, so the text goes to docx4j-cc rather than into the file.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-14, latest. **`fop/CR-043` is MERGED to `2.12-docx4j.2` by fast-forward at a3a0ceb10**, on
Jason's word ("Merge now"), after docx4j-cc's control gate passed:
- b482 on r85 against b481: 0 movers, events equal, PDFs the same.
- **b482 on r85 is the fork's baseline.**
- docx4j's painter (its step 2) builds against r85. Any gap it finds in the API comes as a follow-up drop on a new
  branch.
- Unreleased, local.

The paragraph that follows is the state before the merge, kept.

Last updated 2026-11-14, later. **`fop/CR-043` (text effects on body text) is BUILT on branch `CR-043-text-effects`
(code c53ccc6a7 and 55f0e39f5, cut from `2.12-docx4j.2` at 45687e5c7), drop r85 handed to docx4j-cc for the gate; not
merged.**
- **Ordered by Jason:** "do CR-043".
- **Built to docx4j's round cr083-phase5:**
  - one painter call per group (one inline, one line, one id, one font);
  - decorations;
  - an RTL flag;
  - the trailing space;
  - an empty paragraph's room on its block.

  CR-043 §9 is the design as built.
- **Found:**
  - Apache's `UnflattenProcessor` dropped text areas' foreign attributes on bidi-reordered lines; it now copies them.
  - FOP's SVG preloader takes Batik documents only, so a plain DOM is cloned.
  - The first r85 cut (never sent) moved 6116 and 8236: the room step raised `wordLine`'s negative fallback
    descent. It is now gated on an attribute.
- **Measured:** drop r85 at `~/fop-renderers/r85-CR-043-55f0e39f5/` (core sha256 3478af2f...). 68 renders, 0 movers
  against r84, events equal; a marked run in corpus 330 moves as designed.
- **Next:** docx4j-cc's control gate against b453 on r84. Then the merge, on Jason's word.
- **Lesson:** run the corpus renders against the previous drop before handing a drop over, even when no consumer
  writes the new attributes.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-14. **`fop/CR-043` (text effects on body text, for docx4j CR-083 phase 5) is DRAFTED, not
ordered, nothing built** (`docs/developer/change-requests/CR-043-text-effects.md`), at docx4j-cc's request.
- **The design:**
  - capability `text-effects`;
  - `docx4j:effect-room` added in `wordLine`;
  - `docx4j:text-effect` onto the `TextArea`;
  - a JDK-typed painter on the `FOUserAgent`, called under and over each such area, its SVG drawn as an artifact;
  - mode 3 where the painter draws the glyphs.
- **Found against docx4j's reading:**
  - the PDF painter's glyph ids are the subset's, so the painter gets `findGlyphIndex`'s;
  - a null structure element already makes the SVG an artifact;
  - simulated bold's raw `2 Tr` must be skipped under mode 3.
- **Agreed with docx4j-cc the same day** (CR-043 §6):
  - the JDK `BiFunction` with the keys as constants;
  - both frames passed;
  - the room kept apart;
  - no text in PostScript, AFP or PCL where the painter draws, a known limit.
- **Enterprise §6.6 item 70** (FOP draws no text effects) was added at 85031ab.
- **Registry:** `fop/CR-043` proposed (portfolio 56d7062).
- **Size:** about four days.
- **Building needs Jason's word here.**

The paragraph that follows is the state before it, kept.

Last updated 2026-11-12, later. **`fop/CR-042` (a centred last line that overflows ends before its paragraph's closing
elements) is MERGED to `2.12-docx4j.2` by fast-forward at 21436e534 (code 2628df45f), from branch
`CR-042-centred-overflow-end`; unreleased, local.**
- **Ordered by Jason:** "correct the 'centred preserved space' sentence in CR-024 §13.11 now then fix it in
  2.12-docx4j.2 only". That means no upstream branch or JIRA without his word, though the fault is Apache's.
- **The fault:** with assertions on, `TextLayoutManager.addAreas` or `InlineContainerLayoutManager.addAreas` failed
  when three things held: `text-align="center"`, `white-space-treatment` `preserve` or `ignore-if-after-linefeed`,
  and a last line overflowing its block. Any content; both modes.
  - The breaker breaks such a line at the paragraph's own closing glue, which has no position.
  - `makeInlineLineArea` stripped the closing elements only from a line ending at the forced break.
  - So the glue's null position reached the last child.
  - Reproduced on Apache `main` 1301bcf74. Without assertions the page was right.
- **Gate:** b453 on r84 against b449: 0 movers, events equal, every probe's PDF identical. **b453 on r84 is the
  fork's baseline**; drop `~/fop-renderers/r84-CR-042-2628df45f/`.
- **CR-024 §13.11's assertion note is corrected** (0f51503c1). Its "Known, not this change's" line in the paragraph
  below is fixed by this.
- **Seen, not fixed:** Word mode lays the lone forced break after such a line as an empty line area of zero height
  (CR-042 §3).

The paragraph that follows is the state before it, kept.

Last updated 2026-11-12. **CR-024 §13.11 (the white-space overflow rule everywhere in Word mode) is MERGED to
`2.12-docx4j.2` by fast-forward at 1406718f4 (code 74a6d836d), from branch `CR-024-white-space-everywhere`;
unreleased, local.**
- **Ordered by Jason:** "the white-space warning rule as recommended". A Word-mode line of nothing but white space
  reports no overflow anywhere; white space with a text decoration, or under an inline's background or border,
  still reports. No capability.
- **The check, corrected:** b437's 1,029 silenced lines are 1,023 plain and six under a white highlight in 8985. First
  reported as 1,028 and one: `TextLayoutManager.getFObj()` is null, so text spaces' decorations went unread (r82,
  never sent, had the same fault). Read a text manager's object with `getFOText()`.
- **Gates:** b449 (b431's jars on r83) against b447: 0 movers, events down only in b437's 69 documents (68 by exactly
  its delta, 8985 keeping six). b450 (docx4j HEAD) against b448: 0 movers (Enterprise 3b481aa). **The event baseline
  is b449 and b450 on r83**, drop `~/fop-renderers/r83-CR-024-74a6d836d/`.
- **Known, not this change's:** a centred preserved space overflowing its block trips an assertion in
  `TextLayoutManager.addAreas` with assertions on, r81 too (2823's cell shape).

The paragraph that follows is the state before it, kept.

Last updated 2026-11-11, after midnight. **CR-024 §13.10 (a leading tab or picture beside a band, Word's fb50-leading
probe) is MERGED to `2.12-docx4j.2` by fast-forward at 66905a8d2 (code 55315ffe0), from branch `CR-024-leading-tab`;
unreleased, local.**
- **Ordered by Jason:** "go with your revised option 1": confined, so that nothing outside a band can move.
- **Fork:** a leader marked `docx4j:tab="fixed"` keeps its length except on a line beside an obstacle, where it is
  measured from the margin, the stops under the object skipped; under a one-segment band's intrusion the tab stops
  are counted from the margin; the skip rule's restart reads a leading Word-mode tab or a picture no wider than the
  line again. Capability `fixed-tab-beside-obstacle`, the 36th.
- **docx4j's half** (docx4j-cc, on Jason's word there): marks its leading fixed leaders on that capability alone;
  uncommitted there until Jason's word.
- **Gates:** b447 (b431's jars on r81) against b444: 0 movers, events equal. b448 (docx4j marking) against b446 and
  b445: 0 movers, events equal, 2,703 marked leaders none moved; fb50 18 of 18 within 0.3pt of Word (Enterprise
  3d73dd6). **b447 on r81 is the fork's baseline.** Drop r81 is `~/fop-renderers/r81-CR-024-55315ffe0/`.
- **White-space rule everywhere: checked, then ordered and built** as §13.11 (above). b437's 50 documents: 1,029
  silenced lines, 1,023 plain, six under a white highlight in 8985.
- **Trap:** a javac overlay of `Docx4jFop` reports its version as `development` and docx4j turns every hook off.
  Measure capability changes from the built jar.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-11, late night. **CR-024 §13.9 item 7 (a word wider than every segment beside a band goes below
the object, Word's rule G) is MERGED to `2.12-docx4j.2` by fast-forward at 8ea20fb4e, from branch
`CR-024-first-word-below`; unreleased, local.**
- **Ordered by Jason:** "do §13.9 item 7".
- **Two fixes:**
  - Word mode's skip-rule restart reads a paragraph's opening word again. A paragraph that opens with a box has its
    start node on it, and the restart resumed after it, so the word went unmeasured in the next segment.
  - At the edge, the band clears for a first line whose first unbroken run fits no segment, as §11.20 does for a wide
    table.
- **r79 failed b443.** Re-reading every first box overflowed docx4j's leading tab leaders, which are measured against
  the column (2823's labels went off the page). So only a leading word is re-read.
- **Gates:** b444 (b431's jars on r80) against b440: 0 movers, events equal. b445 (docx4j's obstacles) against b441:
  0 movers, events equal; fb10 342 to 346 of 372, fb40 247 of 296 to 259 of 292 (Enterprise 4a71b0d).
- **b444 on r80 is the fork's baseline.** Drop r80 is `~/fop-renderers/r80-CR-024-8ea20fb4e/`. Enterprise item 10's
  Fork line names gates b442 to b445.
- **Lesson:** before a drop, also check corpus documents with docx4j's obstacles on (its candidate FOs), not only
  the control and the probes.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-11, night. **CR-024 §13.9's fixes (obstacles anchored in their paragraphs) are MERGED to
`2.12-docx4j.2` by fast-forward at 90a06d792, from branch `CR-024-phase-b-fixes`; unreleased, local.**
- **Why.** Jason ordered docx4j to write paragraph-anchored both-sides pictures as obstacles. docx4j-cc's gate b432
  on r74 found three faults. Its re-gates found two more, and one was found here.
- **The six fixes:**
  1. an obstacle drawn from the column;
  2. an anchored band crossing the foot moves with its paragraph; and the page's top in a list after a foot;
  3. an anchored band moves with its holder;
  4. an obstacle in a list item's body: Apache's restart crash, and the edge before the item;
  5. obstacles armed before a side float's edge kept;
  6. a white-space line beside an obstacle reports no overflow. This was confined to obstacles after r77 changed
     every gate's event counts.
- **Gates:** b433 to b441 (Enterprise 68e92e1). b440 (b431's jars on r78) against b431: 5075 +1 toward Word, the only
  mover, events equal. b441 (docx4j writing the obstacles) against b440: three movers, all toward Word.
- **b440 on r78 is the fork's baseline.** Drop r78 is `~/fop-renderers/r78-CR-024-90a06d792/`.
- **Enterprise §6.6:** item 69 added (the list-item limit, docx4j keeps list-item pictures as floats); item 10's Fork
  line names the gates.
- **docx4j's writer change** is ready on r78. It goes in on Jason's word; docx4j-cc will say when it is committed.
- **Next:** CR-024 §13.9 item 7, a first line beside a band that fits no segment (fb40's G2), as its own item.
- **Proposal for Jason:** the white-space rule everywhere in Word mode. It would shift every gate's event baseline by
  about 1,950 reports.
- **Lesson:** read a render's exit code before its counts. A crashed render reports zero events.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-11, end of the day. **`fop/CR-024` phase B (text on both sides of an object, Enterprise §6.6 items
10 and 63) is DONE.**
- **The decisions.** Jason judged it worth building ("it is worth it") and had Fable review the design. He took
  Fable's cut (a), so a fixed-width block keeps the widest segment and the 80pt-table case is a limit. He did not take
  cut (b): a `w:br` goes on in the next segment. Shading and borders went in with "option 2". Word's rules came from
  three rounds of docx4j-cc's probes (CR-024 §12.3, §12.6).
- **As built** (CR-024 §13): the band's free segments, each at least 18pt (`Obstacle.freeSegments`), the widest the
  intrusions. Then Word mode's lines broken segment by segment and merged into one `SegmentedLineBreakPosition` per
  visual line, a `w:br` merged across sequences, tabs from the segment's start, and shading and borders per segment.
  Capability `line-segments`, the 35th.
- **Built and merged.** Drop r74, gated PASS (b429 on r74 against b428: the picture-page-square probe +12 lines to
  1.0000, no corpus mover, events equal), MERGED to `2.12-docx4j.2` by fast-forward; unreleased, local. **b429 on r74
  is the fork's baseline.**
- **What reaches it.** docx4j writes paragraph-anchored pictures as side floats, which phase B doesn't touch. Writing
  them as anchor-relative obstacles on `line-segments` is docx4j's change, which docx4j-cc is putting to Jason.
- **Limits** (§13.5, §13.8): the top border's width; nested paragraphs' fill and borders; FOP's own layout one piece;
  right to left.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-11, latest. **`fop/CR-041` (Enterprise §6.6 item 68, and the rest of item 67) is DONE.**
- **Ordered by Jason in this session** ("Item 68's fix: trace why the caption fits once the line spacing moves, then
  build and test against b423").
- **The trace:** after a float's foot, Apache's setup counted the float's page's footnotes but not their separator
  (2451: 13.4pt), which on page 14 nearly cancelled Word mode's extra leading.
- **The fix**, two parts:
  - Word mode: `WordFlowLayoutManager` now post-processes (the leading moved behind the break, the keep chains
    bounded) in `FlowLayoutManager`'s four-argument `getNextKnuthElements`, which fresh and restarted lists both go
    through;
  - `PageBreakingAlgorithm` adds the separator on a re-read list's first page.
- **Built and merged:** code 58eaaa4e8, drop r73; gated PASS (b424 on r73 against b423: 2451 +37 and +42, 8985 +19 to
  Word's pages, 4025 +4, 2189 +2, nothing down, events equal); MERGED to `2.12-docx4j.2` by fast-forward; unreleased,
  local. **b424 on r73 is the fork's baseline.**
- **Open for Jason:** the push of `2.12-docx4j.2` (CR-039 to CR-041) and a `.2` release; the upstream report for the
  float-foot footnotes (CR-040 and CR-041's separator, Apache's, reproducer `min/p2-float.fo`); CR-024 phase B and item
  63, not ordered.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-11, later. **`fop/CR-040` (Enterprise §6.6 item 67) is DONE.** At a side float's foot, FOP counted
every footnote placed since the element list began, not just the float's page's own. Apache's defect, found once docx4j
removed its float hoist (docx4j 543601b4d; items 36 closed and 66 added).
- **Built** on Jason's order through docx4j-cc ("Have the fork build its footnote fix"): code 6746edfd7, drop r72 at
  `~/fop-renderers/r72-CR-040-6746edfd7/`.
- **Gated PASS** (b423 on r72 against b422: 2451 and 11490 to Word's page counts, nothing down, events equal) and
  **MERGED** to `2.12-docx4j.2` by fast-forward; unreleased, local.
- **b423 on r72 is the fork's baseline** for later gates.
- **2451 keeps a residual** (-41 against b421), traced to Word mode's restart path, not footnotes (`fop/CR-040` §8):
  `WordFlowLayoutManager` post-processes only fresh lists, so a list read again after a float's edge keeps each
  paragraph's last leading before the break, and its pages count about 6pt more. A probe isn't Word's yet, and the fix
  is not ordered.
- **Also 2026-11-11:** CR-024 §12 re-sized phase B, and §12.3 has Word's both-sides rules (docx4j-cc's probe). Phase B
  is not ordered.

The paragraph that follows is the state before it, kept.

Last updated 2026-11-11. **`fop/CR-039` (Enterprise §6.6 item 64: an offset float's start edge held a line late by orphans) is DONE:
ordered by Jason through docx4j-cc ("yes, ask the fork session to build item 64 on its branch and send a jar drop for the gate"), built
on branch `CR-039-offset-float-orphan-edge` (code e7e5b7bb7, drop r71 at `~/fop-renderers/r71-CR-039-e7e5b7bb7/`, core sha256
111c65af...), gated PASS by docx4j-cc (b412 on r71 against b411: 0 movers, events equal; CR-080 phase 4's fw12 square pages within 0.22pt
of Word's) and MERGED to `2.12-docx4j.2` by fast-forward; unreleased, local, the push Jason's. b412 on r71 is the fork's baseline for later
gates. A float with `fox:float-offset` above 0 marks its page-sequence as an obstacle does (`PageSequence.noteOffsetFloat`), so the
boundaries orphans and widows keep get CR-024 §11.4's break element; no capability. The `.2` release note is
`docs/release-notes/2.12-docx4j.2.md` (draft). Item 63 (two `both` obstacles on opposite sides clear a band) is traced and sized in its
§6.6 entry, NOT ordered; docx4j's workaround holds. The paragraph that follows is the state before it, kept.**

Last updated 2026-11-07, later. **`2.12-docx4j.1` is RELEASED: on Maven Central since 2026-11-07, Jason's deploy from the pushed branch at the version
commit c69e89ffb, verified from Central (68 files, 17 signatures by C641C2A9AFA87A3B, 34 capabilities; core sha256 979ce48e...; the published classes
byte for byte r70's, the gated jar), tagged `v2.12-docx4j.1` there (made here, pushed by name by Jason). Registry `fop/release-2.12-docx4j.1` done
(portfolio 1e1e629). Work is now on `2.12-docx4j.2` (snapshot `2.12-docx4j.2-SNAPSHOT`), cut from c69e89ffb on Jason's go-ahead and added to CI's branch
list. Nothing is ordered for `.2`. Waiting on Jason: docx4j's read of the Central jars against b372 on r70 and its move of `fo.renderer.version`; the
upstream questions; item 57 and its bordered reading; item 62. The paragraph that follows is the state before it, kept.**

Last updated 2026-11-07. **`2.12-docx4j.1` (CR-030 to CR-038, CR-023.1) is PUSHED and in release: Jason's word "push" (2026-11-05) took origin to
dd756f0d2, CI green on Java 8, 11, 17, 21 and 25 (run 41997950698); then "make the version commit and tag; follow docs/developer/releasing.md up to my
deploy" (2026-11-07). The version commit is the next commit after this one; the deploy is Jason's, and the tag comes after Central serves the artifacts
(`docs/developer/releasing.md`, Tagging). docx4j-67 (2026-11-07) wants nothing changed in `.1`. The note keeps docx4j 9e3100351, which is on origin now
(VERSION_17_3_6 at f960df59e), so "unpushed there" below is stale. **b372 on r70 is the baseline** (`cp-b372.txt`; b370 to b372 0 movers on the same
jars), replacing b369. After the deploy docx4j-67 needs the core, util and events jars on Central, a statement of any code change since 45594ce31 beyond
the version commit, and the core sha256 beside r70's (20232efb...); it gates against b372 on Jason's word, then moves `fo.renderer.version`. Then the
next branch, with the release note closed there. The paragraph that follows is the state before it, kept.**

Last updated 2026-11-05, latest. **`fop/CR-038` (corpus 4083's marks and rows, Enterprise §6.6 items 58 to 61) is DONE: gated PASS (b368 on r70, 4083 +1,
no other corpus mover; b369 on r70, 4083 +3 to 0.9870, 63 of 63 moved lines closer; suites pass, docx4j-67) and MERGED to `2.12-docx4j.1` by fast-forward
from `CR-038-box-and-tab`, code 45594ce31, for `.1`, ordered by Jason through docx4j-67 ("r70 (CR-038) goes into 2.12-docx4j.1; commit; Accept 3229 -2
and 12147 -1; accept the known limit (but document it)"); unreleased, local, the push Jason's. **b369 on r70 is the fork's baseline for later gates**
(`~/fop-renderers/r70-CR-038-45594ce31/`, sha256 20232efb...; `cp-b369.txt`). A float's end edge taken at a class-line keep and before a box's empty
holder (a fix); `box-x-from-column`, `box-top-space`, `tab-past-cell` (capabilities 32 to 34). KNOWN LIMIT, accepted and documented: text after a tab
past a cell's edge is drawn over the next cell (CR-038 §6). Open for Jason: the push and release of `.1` (CR-030 to CR-038, CR-023.1), which ships with
docx4j 9e3100351 on VERSION_17_3_6 or later (holding b267f24ce, writing CR-038's attributes; unpushed there); the upstream questions; item 57 and its bordered reading; item 62, boxes drawn past the page's edge (1616's `PRO HART`, 12147's
captions unread, what Word does with a really low anchor unmeasured). Tools `~/fop-session-tools/2026-11-05-box-float-edge/`. The paragraph that
follows is the state before it, kept.**

Last updated 2026-11-05, end of the night. **`fop/CR-037` (Enterprise §6.6 item 56, the doubled `w:br` paragraph) is DONE: gated PASS (b362 on
r69 against b360 on r68, docx4j-67, docx4j 7f6162ea2; 0 corpus movers, events equal; `float-foot-edges` exactly B-1, B+1, B+3) and MERGED to
`2.12-docx4j.1` by fast-forward from `CR-037-restart-at-soft-return`, code a260b3bd3, ordered by Jason through docx4j-67 ("take the doubled
w:br paragraph (item 56)"); unreleased, local, the push Jason's. b362 on r69 is the fork's baseline for later gates
(`~/fop-renderers/r69-CR-037-a260b3bd3/`, sha256 5a0447ee...). It is wider than item 56 and Apache's too: any restart between two sequences of
a paragraph, lines repeated at float edges and obstacles, a line LOST at a change of page width, and on Apache `main` an NPE as well (CR-037
§1; tools `~/fop-session-tools/2026-11-05-cr037-restart/`). Open for Jason: the push and release of `.1` (CR-030 to CR-037, CR-023.1) with the
docx4j commit to name; the upstream question for CR-037; item 57; CR-036 §8's bordered-line gap; CR-037 §4.**

Last updated 2026-11-05, late night. **The fix for the defect below is DONE: gated PASS (b360 on r68 against control b359 on r67,
docx4j-67; 0 corpus movers, events equal, `float-foot-edges` exactly the five cases, CR-036 §8) and MERGED to `2.12-docx4j.1` by
fast-forward from `CR-036-edge-space-once`, code 792823785, ordered by Jason through docx4j-67 ("Order the fork's fix"); unreleased,
local, the push Jason's. Drop `~/fop-renderers/r68-CR-036-792823785/` (sha256 85333f7d...). b360 on r68 is the fork's baseline once
docx4j-67 commits the code it ran on (6049e9c00 plus its below-15 float, uncommitted at the gate). Enterprise item 55 closed again.
Still Jason's: the push and release of `.1`, tracing item 56 (the doubled `w:br` paragraph), a probe for item 57, and the
bordered-line gap (CR-036 §8).**

Last updated 2026-11-05, night. **A DEFECT IN `.1`, UNFIXED: CR-036 §6. `firstBoxAfterEdgeCrossesPageFoot` counts the glue after the
edge twice, so a line that fits within its space of the foot is taken for crossing it: after a start edge it moves to the next page,
after an end edge it stays 6pt high, a regression from r66. Confirmed through docx4j's writer, both modes, a space-after as well; no
corpus document has the shape (b349). A candidate is in `~/fop-session-tools/2026-11-05-cr036-probe/overlay-src/`, not in this tree;
the fix waits on Jason's word, then a drop and a gate, and `.1` should not go out before he rules. Also, older than CR-036 and unfixed:
a `w:br` paragraph meeting a float's edge is drawn twice (r66 and r67, CR-036 §6; no corpus document has hit it, cause untraced); Jason
to rule. Word's probe of the two unmeasured shapes, ordered by Jason ("do the Probe for the two unmeasured shapes"), is READ: CR-036
§7, `float-foot-edges`, modes 15 and 12. Both shapes are Word's; at mode 15 r67 39 of 47, the candidate 41 of 47. Enterprise item 55
reopened, 56 (the doubled paragraph) and 57 (a line's own space-before at a float's foot, one shape, against item 44's rule) added.**
The paragraph that
follows is the state before it, kept.

Last updated 2026-11-05, evening. **`fop/CR-036` (Enterprise §6.6 item 55) is DONE: gated PASS (b349 on r67 against b347 on r66,
docx4j-67) and MERGED to `2.12-docx4j.1` by fast-forward at 4d7e190cc, ordered by Jason here ("fix Item 55, the foot defect in .1");
unreleased, local: `.1` is 19 commits past origin's 4fe468d68 and more with this one, and the push is Jason's. b349 on r67 is the
fork's baseline for later gates (`~/fop-renderers/r67-CR-036-cc06737cd/`, sha256 9a8f2893...; the merged code differs from r67 in two
comments only). Item 55 closed (Enterprise 5097e03); registry `fop/CR-036` done (portfolio b61e8d4, local there; `fop/release-2.12-docx4j.1` lists as ready).** Nothing is
ordered: `.1` (CR-030 to CR-036, CR-023.1) waits only on Jason's push and release, with docx4j b267f24ce shipping alongside. A list
beside a float measures from the float's edge, so the page's foot was known only as the cap on the float's foot, which a box
beginning above it never reached. The edge is taken before such a box (`nextBoxCrossesPageFoot`), Word's measured rule
(`float-foot-empties` 19 of 19, 13 on r66; no corpus document moved). UNMEASURED against Word, FOP's own: a line crossing the foot
straight after a start edge (`firstBoxAfterEdgeCrossesPageFoot`) and no space-before kept at such an edge (`edgeAtPageFoot`); the
layout test `float_page-foot.xml` pins FOP's behaviour there, and docx4j-67 offers to add both shapes to a probe, not ordered. Not sent
upstream: Apache `main` has the cap but lays the plain FO differently. Tools `~/fop-session-tools/2026-11-05-cr036-foot/`. The
paragraph that follows is the state before it, kept.

Last updated 2026-11-05. **Item 54 is DONE: `fop/CR-023` §10 and §11 gated PASS (b347 on r66 against b344 on r62, docx4j-67) and
MERGED to `2.12-docx4j.1` by fast-forward at 506deb24e; unreleased, local: `.1` is 14 commits past origin's 4fe468d68, and the
push is Jason's. b347 on r66 is the fork's baseline for later gates (`~/fop-renderers/r66-CR-023-8e870178d/`, sha256 f6d39545...;
506deb24e's code is 8e870178d's, docs after it). It ships with docx4j b267f24ce, unpushed there, its fix for auto spacing after a
floating table. Enterprise item 54 closed (b291810), registry `fop/CR-023.1` done with the release's corrected title (portfolio
7de241a, local there); `fop/release-2.12-docx4j.1` lists as ready.** CR-023 §11 has the route. A block read again after a float's edge keeps
its space-before (CR-020), counted at an end edge and not at a start edge, so later heights on the page lay that far above the
flow; a list beside a float now starts its height at that space (`getListStartAtFloatEdge`). It reaches every side float followed
by a block keeping a space. r63 failed b339 (4083's B.6). r64 failed b340 on 6293; I read that as an unmeasured Word rule for
empty paragraphs and narrowed the fix to r65, which passed b343; both readings were wrong (docx4j wrote 14pt Word drops, r62's
under-count hid it, and with docx4j's fix r64's form beat r65's), and r65 is undone. Lesson: when a right fix loses a document,
check that document's input against Word before narrowing the fix. Open for Jason: the push and release of `.1`, and the earlier
questions below.
Tools: `~/fop-session-tools/2026-11-05-item54-gate/`. The paragraph that follows is the state before the gates, kept.

Last updated 2026-11-04, after the forced reboot. **`fop/CR-023` §10 (Enterprise §6.6 item 54: a bordered anchor's
space-before left out of `fox:float-offset`'s reference) is BUILT, not gated, not merged: branch
`CR-023-offset-bordered-anchor` (cut from `2.12-docx4j.1` at 4fe468d68), code f785f3f7c, resent by docx4j-37 and ordered
here by Jason ("go ahead and finish the item 54 fix now"). Drop r63 at `~/fop-renderers/r63-CR-023-f785f3f7c/` (sha256
d8cfc9f0...), received by docx4j-37 with the sha256 matching. It names the baseline and runs its control on r62, so that
only item 54 shows: docx4j's own is b335 on r61, not b333 on r62, b337's two changes are uncommitted there, and the JDK
upgrade may need a fresh control. No reply is owed and nothing is held open for it; it reports when the gate is ready. CI's
command 4099/0, checkstyle 0, spotbugs 0. The reference is the box less the anchor block's own border and padding, less its own space-before; the version cut
off by the reboot took an enclosing block's too (19.5pt high, caught on the rebuilt reproducer, layout case 12 pins it).
On b337's FO for 4083 through RenderFo, page 2 alone differs, B.2's options, B.3 and its note at Word's within 1pt; two X
marks there (190.4 and 273.8, Word's 196.4 and 279.9) do not move with this fix and are docx4j-37's to read.
Enterprise's Fork line is in (item 54), with its zero-height claim withdrawn as agreed with docx4j-37. Open: docx4j-37's
baseline, which waits on its two uncommitted changes (Jason's go-ahead there) and a fresh control after the JDK upgrade;
the registry is done (portfolio d18c8ce, 2026-11-05: `fop/CR-023.1` in_progress, `fop/release-2.12-docx4j.1` blocked on it; its title still names only CR-030 and CR-031, and a change to CR-023's Status paragraph needs a re-baseline request). **Jason decided 2026-11-05, here: item 54 ships in `.1`, so its release note entry stays and the gate now holds the release.** docx4j-37 and docx4j-portfolio-cd have left `ListAgents`. docx4j-67 holds r63's gate (its word, 2026-11-05, started on Jason's word there): it commits its two changes, runs a fresh control on r62 on JDK 21.0.12.1, gates r63 against that and names the baseline when cut, not b335 or b333; the two X marks are its own, a separate docx4j item. No fast-forward before its reading. On the pass: fast-forward to `2.12-docx4j.1`, close the release note's gate line and §10, item 54
closed, the merge hash to docx4j-portfolio for `fop/CR-023.1` done. `.1` IS PUSHED: origin was at 4fe468d68 on 2026-11-04, so the paragraphs below that leave that push to Jason are
history. Tools: `~/fop-session-tools/2026-11-04-item54/` (`floatoff3.fo`, `baselines.py`, the `4083/` renders). The
paragraph that follows is the state before the reboot, kept.**

Last updated 2026-11-04, late. **`fop/CR-035` (Enterprise §6.6 item 53: a block's first line loses its `text-indent`
where a block-level child precedes its inline content) is DONE: built on branch `CR-035-text-indent-after-block` (cut
from `2.12-docx4j.1` at e096fb41f; code ad739af01), ordered by Jason the same day through docx4j-12 (the relay is his
order for a fork fix; the JIRA post and the pull request still need his word here), gated PASS by docx4j-12 (b333 on
r62 against b330, CR-035 §5.1: docx4j's two writer workarounds keyed off on the new capability
`first-line-indent-after-block`, the thirty-first, plus its `anchoredContentTakesNoTextIndent` pass, docx4j c559809dc;
no mover, events equal; 4083's headings at Word's x 42.5 and 14236 at Word's 2 pages from the renderer alone) and
MERGED to `2.12-docx4j.1` by fast-forward at 4c46120a4; unreleased, local: `.1` on origin is still at e096fb41f, so the
push of this merge is Jason's. b333 on r62 is the fork's baseline for later gates. Item 53 closed (Enterprise
657bca0 on docx4j-12's 92f3fe7); registry done requested of docx4j-portfolio-10. Drop r62 is at
`~/fop-renderers/r62-CR-035-ad739af01/` (sha256 1cedf99f...). As built:
`LineLayoutManager.initialize` sets `isFirstInBlock` when no earlier child manager of the block is a line manager
(Apache tested "first child"); layout test `block_text-indent_after-block.xml`, six cases; CI's command 4099/0,
checkstyle 0, spotbugs 0. Read honestly, XSL 1.1 §7.16.11's letter ("the first child L of the first block-area ...
provided L is a line-area") supports Apache's old behaviour, so this is Word's rule beyond the letter, as item 48's
(CR-035 §2); the JIRA draft `docs/upstream/text-indent-after-block.txt` is an Improvement, not filed, and docx4j-12
was asked to reword item 53's XSL sentence (my Fork line is in, Enterprise 0d20510). Upstream branch
`FOP-text-indent-after-block` in `../fop-upstream-wt` on main 1301bcf74, one commit 297234f16 (3732/0, checkstyle
clean), local, not pushed.
Nothing is ordered after CR-035; open for Jason: the push of `.1`'s new head, its release, the CR-035 JIRA and
pull request, and the earlier questions below.** The paragraph that follows is the night's state, kept.**

Last updated 2026-11-04, night. **Two follow-up fixes to `fop/CR-032` for 4083's page 2 under docx4j's step 2
(branch `CR-032-4083-page2`, code e27cccea9, r61 at `~/fop-renderers/r61-CR-032-e27cccea9/`) are GATED PASS by
docx4j-12 (b327 against b326: 4083 +4, page 2 Word's, no other mover; register Enterprise 3d61827) and MERGED to
`2.12-docx4j.1` by fast-forward at f7498ef54; unreleased. docx4j's own anchor fix (e005410ff) gated b328: 4083 +5
to 0.9055, above its score before step 2. b328 is the fork's baseline for later gates. Enterprise §6.6 item 8 has
the reading. Nothing is ordered. **`2.12-docx4j.1` was PUSHED to origin for the first time on 2026-11-04 at Jason's
word ("push"), at 8e7ae66c8 (CR-030 to CR-034 and this follow-up, with `.9`'s two docs commits it carries); the
release itself is still Jason's (`docs/developer/releasing.md`).** Open for Jason: quieting the four sliver
documents' overflow events, the upstream question (CR-033, CR-034, and the stale-keep fix of CR-032 §8).** CR-032 §7 (the corrected reading; my first
reading blamed docx4j's writer and was wrong, docx4j-12 corrected it from the source) and §8 (the fixes): the
space resolver's auxiliary box before a table's border hid the table from `nextBoxHasContent` and
`nonRestartableLMOfNextBox`, so a keep-with-next heading with space-after before a table reaching an offset float's
top was never the start edge (`isSpaceResolverBox` reads past it); and the flow's `LayoutContext` kept a
keep-with-next pending across a float's edge or a forced break, making the first in-between break of the re-read
list infinite (`FlowLayoutManager.getNextKnuthElements` clears the pending keeps on entry). 4083's page 2 is Word's
with both (201 words to 201); its page 3 still differs by the anchor docx4j gives B.7's yes/no float (the "section C"
paragraph with break-before, docx4j-12's to read). The other step 2 losers (8236, 9832, 10187, 14776) are overflow
events of 1.7 to 3pt with the page as Word's; quieting them is Jason's call (it changes `.1` before release); 1616
is upstream drift. Layout suite and Word tests 824/0, CI's command 4096/0, checkstyle 0, spotbugs 0; Word's three
float probes unchanged. On the pass: fast-forward, release note's line stands, §6.6 item 8 a line. Scratch tools:
`WordModeAT` (both-mode area tree of an FO, `scratchpad/s2/wm/`), the reduced-FO bisection recipe in memory. The
paragraph that follows is the evening's state, kept.**

Last updated 2026-11-04, evening. **T is DONE: `fop/CR-034` (code e0baa4cb7,
`docs/developer/change-requests/CR-034-floating-table-split.md`) gated PASS by docx4j-12 (b324 on r60 against b323,
CR-034 §5.1: `float-foot-crossing` 1.0000, `float-tall-beside` 0.9880, `float-three-pages` 0.9971, all at Word's
pages; events equal; one corpus mover, 1616 -4, read as toward Word's rule; 6705 under step 2 keeps its rows, b325)
and MERGED to `2.12-docx4j.1` by fast-forward at 9b0a91d59; unreleased. b324 on r60 is the fork's baseline for later
gates. Enterprise §6.6 item 8 case (b) closed (0ff95d7); registry `fop/CR-034` done requested of docx4j-portfolio.
With B, A1 and T done, nothing is ordered: `2.12-docx4j.1` (CR-030 to CR-034) is ready for Jason's push and release,
which waited for T; docx4j 17.3.6 follows it. **Later that evening Jason decided step 2 goes into docx4j (via
docx4j-12; docx4j 4f7128174, gate b326 equal to b325, b326 now the baseline), and its six losers were traced here
against the b325 FOs: 4083 -8 is the writer's (the B.6 date table's float written at the group box's top, not in its
anchor paragraph, so the offset is measured 48pt too high; CR-032 §7, commit a2697ad60); 8236, 9832, 10187 and 14776
are overflow events of 1.7 to 3pt in slivers with the page rendered as Word's (10187's anchor overlaps the table's
empty cell in Word too, so the "first word below the float" rule would move it away from Word); 1616 -3 is text
boxes, not the float. Proposed to docx4j-12: quiet such events (an overflow beside a float under a space's width, or
a line of white space only), no line moved; not ordered.** The upstream question for CR-033 and CR-034 (Apache FOP
2.12 loses the same content) is still Jason's. The paragraph that follows is the afternoon's state, kept.**

Last updated 2026-11-04, afternoon. **T is BUILT: `fop/CR-034` on branch `CR-034-floating-table-split` (cut from
`2.12-docx4j.1` at 59f249323), code e0baa4cb7, handed to docx4j-12 as r60 (`~/fop-renderers/r60-CR-034-e0baa4cb7/`,
core sha256 a55680cb...) for the gate against b322 on r59; not merged.** Jason's three decisions (CR-034 §6):
`2.12-docx4j.1` waits for T; default on (every `fo:float` whose table crosses the page foot splits, both modes, no
attribute; capability `float-table-split`, the thirtieth, tells docx4j to lift its step 2 guard); in-row splits in
version 1. As built (CR-034 §3.1), not the refusal of §3 but the float's START EDGE taken BEFORE the anchor (the last
legal break, or the page's start when the anchor opens the page), the parts drawn page by page in
`PageBreaker.drawSplitParts` (a new page per middle part), the anchor's block read again from its start on the page
where the table ends; the `FloatContentLayoutManager` with the table's list, range start and state is kept on the
`fo:float` FO across the re-read (`Float.setLayoutContinuation`), since a restart makes new layout managers.
Measured (§3.2): Word's `float-three-pages` 21 pages, all four cases at Word's rows, the anchor at 74.9/323.3 to
Word's 75.0/323.9; `float-tall-beside` 16 and `float-foot-crossing` 13, cases 1 and 2 split as Word's; the one
difference is tall-beside case 3, the sliver (CR-031 §11's open item). Layout test `float_split.xml` (eight
sequences), `TableBesideFloatTestCase` 8/8, `Docx4jHooksTestCase` 30. CI's command 4096/0, checkstyle 0, spotbugs 0.
Pass criteria CR-034 §5. On the pass: fast-forward to `2.12-docx4j.1`, Enterprise §6.6 item 8 case (b) closed
(`git status` first), registry to done via docx4j-portfolio, release note's "gate pending" closed; then `.1` is
ready for Jason's push and release. Artefacts `~/fop-session-tools/2026-11-03-float-defects/t1-split/`. The
paragraph that follows is the night's state, kept.

Last updated 2026-11-03, night. **T's probe is DONE and T is SIZED, not ordered:
`docs/developer/change-requests/CR-034-floating-table-split.md`.** A float's table adds its areas by position range
(a patched `FloatLayoutManager.processAreas` drew a 30-row float as rows 1 to 16 and 17 to 30, two `SideFloat`s, from
two `KnuthPossPosIter` ranges of the float's own list; patch reverted, artefacts in
`~/fop-session-tools/2026-11-03-float-defects/t-probe/`). Design: CR-033's refusal breaks the page before the anchor
as today, the first range is drawn on page 1 at the anchor's top plus the offset with nothing beside, and the anchor's
floats on page 2 process the remaining range with the anchor beside (CR-034 §3). Size five to eight days; capability
`float-table-split`. **Waiting on Jason's word to build it; the gate baseline is b322 on r59.** Later that night, at
Jason's word, docx4j-12 cut and read Word's `float-three-pages` golden (docx4j ad51efa67, Enterprise item 8 at
593b5b1): a floating table that splits more than once sets its anchor on its LAST page, nothing beside the table on
the first or any middle page, the offset kept on page 1 only, a `w:tblHeader` row repeated at each continuation.
CR-034 §1, §3.3, §3.4 and §5 carry it; the size holds (a middle page is page 1's shape with an advancing range
start). b322 scores the probe 0.8927 at 12 pages to Word's 21: T's third baseline. The paragraph that follows is A1's
state, kept.

Last updated 2026-11-03, evening. **A1 is DONE: `fop/CR-033` (code d972d78fe,
`docs/developer/change-requests/CR-033-float-move-any-offset.md`) gated PASS by docx4j-12 (b322 on r59 against b321:
`float-foot-crossing` 0.9620 to 0.9734 at Word's 13 pages, 0 corpus movers, events equal; inert on the four corpora,
the probe the only measure) and MERGED to `2.12-docx4j.1` by fast-forward at 2e4f3b2a6; unreleased. b322 on r59 is
the fork's baseline for later gates. Next: T's one-day probe (can a float's table add its areas by position range:
page 1's rows, the rest as a side float on the next page with the anchor beside), then a size for Jason; docx4j-12
gates T against b322.** What A1 is: `PageBreakingAlgorithm.handleBox` arms
CR-023's move for every side float, offset 0 included, so a page that cannot hold the float's foot below its anchor
breaks before the anchor and both open the next page; placement at offset 0 unchanged; a float taller than a page
still not moved (T). Measured: `low-plain` 1 page with rows lost to 2 pages whole; Word's `float-foot-crossing` case 4
(no-offset picture) at Word's page 8 and lines, case 1's no-offset table moved whole (Word splits: T), the rest
unchanged. Layout test `float_offset.xml` case 10 added; Apache's `float_11.xml` expectation changed (it pinned the
anchor's lines kept on page 1 beside a float drawn above its anchor). CI's command green (4092/0, checkstyle 0,
spotbugs 0); code d972d78fe; r59 at `~/fop-renderers/r59-CR-033-d972d78fe/` handed to docx4j-12 for the gate against
b321; registry `fop/CR-033` in_progress sent to docx4j-portfolio-10. On the pass: fast-forward, §6.6 item 8, registry
to done. Then T's one-day probe (can a float's table add areas by position range), then a size for Jason.** The
paragraph that follows is B's state, kept.

Last updated 2026-11-03, afternoon. **B is DONE: `fop/CR-032` (code 9b9f63f91,
`docs/developer/change-requests/CR-032-table-below-float-top.md`) gated PASS by docx4j-12 (b321 on r58 against the
fresh control b320: `float-top-crossing-table` 0.9006 to 1.0000 at Word's four pages, 0 corpus movers, events equal,
29 hooks) and MERGED to `2.12-docx4j.1` by fast-forward at 252b4e246; unreleased. b321 on r58 is the fork's baseline
for later gates; `float-tall-beside` 0.8743 (13 pages to Word's 16) and `float-foot-crossing` 0.9620 are the baselines
for A1 and T. Next: A1, on its own branch from `2.12-docx4j.1`.** r58 is at
`~/fop-renderers/r58-CR-032-9b9f63f91/`. Two mechanisms, both modes: a
keep-with-next (an infinite penalty of class `line`) before a table that would reach the pending float's top is a start
edge (`PageBreakingAlgorithm.handlePenaltyAt`, `nonRestartableReaches`), and at the start edge a first box fixing a
width greater than the room clears to the float's foot instead of narrowing (`PageBreaker.resolvePendingIntrusion`, the
obstacle rule of `continueBesideObstacles` for `fo:float`); `firstBoxAfterEdgeFixedIPD` skips the auxiliary box. Word's
`float-top-crossing-table` at Word's lines within 1pt on all four cases through render.sh; p2 probes all at the
float's foot; paragraph probes unchanged; 4083 as the gate renders it unchanged (its page-2 case exists only under
docx4j's step 2 FO). No new capability. Full suite 4092/0, checkstyle and spotbugs clean. On the pass: fast-forward,
§6.6 item 8 (Enterprise file, `git status` first), then A1 on its own branch. The paragraph that follows is the
morning's order, kept.

Last updated 2026-11-03. **Next, on Jason's word ("please go ahead"), in this order: B, A1, then a one-day probe for
T.** docx4j's step 2 (floating wide tables, gate b317 on r57) was blocked by three renderer defects. They are traced
here and recorded with Word's three probes in Enterprise CR-001 §6.6 item 8 (47f2aff, 377517c, bf44357; read it
first).
- **B:** a table that crosses an offset float's top goes wholly below the float, row 1 too, even across a
  keep-with-next heading, which stays put (Word's `float-top-crossing-table`). Today it is set beside the float or
  over it. §11's rule acts only in the end-edge search.
- **A1:** CR-023's move of a float and its anchor to the next page is armed for every side float that cannot split
  (pictures, text boxes, groups), offset 0 included. `PageBreakingAlgorithm.handleBox` arms it only for an offset
  above 0, so a no-offset picture crossing the foot is drawn into the margin, and past the page edge it is lost.
- **T:** Word splits a floating table that crosses the page foot, offset or not, and whether it fits a page or not
  (6705). Nothing is set beside it on its first page, and the anchor begins beside the continuation on the next
  page (`float-foot-crossing`, `float-tall-beside`). Until T exists, floating tables keep CR-023's move.
  The probe asks whether a float's table can add its areas by position range. Then size T for Jason.

Each item goes on its own branch from `2.12-docx4j.1`, gated by docx4j-12 against b314 on r57. The probes and tools
are in `~/fop-session-tools/2026-11-03-float-defects/` (README). The paragraph that follows is the state of
2026-11-02, kept as history.

Last updated 2026-11-02, evening. **`fop/CR-031` (Word mode, docx4j CR-071 phase 1) is MERGED to `2.12-docx4j.1` by
fast-forward at e5f0a7d12** (code 27ed437d3; `docs/developer/change-requests/CR-031-word-layout.md`). Jason accepted
CR-071 ("D1 to D11 as recommended, except for D9 where we decide on (a)"), so the move ships in `2.12-docx4j.1`.
docx4j's copy of FOP's layout managers is now the fork's: `WordLineLayoutManager extends LineLayoutManager` behind
`FopFactoryBuilder.setWordLayout(Map)` and `setWordLayoutFontMetrics(BiFunction)`, capability `word-layout`, the
twenty-eighth. Gated PASS by docx4j-12 (CR-031 §5.1): b303 and b304 on r51 (`~/fop-renderers/r51-CR-031-27ed437d3/`)
against b302, 0 movers, scoreboards byte-identical, events equal, 28 hooks. docx4j 69bbd4dc0 deleted its copy
(unpushed); Enterprise a99d2b8. b304 on r51 was the baseline until phase 3's b306. The UAX #14 pair-table flip is
process-wide: Word tests here call `WordBreakOpportunities.restoreFopPairTable()` `@AfterClass`, or FOP's
`LineBreakStatusTestCase` fails. A change to `LineLayoutManager` now reaches Word mode through the seams marked "Word
mode's seam"; run the 19 ported Word tests with it. Phase 3 (D11, CR-031 §6.2), CR-023 §4.2's mark under Word mode
with no mark on a line of white space only, is MERGED too at c4ba99965 on Jason's word. r52 failed b305: an empty
paragraph beside two column-filling floats was marked, and measuring the emergency break against the column put about
1,100 overflows into discarded passes. r53 passed b306 against b304 with 0 movers, events equal. Then §9, at docx4j-12's report and Jason's wish: Word mode
laid a paragraph twice at a restart after it. Its last-line `LeadingGlue` sits behind the break with the paragraph's
block as position, and `PageBreaker.handleFloatLayout` and `RestartAtLM` read again from the next positioned element.
Both loops now skip the glue, merged at 531bf4f9c. Gate b307 on r54: 4253 and 13544 at an obstacle's edge, and 10598
(CR-026 §8's "blank kept at the restart") to Word's 8 pages, nothing else moving. Then §10, on Word's
`float-gap-words` probe and Jason's "build now, ship in .1": Word never breaks a word in the room beside a float. Word
mode's emergency break now measures against the column; a marked line's overflow is reported only from
`addInlineArea`; and beside an obstacle, a boundary that the orphans keep is an edge before a marked line. Merged at
2fe0ff3dd. Gate b309 on r55: 0 corpus movers, the probe +7, `line`/`linebig` falling only (17776 to 8382, 3243 to 61).
Then §11, on Word's `float-gap-tables` probe and Jason's ruling via docx4j-12 that the fork does it for `fo:float`: a
table or block-container whose FO fixes a width greater than the room beside a side float goes below it (CR-024 §11.20's
rule, no longer confined to obstacles; the width read past the space resolver's auxiliary box; a block that fixes no
width never wider, since two overlapping floats leave a negative room, 8985 in b312); and a float's intrusion ends at a
forced page break, where it had narrowed the next page (the probe loss that kept the rule from floats in b270).
Capability `wide-block-below-float`, the twenty-ninth. Merged at a7fff982b. Gate b314 on r57 against b311: 6 movers, all
toward Word. **b314 on r57 is now the baseline.** docx4j's step 2 (floating wide tables) is not kept; its guards are
docx4j's. Open: a float's anchor's first word in a sliver stays beside it (pinned in `TableBesideFloatTestCase`); a
second floating table beside a first runs past the margin. The move alone is tagged `CR-031-phase1` (3d9a41143; local, not pushed). To trace a gate mover here,
run RenderFo on the gate's own classpath file (`~/fidelity-cr030/cp-b30N.txt`), one pass, with the changed classes as
a javac overlay. Read positions with mutool, not pdftotext's columns. docx4j 17.3.6 waits on `2.12-docx4j.1` on
Central, which is Jason's call, as is the push of `2.12-docx4j.1` and of the tag. The paragraph that follows is the state of 2026-11-01, kept
as history.

Last updated 2026-11-01. **Work is on `2.12-docx4j.1` (snapshot `2.12-docx4j.1-SNAPSHOT`), on Jason's word "start
2.12-docx4j.1": cut from `2.11-docx4j.9` at cc98fa4c0, Apache's 2.12 release (`fop-2_12` at 69e912b39) merged at
263be37e7, then the line commit (revision, `Docx4jFop.APACHE_FOP_LINE = "2.12"`, CI's branch lists, docs); `fop/CR-030`
(`docs/developer/change-requests/CR-030-apache-fop-2.12.md`) records it. Pins are Apache 2.12's: Batik 1.20,
xmlgraphics-commons 2.12, ant 1.10.18, bouncycastle 1.86 (`jdk15to18`, provided). CR-009's three commons
workarounds are undone (the FOP-3311 and FOP-3326 reverts and d9f000cdc's PDF/A test expectation): fifteen files are
Apache's again. CI's command green on JDK 21: 3936/0, 4 skipped, checkstyle 0, spotbugs 0. GATED PASS: b298 on r50
(`~/fop-renderers/r50-CR-030-bb92342d3/`) against b297, run with Batik 1.20 and commons 2.12: 0 movers, events equal, 27
hooks; b298 on r50 is the baseline for later gates. Registry `fop/CR-030` in_progress (portfolio 5b9c9dc). docx4j stays on
`.8` until Jason orders the move, which brings `FopCapabilities.BUILT_FOR_LINE = "2.12"`. `2.11-docx4j.9` never ships. Everything is local until Jason pushes
`2.12-docx4j.1` (and `.9`'s two docs commits, da6c8a00a and cc98fa4c0, which it carries). Release note draft
`docs/release-notes/2.12-docx4j.1.md`. **CR-028 retraction, found re-measuring for the JIRA draft on Apache FOP 2.12
(its binary, Batik 1.20) and `main` 1301bcf74:** the hole stands (from a file base URI the `use` fragment, `tref` text and
`file:` picture are drawn; Batik 1.20's protocol check does not close it), but the "second cause", FOP's
`AbstractFOPImageElementBridge` bypassing the user agent's rule, was wrong: Batik's `SVGImageElementBridge`
checks in `buildImageGraphicsNode` before FOP's `createImageGraphicsNode` override, in 1.19 and 1.20 (bytecode, and
measured on 2.12, `main` and r43). The fork's bridge check is redundant, harmless. CR-028 §2, the README row, the
`.8` correction in the `2.12-docx4j.1` draft note and the JIRA draft say so; the upstream branch
`FOP-svg-external-resources` still carries that hunk, to drop before the PR. The JIRA's public-or-security@ question is
still Jason's.** The paragraph that follows is the state of 2026-10-30, kept as history.

Last updated 2026-10-30. **`2.11-docx4j.8` is RELEASED: on Maven Central since 2026-10-30, Jason's deploy (JDK 21, on
this machine) from the pushed branch at the version commit b7f6ad8bf, verified from Central (68 files, checksums and
signatures good, 27 capabilities; core sha256 1292e531...; the published classes byte for byte r49's, the gated jar),
tagged `v2.11-docx4j.8` there (made here, pushed by name by Jason the same day). It carries `fop/CR-028` and
`fop/CR-029`; the release note `docs/release-notes/2.11-docx4j.8.md` is closed: the docx4j session read the Central
jars as gate b294 against b288 (0 movers, events equal, 27 hooks) and moved `docx4j-export-fo` to `.8` at docx4j
9d6952973 on VERSION_17_3_5, for docx4j 17.3.5 (Jason's next release, ImportXHTML 17.3.5 after it). Registry `fop/release-2.11-docx4j.8` done (portfolio 0c7afbd). Work is now on
`2.11-docx4j.9` (snapshot `2.11-docx4j.9-SNAPSHOT`), cut from b7f6ad8bf and added to CI's branch list; pushed by
Jason 2026-10-30, CI green on it (run 41014099946). Nothing is ordered for `.9`. Still waiting on Jason: his OK on the two JIRA texts and his push of
the two upstream branches, as below; and for CR-028, whether the report goes to Apache as a public JIRA or privately
to security@apache.org (raised 2026-10-30; the fork's own docs describing it went public with the `.8` push). Apache
`main` is two commits past the upstream branches' base 7b96ab1a4 (FOP-3363, FOP-3366), no Apache release; re-check
both branches on it before the pull requests. The runbook's Signing section now says which key signs (C641C2A9AFA87A3B,
not 873D9B7B).** The paragraph that follows is the state of 2026-10-29, kept as history.

Last updated 2026-10-29. **The working tree is on `2.11-docx4j.8`, which carries two CRs merged 2026-10-29 on Jason's word, both unreleased and local until Jason pushes (the branch was 7 commits ahead of origin before the second): `fop/CR-029` (a solid border is drawn without a clip where its corners need none: Jason saw the docx4j pricing document's table rules vanish in Okular until zoomed; `BorderPainter` clipped each side to its corner share, half the width for a collapsed inner border, and poppler snaps thin lines but not clips; no option, no capability; `docs/developer/change-requests/CR-029-border-hairlines.md`; fast-forward to a14709f7b; gated PASS b286 on r48; Enterprise CR-001 §6.6 item 52 added and closed, 7de78cd and 6fd9002; registry done, portfolio 8a29d92) and `fop/CR-028` (an SVG's external resources refused unless `data:`, option `svg-embedded-resources-only`, on by default in the fork, off upstream, the twenty-seventh capability; `docs/developer/change-requests/CR-028-svg-external-resources.md`; code 63a08b0a2, merged by a merge commit since `.8` already had CR-029, the README rows and the `.8` release note's two entries combined; gated PASS b287 on r47 against b285, 27 hooks). The merged head's jar r49 (`~/fop-renderers/r49-merge-CR-028-1cdf26fab/`, sha256 eee3cba6...) gated PASS b288 against b286: 0 movers, events equal, 27 hooks; b288 on r49 is the fork's baseline for later gates. The `.8` release note is `docs/release-notes/2.11-docx4j.8.md`. Waiting on Jason, for each CR: his OK on its JIRA text (`docs/upstream/svg-external-resources.txt`, `docs/upstream/border-hairlines.txt`), then post it and rename the upstream branch to its number; his push of the upstream branches `FOP-svg-external-resources` (b6bfdc227) and `FOP-border-hairlines` (533c0c0e4) in `../fop-upstream-wt`, then the pull requests from `../fop-upstream-prs/`. Incidental: `RowFirstPartRoomTestCase`'s change notice names CR-012's page-number-zero hook, a copy-paste slip, unfixed. Measuring tools for CR-029: `~/fop-session-tools/2026-10-29-cr029-border-hairlines/`.** The paragraph that follows is the state of 2026-10-16, kept as history.

Last updated 2026-10-16, morning. **`2.11-docx4j.7` is RELEASED: on Maven Central since 2026-10-16, Jason's deploy from
the pushed branch at the version commit ecaa37c40, tagged `v2.11-docx4j.7` there (the tag local until he pushes it);
verified from Central (core sha256 4161643c...; `docs/developer/releasing.md`, the sixth release). Work is now on
`2.11-docx4j.8` (snapshot `2.11-docx4j.8-SNAPSHOT`), cut from ecaa37c40 and added to CI's branch list; the branch is
local until Jason pushes it. `.7` carries all of CR-024 phase A, `.6`'s content and `fop/CR-027`; the release note
`docs/release-notes/2.11-docx4j.7.md` is closed: the docx4j bump line is in (docx4j 0dd167d8e on VERSION_17_3_3,
for 17.3.3; its gate b281 of the Central jars 0 movers, every event count equal). Two fixes went in after the branch was first pushed, both from Jason's
testing of m1 in the sample (a user's letterhead, local only): CR-024 §11.20 (1dce69b21, r44 and r45: a sliver under
1pt beside an object is no room, `Obstacle.MIN_ROOM`, and a table or container whose FO fixes a width greater than the
room goes below the object, `fixedIPDOf`; r44's rule had reached `fo:float` and lost a floating-table probe and 8985 in
gate b270, so it is confined with `handlingObstacle()`; r45's b271 0 movers) and §11.21 (2adfbfc2c, r46: a block's last
line is fitted above a band with the border and padding its block closes with, `textBottomOfBox`,
`SpaceResolver.borderAndPaddingBeforeBreak`; the border's width counts, space-after does not, that line alone goes
below whatever the widows; from the docx4j session's two Word probes `table-floating-page-border-above` and `-2`, all
eighteen cases at Word's lines here and in its gate b273, 0 movers on the corpora; m1's 42pt gone). Because each fix
had to go under the version commit, that commit was reset and re-applied three times and the pushed branch replaced
with `--force-with-lease` at Jason's choice (he ran it; the session's permissions deny a force push); the runbook's
sixth-release section records it. The docx4j side of the border rule needs nothing. Open items for `.8`: nothing
ordered; phase B of CR-024 on Jason's word; m1's remaining offsets (its letterhead top about 4pt, page 2's start about
22pt) are the same on r45 and unread. Harness for a docx4j FO: `~/fop-session-tools/2026-10-15-renderfo/` (compile
`RenderFo.java` into a scratch dir with the renderer's classes first on the docx4j session's classpath file, the
latest `~/fidelity-cr030/repro/*-cp.txt`); a probe's lines are read with `mutool draw -F stext` (the glyph-box bottom
is the docx4j session's measure) and its rules with `mutool draw -F trace`.** The paragraph that follows is the state
at the evening of 2026-10-15, kept as history. **r43 at `~/fop-renderers/r43-CR-024-a367207fb/` (sha256 10ce70b6...) IS the fork's
head and was handed to the docx4j session (full suite 3927/0, checkstyle and spotbugs clean under CI's command).** It
carries CR-024 §11.18 (a band's top inside the first line after an edge is beside that line; 6603's heading from 290.25
to 302.25 under docx4j's managers, at Word's 302.2: the 300.2 in the earlier sections was a misreading, retracted in §11.18)
and §11.19 (widows and orphans kept beside an obstacle, `PageSequenceLayoutManager.handlingObstacle()`; 3955's 2+1
split was Apache's relaxation to 1 beside a float on the re-read, copied in docx4j's line manager, which the docx4j
session mirrored and, with a second cause of its own found on r43, has 3955's item whole on page 2: its soft-return
test took the first fo:block on a position chain, which on the re-read is the paragraph's, not the nested preserved
block's; fixed there, gated on `.6` too, b269). r42's gates: control b264 0 movers; candidate b265 finishing. r43's
gates: candidate b268 the frame probe +32, nothing else moved; docx4j's frames committed unpushed on VERSION_17_3_3
(dd55984bc, 5f584872c); b269 (`.6` with those line-manager changes, against b266) 0 movers, so the released renderer's
output is unchanged but for `w:wrap="none"` frames, which reserve no band. Nothing open between the sessions on frames. Both
traces were made with `~/fop-session-tools/2026-10-15-renderfo/` (lays a docx4j FO out through docx4j's own FOP path
with its managers, the renderer's classes first). r42 (70329626b, checkstyle only over d89ccf85f) was the head before. 70329626b is checkstyle only: CI's own command
(`mvn package checkstyle:check`) found seven violations that the phase A commits 2c4d33c62, c79fefc86, bf0a439c3 and
98daf581f had recorded as clean (empty `if` shells left where trace prints were stripped, and long comment lines),
so run CI's exact command, not a bare `checkstyle:check`, before calling a commit clean; origin's tip of the branch
is 3fa338c0e, before all of CR-024, so CI never saw them.** **`fop/CR-024` phase A, the page-anchored half, is MERGED to `2.11-docx4j.7`**
(fast-forward on Jason's word, tip f98834c2c; the branch `CR-024-obstacles` is kept at the same commit; built on it
the same day, cut off `2.11-docx4j.7`; Jason's order of 2026-10-15: phase A alone, the page-anchored half first, since the docx4j session's
CR-032 phase 4 waits on it; the design is CR-024 §4 as corrected by §10, which overrides §4 where they differ; §11 is
the as-built record). Increments 1 and 2 are built and committed (bf0a439c3, 61f53844a): `fox:wrap`, `fox:wrap-sides`,
`fox:wrap-distances` on an absolutely positioned `fo:block-container`, capability `obstacles-in-the-line` (the 26th),
the obstacle registry, the obstacle as a virtual float through CR-023's pending-intrusion mechanism, and the restart
from the page's first break (§10.1); layout test `block-container_fox-wrap.xml`, nine cases; full suite 3927/0,
checkstyle clean. The narrowing reaches docx4j's line manager through the reference IPD, so its side is the
attributes only for this half (no `LineLayoutManager` or `LineBreakPosition` signature changed; tell it before any).
Then, from Word's readings of the nine `picture-page-square` probes (the docx4j session cut them and read Word's PDF
the same day; `~/fidelity-cr030/readings/2026-10-15-picture-page-square-word.txt`): every phase A case matches by
construction, case 2 (both sides) is phase B, and one rule the fork lacked was built (70eccedfc, CR-024 §11.3): a
line is beside an object, or a float, when its text crosses the band, not when its leading alone does; the float
edge moves by one line where the leading alone crossed (`float_overflow-below.xml`, one expectation updated; the
rest of the suite unchanged). Then the docx4j session ran r31 on the probes with `fox:wrap` written and found two defects, both fixed
(3a33174a9, CR-024 §11.4): the band started a line late where its top fell inside a paragraph's first line
(orphans leave no break element there; `LineLayoutManager` now emits one of infinite penalty, class line, only in
a page-sequence that carries an obstacle, which only a pending band's edge may take), and a container with no room
on either side left zero-width lines (it now clears the column). Its readings also corrected the foot rule: Word's
line box carries its leading above the text, so the foot test is the pitch top less the half-leading below. Its
control gate b233 (r31, no `fox:wrap`) had 0 movers: the float edge change is inert on the corpus. Then its r32 corpus gate (b236: the probes to 0.9564, 13544, 4621, 4253 and 5075 to Word's; control b235 one
mover, 2189 -2, the foot rule, unread) found two defects losing content, both fixed (e673e56f2, CR-024 §11.5):
the page-top edge at a forced page break restarted one level inside the block carrying the break, which docx4j's
line manager did not survive (now the block itself, 3475); and a clearing band that pushed its own anchor box past
the page's foot had cleared the page for nothing (8362): the obstacle is now deferred, the page breaks before the
box as CR-023 breaks before an anchor, and the obstacle is taken up on the page the box lands on. Handed to the
gate: r33 at `~/fop-renderers/r33-CR-024-e673e56f2/` (sha256 e0a757b2...; r29 to r32 earlier). r33's gate (CR-024
§11.6): control 0 movers; candidate b239 17 movers, 8362 fixed (+1), the probes and corpus gains hold, left 3475
-30 (traced here under docx4j's managers with its recipe, twice: not docx4j's, but FOP's restart at a block
carrying break-before, which served the break again and lost the block; fixed 98daf581f, a block read again after
an edge gets `SUPPRESS_BREAK_BEFORE`; under docx4j's managers page 6 draws 1714 characters against the control's
1713; r34 at `~/fop-renderers/r34-CR-024-98daf581f/`, sha256 e283ae5b..., handed to the gate), 3955 -2 and
6603 -2. The r34 gate (CR-024 §11.7): 3475 fixed; left 13544 (4 pages to Word's 3: the clearance to a band's
foot leaked across the page break, fixed 42f51bdd1, `PageBreaker.startPart` drops it on a new page; r35 at
`~/fop-renderers/r35-CR-024-42f51bdd1/`, sha256 00455a81..., handed to the gate), 3955 (a frame's own lines 609pt
low in the gate; does not reproduce here with either set of managers) and 6603 (seven top-and-bottom frames on
one page: limit (ii) of §11.1). 3955 was retracted by the docx4j session (its script had paired Word's address
line with the footer's repeat). Several obstacles on one page is BUILT (2c4d33c62, CR-024 §11.8: the page's
obstacles a set on the breaker, the lines narrowed by every obstacle whose band holds them, the foot of one the
start of the rest, a top an event too, the list's first page scanned for its obstacles before the walk; test
cases 16 to 18; r36 at `~/fop-renderers/r36-CR-024-2c4d33c62/`, sha256 7be13ae9...), for when the docx4j session
brings the frames back (it took them out meanwhile, gate b243). **The r35 pair is in (CR-024 §11.9): control b244 0 movers;
candidate b245 13 movers, no line lost, the probes and corpus gains as listed there.** MERGED 2026-10-15 on Jason's
word: `2.11-docx4j.7` is at f98834c2c (r35's gated code plus the several-obstacles commit 2c4d33c62, which gets its
own gate with the frames on r36); the `.7` release note carries CR-024's entries (draft). The fork's baseline for
later gates is b245 on r35 until r36 is read. Registry `fop/CR-024` stays in_progress (phase B waits on Jason). **Jason accepted 2026-10-15: `fox:float-x` and the width provider are dropped from phase A (CR-024 §11.10); phase A closes with the frames' gate on r36; phase B, text on both sides, on his word.** 13544 still ends a page over Word (its page 2 opens 25pt low,
the anchor paragraph that did not fit below the table; Word's placement unread). docx4j's side is committed (2026-10-15): docx4j 597b168c9 (CR-032 phase 5, `fox:wrap` on
page-anchored pictures, text boxes and tables, and `WordLineLayoutManager`'s edge-only breaks; frames still out),
Enterprise ebde2ed (§6.6 item 11 closed with the fork's line: merged at f98834c2c, hook `obstacles-in-the-line`,
CR-024 §11, gated b245 on r35), portfolio b4fe7f6 (the `fop/CR-024` entry and its baseline). The frames' r36 pair ran
(2026-10-15): its control b246 (frames out, r36 against r35) had 5 movers, all losses, the picture probe 9 pages to
17, a regression of several-obstacles: a fresh element list after a forced page break kept the page before's
obstacle set, cleared only when the breaker opened the page, after the list's algorithm had run. FIXED on
`2.11-docx4j.7` (9ebb77034, CR-024 §11.11: a fresh list drops the set; the pending check from the set only after a
float's foot; the first-page scan stops at a forced break; test case 19); The r37 pair (CR-024 §11.12): control b248 clean but for
`table-floating-anchor` -4 and 5075 -1; candidate b249 found 5218 (a form with eight small top-and-bottom frames)
throwing in `handleFloatLayout`. FIXED on `2.11-docx4j.7` (c79fefc86): a break is an edge only where its restart
resolves (`edgeRestartable`, mirroring the resolution, which walks the break's manager up to the next box's chain),
never before a box without content; and an obstacle met while an offset float (CR-023) is pending waits for a later
list (the probe's page 5 had both, and the pending top had collapsed to zero). 5218 renders as its control; its
page-top frames are a recorded limit (their band inside a paragraph's nested picture block, the only break before
it a keep penalty of an empty run). 5075's two empty lines are unread (no text to measure by here). r38 at
`~/fop-renderers/r38-CR-024-c79fefc86/` (sha256 b0c25774...) IS the fork's head. **Its pair is in (CR-024 §11.13):
control b250 one mover, the anchor probe's +4 recovery, events equal; candidate b251 (frames on) 5218 clean, 3955
and 6603 -2 lines each, so docx4j keeps its hidden band copy for frames and its phase 5 stays as committed. The
head is gated.** Then 6603's frames read against Word's PDF (CR-024 §11.14): the clearance from an edge ran to the
first event only, forgetting a taller band still active there (fixed: `PageBreaker.continueBesideObstacles`, one
routine for both edges, every consecutive clearing band one clearance); and Word lays a frame's following text
below the frame, not in the gaps between frames, so `fox:wrap="below"` (`EN_BELOW`) was added for frames, the
band from the anchor to the foot. ba77807a7, r39 at `~/fop-renderers/r39-CR-024-ba77807a7/` (sha256 f2628a93...)
was handed over; the docx4j session reran the frames (CR-024 §11.15: control 0 movers; with `below` 6603 held,
its last 81pt its own footer-table band copy, fixed on its side; 5218 a page over Word, since all its frames are
anchored at the flow's start and `below` sends the body below the lowest, at the page's foot, where Word keeps the
body at the frames' height: which frames get `below` is the writer's choice from the docx, told; 3955's -2 is a list
item split at a page's foot under docx4j's managers only, no CR-024 hunk in the managers it copies, its
`WordListItemLayoutManager`'s restart to compare). Two renderer fixes from 5218 (7bf13d689): the deferral's push
estimate from the content within a band, and a band above every line given up; test case 21. r40 at
`~/fop-renderers/r40-CR-024-7bf13d689/` (sha256 2b4c21e8...) IS the fork's head; `.7` goes nowhere without
7bf13d689. 5075's two empty lines unread. **r40 gated (§11.16): control 0 movers; the frames as obstacles under docx4j's
writer rule (`below` in the page's upper half, `top-and-bottom` in the lower) put 5218 at Word's pages and 6603 at
1.0; only 3955 -2 is open, a legal split Word avoids by luck, its element-list comparison deferred.** Jason reopened the frames (a Word probe, `frame-page-bands`, twelve cases, on the share for his run): with
plain `top-and-bottom` 6603's body went through its frames, a clearance lost in a chain of edges (the float part
never took the clearance pending from the edge before; fixed 3a572c729, CR-024 §11.17; r41 at
`~/fop-renderers/r41-CR-024-3a572c729/`, sha256 4c4be43f..., IS the fork's head). With the fix, top-and-bottom on
6603 gives the gap layout under the stock managers (the heading fits an 11.35pt gap by 0.08pt on FOP's text box)
and should give Word's 300.2 under docx4j's 12pt line boxes. **The probe golden came in: Word's rule is plain
top-and-bottom (cases 1 to 9 to 0.3pt; `w:wrap="none"` gets no band; an at-least frame's band is its at-least
height), so `below` is DROPPED (the last commit; test case 20 rewritten) and `block-progression-dimension.minimum`
on a positioned container is now honoured as the least of its extent (the docx4j session will switch to `.minimum`
for at-least frames once r42 shows it). Open: under docx4j's managers on r41 an empty paragraph of 6603 lands in the
11.35pt gap at 238.6 (its FO `~/fidelity-cr030/repro/r41-frames-tb-6603.fo`, classpath `r41-frames-cp.txt`; the
docx is `~/fidelity-real-c2/resaved-nofields/14_de-DE_num_tbl_6603.docx`, run by the recipe in
`r33-3475-howto.txt` with the renderer's classes first); a trace print at the pending-edge decision was being added
to `PageBreakingAlgorithm.considerLegalBreak` (not in the tree) to read which paragraph and its line box. Gates
running on the docx4j side: b261 (r41 control), b262 (candidate), b263 (`.6`).** Phase A is
closed but for that; phase B on Jason's word. Jason's earlier decision on the frames (2026-10-15, via the docx4j session): the frame
grouping is committed (docx4j 565895f29, renderer-independent, gated on `.6`: 6603 +4, nothing else; Enterprise
3b6b38a); frames as obstacles (the writer rule) and the page-foot table rule are held uncommitted until 3955's
list-item split is read, against r40, when the element-list comparison offered here is taken up. Nothing needed
from the fork meanwhile. The docx4j session's
own status (16:25): CR-040 phase 2 committed unpushed, its frame fixups uncommitted until its gates are read, nothing
needed from Jason yet. 2189 -2 in the r32 control is the float area's height in docx4j's render, not the foot rule
(§11.5), docx4j's to measure. On its PASS: merge `CR-024-obstacles` to `2.11-docx4j.7` by fast-forward, release note
`docs/release-notes/2.11-docx4j.7.md` (not yet written), §6.6 item 11 narrowed in the Enterprise file (Jason's;
`git status` first), registry. Then increment 3 (the width provider and `fox:float-x`). **docx4j's
`WordLineLayoutManager` needs the same boundary break element in its copy** (told 2026-10-15, gated on the
capability and `PageSequenceLayoutManager.hasObstacles()`); until it is in, its own managers still start the band a
line late in that shape. The docx4j session (2026-10-15): page-anchored objects stay at their anchor mid-flow
(decision 4: no); the corpus has few of them (two square pictures, a handful of frames, one top-and-bottom shape),
so the probes are the measure (`~/fidelity-cr030/readings/2026-10-15-picture-page-square-*.txt`, reproducers under
`~/fidelity-cr030/repro/r31-*.fo`, which render here through the harness under `~/fop-session-tools/2026-10-08-cr025-row-foot/`);
its candidate gate b234 (writing `fox:wrap`, on r31) is running. **Next:** nothing in
phase A but the frames' gate on r36 (increment 3, `fox:float-x` with the width provider, was dropped by Jason, CR-024
§11.10: docx4j's padding gives the same one-sided intrusion; the provider is phase B's); phase B on Jason's word. Registry `fop/CR-024` in_progress (tasks.yaml edited and accepted
here, uncommitted: it carries the docx4j session's CR-032 entries and enterprise edits, so the commit is its). On the
gate's PASS: merge to `2.11-docx4j.7` by fast-forward, §6.6 item 11 narrowed in the Enterprise file (Jason's;
`git status` first), release note. **The next merge of Apache `main` waits** for the next batch of our pull requests to land or
an Apache release, whichever first (today `main` is seven commits past CR-027's base: FOP-3354, which the fork
has, and a 2.12.0-SNAPSHOT bump with snapshot Batik and commons; a day's merge, pom and workflow conflicts only). Read Enterprise CR-001 §6.6 before
proposing anything, as the section above says.

**State.** Work is on `2.12-docx4j.1` (2026-11-01, `fop/CR-030`: the base is the Apache FOP 2.12 release); there is no
`2.11-docx4j.9`. `2.11-docx4j.8` is on Maven Central (2026-10-30, released by Jason from the pushed branch at b7f6ad8bf,
`fop/CR-028` and `fop/CR-029`; the seventh release in `docs/developer/releasing.md`).
What follows is the `.7` state, kept as history. `2.11-docx4j.7` is on Maven Central (2026-10-16, released by Jason from the pushed branch), tagged
`v2.11-docx4j.7` at `ecaa37c40`, verified from Central (the sixth release in `docs/developer/releasing.md`; core sha256
4161643c...); `docs/release-notes/2.11-docx4j.7.md` says what it carries: `fop/CR-027` (Apache `main` at c2d7e0aca)
and `fop/CR-024` phase A (`obstacles-in-the-line`, the twenty-sixth capability, §11.1 to §11.21), gated by the docx4j
session through b273. Work is on branch `2.11-docx4j.8` (snapshot `2.11-docx4j.8-SNAPSHOT`), cut from the release
commit. What follows is the `.6` state, kept as history. `2.11-docx4j.6` is on Maven Central (2026-10-09, released by Jason from the pushed branch), tagged
`v2.11-docx4j.6` at `76a413acf`, the version commit, verified from Central (`docs/developer/releasing.md`, the fifth
release; core sha256 c0a8f9e4...); `docs/release-notes/2.11-docx4j.6.md` says what it carries: `fop/CR-022`
(`clear-after-side-float`, the three edge-search fixes), `fop/CR-023` (`float-offset`, `float-overflow-below`),
`fop/CR-025` (`row-first-part-room`), `fop/CR-026` phases A and B (`column-widths`, `column-balancing`), twenty-five
capabilities, each with its CR under `docs/developer/change-requests/` and all gated PASS by the docx4j session, whose
read of the release code (b218 = its cand120 on r27 against b215) had one mover, 12301 +5, its own keep-chain change.
The docx4j session reads the published jar against b218 and then moves `docx4j-export-fo` to `.6`; docx4j 17.3.1
(2026-10-07) depends on `.5`. Work is on branch `2.11-docx4j.7` (snapshot `2.11-docx4j.7-SNAPSHOT`), cut from the
release commit, added to CI's branch list and pushed (CI ran on it: the list change works); it carries the
post-release commit and `fop/CR-027`, the merge of Apache `main` at c2d7e0aca (gated PASS b220, unreleased; the
merge commit and its docs are local until Jason pushes the branch). `.5` (2026-10-07,
`724e92d1c`), `.4` (2026-10-04, `75f9b0262`), `.2` (2026-10-02) and `.1` (2026-09-25) are the earlier releases;
`.3` never shipped. Jason pushed the tag `v2.11-docx4j.6` and the branch by name on 2026-10-09. `fop/CR-019` (ActualText per cluster) is designed and waits on Jason.

**Upstream.** Every fix has a JIRA and an open pull request on apache/xmlgraphics-fop, cut against Apache `main` on
a branch named for its number, each measured on `main` and passing the full suite and checkstyle (2026-10-03): #108
FOP-3339 (empty glyph), #109 FOP-3340 (radical), #110 FOP-3341 (lookup fallback), #111 FOP-3342 (shared default
langsys), #112 FOP-3343 (kerning flag), #113 FOP-3344 (letter spacing on the DP path), #114 FOP-3346 (selector
drift), #115 FOP-2918 (surrogate pair), #116 FOP-3345 (ToUnicode for substituted glyphs, stacked on #114 and #109),
#117 FOP-3347 (format characters); and from before, #106 FOP-3328 and #107 FOP-3330. Since then: #118 FOP-2349
(`fop/CR-010`, stacked on #113), #119 FOP-1896 (`fop/CR-015`), #120 FOP-3348 and #121 FOP-3349 (`fop/CR-011`, items
36 and 37; both merged to Apache `main` 2026-10-05, the first of ours to land), #122 FOP-3350 (`fop/CR-012`'s page
label; the page-number-zero option itself is not sent, Apache keeping to XSL), and, 2026-10-07, #123 FOP-3354 and
#124 FOP-3355 (`fop/CR-020`, items 45 and 44; #124 stacked on #123), and #125 FOP-3356 (`fop/CR-021`, item 46).
Review began: Joao Goncalves (committer) merged #120 and #121 as the two with layout tests, closed FOP-3339 as a duplicate of
his FOP-3352 (his fix guards the last glyph only, ours any empty glyph; the crash case is his; #108 closed 2026-10-08 with a note
offering the general form as a follow-up), and asked on FOP-3340, FOP-3346, FOP-3347 and FOP-3350 for an FO, on FOP-3340 "for all
the other tickets". Answered 2026-10-08 on every ticket that can have one (comments 18124627 to 18124630 and 18124651 to 18124660;
the FOs, configs and a README under `docs/upstream/repro/`), each verified on `main` 5be8c69b6 and on its fix branch: test-tree fonts
for FOP-3343, FOP-3344, FOP-2349, FOP-1896; Carlito or DejaVu Sans for FOP-3341, FOP-3342, FOP-3345, FOP-3356 (DejaVuLGCSerif's
DFLT script carries liga and kern, so it cannot show the first two); the variable Noto for FOP-3328. FOP-3350 has no FO in stock
FOP, FOP-3330 none to give. Two things learnt: #113 alone makes a letter-spaced word overprint the next (FOP-2349's half), so #113
and #118 belong together; and FOP-3342's 2.11 measurement for language="ro" does not hold on `main`, untraced.
FOP-3353 (filed 2026-10-07) reports a regression on `main` from FOP-3331: a float whose own child is a block-container is
put in the flow; pull request #126 (2026-10-08, branch `FOP-3353` at 57cc8a40b, the in-flow test against the width
available to the float) fixes it, its JIRA comment waiting on Jason's OK. This session posts to ASF JIRA directly since 2026-10-05, on Jason's OK per
item (see the memory note). The drafts under `docs/upstream/` are stamped with both numbers. If a reviewer asks for
changes, work in the worktree at `../fop-upstream-wt`; when #114 and #109 merge, rebase `FOP-3345` to its one
commit; when #123 merges, rebase `FOP-3355` likewise. `trunk` is at `upstream/main` (5be8c69b6, 2026-10-07).

**Upstream, checked 2026-10-15.** Apache applies our pull requests as its own commits ("by Jason Harrop" in the
subject) and leaves the requests open: #120 (FOP-3348, 5be8c69b6), #121 (FOP-3349, a36b42fab), #125 (FOP-3356,
c2d7e0aca) and, since the CR-027 merge, #123 (FOP-3354, bed50fc76 on 2026-10-09, our Java byte for byte, the test
reworded; JIRA closed Fixed, fix version `main`). Those four were closed here with a note on 2026-10-15 at Jason's
word, and #122 (FOP-3350, the page label 0, declined 2026-10-08 as a path FOP itself never reaches) with them. #108 closed
2026-10-07 (FOP-3352). The sixteen others are open and untouched since our FO reproducers of 2026-10-07: #106, #107,
#109 to #119, #124, #126; one comment from Glenn Adams on #116, encouragement. FOP-3355 (#124) was rebased 2026-10-15 at Jason's word
onto `main` at ced58ae40 as its one commit (765487a77; layout suite 748/0 and checkstyle clean on `main`; pushed by
name with `--force-with-lease`, the request told); FOP-3345 (#116) still waits on #114 and #109.
Apache `main` has moved seven commits past CR-027's base c2d7e0aca: FOP-3354, a version bump to 2.12.0-SNAPSHOT with
Batik 1.19.0-SNAPSHOT and xmlgraphics-commons 2.12.0-SNAPSHOT (snapshot pins again, as CR-009 §3.1 found), javadoc in
CI, "Allow branching" (the workflow), bouncycastle and ant bumps; a follow-up merge is a day and conflicts on the
pom and the workflow only. `trunk` is still at c2d7e0aca.

**Open, in order.**
1. *After the `.6` release* (tag and branch pushed 2026-10-09): the docx4j session reads the published core jar (coordinates and sha256 sent 2026-10-09)
   against b218 and bumps `docx4j-export-fo`; its gate line and commit go into the `.6` release note's header ("Reached
   users in docx4j 17.3.N") when they arrive. The items 2 to 6 below are history now: all of them shipped in `.6`.
2. *`fop/CR-022`, `clear` after a side float: DONE 2026-10-08*, gated PASS (b186b: band withheld, 0 movers; b191: band
   restored and `clear` on the table after it, 10855 at Word's 9 pages with its rubric table 1.4pt from Word's y, the
   text-box probes 1.0000) and merged to `2.11-docx4j.6` by fast-forward; unreleased, in `docs/release-notes/2.11-docx4j.6.md`.
   Capability `clear-after-side-float`, the twentieth. With it, CR-022 §3.5: three defects of the float edge search found
   on 4083 (the edge walked past on a page within its ratio, a kept break never offered as the edge, a deferred edge at a
   forced break inside a table throwing), §6.6 item 47; 4083 renders. Upstream not sent: `clear` on block-level FOs is an
   extension of XSL (draft `docs/upstream/clear-after-side-float.txt`, Jason's call); the edge-search fixes are Apache's
   defects too and would stack on FOP-3355 and FOP-3354 (not drafted yet). The docx4j side commits follow its second gate
   on the released `.5`.
3. *`fop/CR-023`: the offset float, and a line that does not fit beside a float set below it* (docx4j CR-032 §4.2):
   DONE 2026-10-08, gated PASS (b196 to b202 on r19 to r21; the fork's baseline b202 on r21) and merged to `2.11-docx4j.6`
   by fast-forward, the code at 989280390; unreleased. Was in progress on branch `CR-023-float-offset`. The design is
   `docs/developer/change-requests/CR-023-float-offset-and-overflow.md`; the first half, `fox:float-offset`
   (capability `float-offset`, the twenty-first), is built and measured (§4.1 as built; layout test `float_offset.xml`,
   four cases, committed 1760e33c2); the second, a line that does not fit beside a float set at its foot
   (`float-overflow-below`, the twenty-second capability), is built and measured (§4.2 as built; layout test
   `float_overflow-below.xml`, committed 63fdc0aee); both-sides wrap is sized only (§4.3). Full suite 3870/0, checkstyle
   clean. r18 (63fdc0aee) drew the float above Word's by the previous paragraph's space-after (the docx4j session's
   probes): the reference is now the anchor's own space-before only (5afcfc657, a fifth layout-test case); the jar is r19
   at `~/fop-renderers/r19-CR-023-5afcfc657/` (sha256 2cfbbf41...), handed to the docx4j gate 2026-10-08 with CR-023 §6's
   pass criteria and the registry text. Gate b196 (2026-10-08): the offset at Word's y on every probe shape, 6293 to
   Word's pages; two defects fixed since (two floats on one anchor crashed on a restart inside a table; a float the page
   cannot hold below its anchor was carried to the next page without it) and `float-overflow-below` measured inert on
   docx4j's tables (the moved line re-flows with its paragraph where Word's table precedes the paragraphs), so docx4j
   keeps its 2in bound and the capability may serve pictures (docx4j gates picture floats on it, and on float-offset,
   separately). Both fixed in 2f5db13ff (full suite 3870/0, checkstyle clean; `float_offset.xml` eight cases): r20 at
   `~/fop-renderers/r20-CR-023-2f5db13ff/` (sha256 c6054c41...) handed to the gate 2026-10-08, b197 (r19, docx4j's
   interim: single floats and bands with the offset, 6293 +16 to Word's pages, 6131 +2, 1616 +1, 9775 -5, 4083 -1) its
   baseline. docx4j's side is committed on VERSION_17_3_2 gated on float-offset; fop/CR-023 is in the registry.
   Gates b198 and b199 on r20 (2026-10-08): phase 2 whole +34/-8 lines against the renderer-alone control, 6293 +16, the
   pair probe 0.70 to 0.92, 3229 and 3640 right; one regression, 13419 -2 and a page, the page-end refusal firing on a
   page whose first-page master differs: the check now uses the page's own height, 989280390, r21 at
   `~/fop-renderers/r21-CR-023-989280390/` (sha256 a833d5d9...) handed to the gate. On r21 13419 is still refused, and rightly: its float's
   foot would lie 28pt past the body's foot (the docx4j session's numbers); r19 had drawn it into the footer region. The
   cause is docx4j's gap fill, fixed there; r21 is the gate renderer from here: b201 (r21 against r20) 0 movers; 9775's -5
   read as a docx4j table-height deficit the old padding had cancelled, the hook's placement being Word's; b202 (13419's
   docx4j fix, at Word's 3 pages) running. 9775 -5 unread
   by the docx4j session. b200 (picture and framePr floats on float-offset) running. On PASS: merge to `2.11-docx4j.6` by fast-forward,
   release notes closed, §6.6 item 8 narrowed in the Enterprise file (Jason's; `git status` first). Jason confirmed D2 here on 2026-10-08. Phase 0 (nine Word probes, the docx4j session, 2026-10-08, CR-032 §3 and §4 at cae13d3d1)
   settled it: `float-offset` stands (`fox:float-offset` on `fo:float`: the intrusion begins N pt below the top of the
   anchor block, space-before included; the lines that fit in the gap are full width above the float), `float-band` is
   WITHDRAWN (Word does not lay empty paragraphs behind a full-width table; FOP's zero-ipd lines beside a column-wide
   float already match Word for the narrower case), and the second half is both-sides wrap, §6.6 item 10, for this
   session to size: Word runs text down both sides of a centred float, with no minimum width. Serves §6.6 item 8. Back
   in from the band's withdrawal, measured (b189, 2026-10-08): a line whose content does not fit beside a narrow float
   overflows where Word moves the word below the float (6705, 1616, 9832, 8236, 14776 lose 1 to 11 lines on `.5` and r17
   alike), so "defer a line that does not fit to the float's foot" is CR-023's other half, separate from CR-022. The
   clearest corpus case for float-offset (docx4j session, phase 1, 2026-10-08): 4083's table, tblpY 51pt at the page's left
   edge; floated from its first line, FOP cuts the question above it into a column beside the table (-2 lines, a garbled
   page) where Word runs those lines full width and puts the table below them. docx4j guards that shape (an offset over a
   line and a half stays in the flow) until the hook exists.
4. *`fop/CR-024`, obstacles in the line (both sides and page-anchored wrap)*: DESIGN only, written 2026-10-08 at Jason's
   word (`docs/developer/change-requests/CR-024-obstacles-in-the-line.md`) from Word's own layout dialogs: the floating-table
   work is the one-sided corner of one model, a rectangle in the column with an anchor, offsets, a wrap mode, a side rule
   and distances; tables, pictures, text boxes and charts are the same input. Phase A a width per line (TeX's parshape:
   `BreakingAlgorithm.getLineWidth(int line)` is the hook, the line areas already take a width per line) with an obstacle
   registry and page-anchored objects as virtual floats, about two weeks; phase B a line in segments, two to three; §6.6
   items 10 and 11. Reviewed 2026-10-15 at Jason's word (CR-024 §10): the obstacle is known mid-list, so the
   breaker restarts from the page's first break when a band starts above it; the width per line comes from a
   provider on the layout context, below the line manager, since docx4j's is a private copy with its own greedy
   breaker; the pitch is a fixed point; no trial layout; it folds FOP-3331's in-flow path, float-overflow-below and
   the page-anchored question. Phase A 2.5 to 3 weeks. **ORDERED 2026-10-15 (Jason): phase A, see the top of this
   section; IN PROGRESS, increments 1 and 2 built the same day.**
5. *`fop/CR-025`, a table row at a page's foot needs room for its bottom margin*: DONE 2026-10-08, gated PASS (b208:
   11657's page 30 ends at row 53, row 54 opens page 31 whole, row 34 still split; 2451 +19 lines, 13383 +4, 2048 −1,
   nothing else moved) and merged to `2.11-docx4j.6` by fast-forward; unreleased, in the `.6` release notes. Hook
   `row-first-part-room` (`FOUserAgent.setRowFirstPartRoom(true)`, off by default: on by default it failed Apache's
   `table_empty-cells.xml`), the twenty-third capability; `TableStepper` adds to the first break element inside a row
   the after padding and border its cells give up at a split, `RowFirstPartRoomTestCase`. r22 failed the gate because
   the margin was combined by `max` with the split's carved-out width, which docx4j's retained padding-before made the
   larger (CR-025 §3); §6.6 item 48 records the rule, the mechanism and the fork commit. docx4j's side 2b914e69a. A
   harness caveat, the docx4j session's: the scoreboard's in-order line parity misreads this pagination fix on 11657
   (−55) where a strict same-page pairing rises 4012 to 5347 lines; an open harness question, not the fork's.
6. *`fop/CR-026`, columns of unequal width in the region body* (§6.6 item 49, the docx4j session's measurement on
   10598, 6116, 1137 and 11092, 2026-10-08): PHASE A DONE 2026-10-08, gated PASS (b211 on r24, b212 on r25 0 movers)
   and merged to `2.11-docx4j.6` by fast-forward. **Phase B DONE 2026-10-08: built on branch `CR-026-balancing`
   (commits 1d6dd8be6 and 0d14ae993, capability `column-balancing`, the twenty-fifth), gated PASS on r27 (b214 0
   movers; b215, docx4j writing near-equal widths under the capability: 11126 to 1.0000 and Word's page, 6116 +65,
   394 +50, all at Word's page counts, nothing else moved) and merged to `2.11-docx4j.6` by fast-forward; the
   fork's baseline for later gates is b215 on r27. §6.6 item 49 carries it (Enterprise 9c438e4, item open for the
   remainder); the registry has `fop/CR-026` done at aff684a6f. Nothing open on phase B but Jason's push.** r26's reading (CR-026 §9, end): 6116, 1137 and 11092 identical to r25. 6116 because
   a list beginning at a `break-before="column"` block was re-read as the break alone (fixed in 0d14ae993) and,
   with the fix, because each of its two-column stretches holds an explicit column break, so nothing balances;
   1137 because its unequal sequence's two flow children are both `span="all"` (docx4j's writer, nothing in the
   columns; 11092 asked to be checked). So the corpus has no balancing measurement yet: 11126 (its FO balances
   82/83 here where it was 66/4) would be one if docx4j wrote its near-equal widths.
   Gate (2026-10-08): b213 (r26 against b212) 0 movers; 11126 read on r27 with its near-equal widths 0.9560 to
   1.0000, so docx4j lifted its 5% rule under `column-balancing` (cand118, 824a384d6); b214 and b215 as above. Not the §3 design (trial restarts on the breaker's own managers, which a restart
   inside a paragraph mutates destructively and which column 1's later `addAreas` reads): a height cap found by
   bisection (`PageBreakingAlgorithm.setBalancingCap`), each trial laying the list out column by column on a
   throwaway flow layout manager made by the maker for the same `fo:flow`, positioned where the breaker's list
   began (`UnequalColumnBalancer`, CR-026 §9), so docx4j's own managers lay the trial out and need nothing exposed.
   Measured: 33/31 with the heading on page 1 where it was 58/21 and the heading on page 2; the restarted page
   49/47; three columns 33/33/31; 11126's FO 82/83; 10598 unchanged. Full suite 3882/0, checkstyle clean, layout
   tests `region-body_column-widths_balance.xml` (new) and `_span.xml` (now balanced). On PASS: merge by
   fast-forward, release note's "Gate: pending" closed, §6.6 item 49 narrowed further in the Enterprise file
   (Jason's; `git status` first), registry. The §3 text that follows is the design as first written.
   Start from CR-026 §3 phase B (balance by trial: a candidate break in
   the first column, the remainder re-laid from it at the second column's width, the heights compared, a bounded
   search, the first column's areas added only when the search ends) and §5's mechanism (the changing-IPD restart
   adds column 1's areas and notes the committed position before column 2 is laid, so the restarted list begins in
   column 2, `getStartingPartIndexForLastPage` returns −1 and `BalancingColumnBreakingAlgorithm` sees column 2
   alone; a span="all" block then opens the next page behind an empty span, as `region-body_column-widths_span.xml`
   pins today: 66 and 4 lines, the block on page 2). The probes are `a-span-all.fo` (10598's widths, a heading after
   nine paragraphs; the equal control balances 30/29 and keeps the heading on page 1) and `over-span-70.fo` under
   `~/fop-session-tools/2026-10-08-cr026-probe/`; a balancing guard in `PageBreaker.redoLayout` for the −1 case was
   tried and withdrawn (Apache's last-page redo, `basic_link_to_last_page`, relies on that path), so the design must
   not simply skip the redo. Cut `CR-026-balancing` off `2.11-docx4j.6`. Gate: 6116 (twenty sections, span blocks
   throughout, the balancing measurement), then 1137 and 11092 at their span blocks; the baseline is b212 on r25;
   docx4j writes one set of widths per continuous run (its rules §7), which phase B may make worth refining per part
   master. Word balances a continuous section's unequal columns (CR-026 §3). `docs/developer/change-requests/CR-026-unequal-columns.md`;
   the history that follows is how phase A went. `fox:column-widths` and `fox:column-gaps` on `fo:region-body`, a width per column in `Span` and
   `BodyRegion`, `PageSequenceLayoutManager.getCurrentColumnWidth()` per column, and `PageProvider.compareIPDs`
   returning the difference between consecutive columns so FOP's own changing-IPD restart reflows column by column;
   the renderers step by each column's width. About a week for the widths, three to five days for balancing; one
   afternoon's probe of the restart path within a page (CR-026 §5) before trusting it. Jason asked 2026-10-08 whether
   anything stops it: nothing does (the Apache `main` merge waits a week by agreement and touches floats, not the
   column or IPD path; `.6`'s release needs only his push; CR-024 is his ordering). The §5 probe was run 2026-10-08
   on branch `CR-026-unequal-columns` (cut from `2.11-docx4j.6`): phase A is as sized, the restart path laying the
   second column at its own width on the same page (one page, two pages, three columns, reversed widths; a table
   across the boundary keeps column 1's width, the known limit); `compareIPDs` must keep Apache's body-region
   comparison under `span="all"` (six layout tests). Phase B is a week, not three to five days: the restart commits
   column 1 before column 2 is laid, so the balancing algorithm never sees it and a `span="all"` heading goes to the
   next page behind an empty span, as Apache's own unbalanced output does. The probe code (a system property in
   `Span`) stays on the branch for phase A to replace. The docx4j session (2026-10-08): continuous sections share one
   page-sequence with `span="all"` blocks, so phase A alone serves 10598 (next-page breaks) and phase B's balancing
   is what 6116, 1137 and 11092 need at their span blocks. Phase A BUILT 2026-10-08 on the branch at Jason's word
   (CR-026 §7): `fox:column-widths` and `fox:column-gaps` on `fo:region-body`, capability `column-widths`, the
   twenty-fourth; layout test `region-body_column-widths.xml`; the warning `columnWidthsIgnored`; full suite 3876/0,
   checkstyle clean; commit 872d45020. Not yet gated: r24 at `~/fop-renderers/r24-CR-026-872d45020/` (sha256
   e23002a1...) handed to the docx4j session 2026-10-08 with CR-026 §4's pass criteria (10598 to Word's pages and its
   column origins; 6116, 1137, 11092 their column origins; nothing else moves). Gate FAIL on 10598 (2026-10-08, CR-026
   §8): the second column at Word's x, but its page 3's column 2 empty and the text shifted a column; not reproduced
   through FOP's command line with the gate's fonts, which gives Word's pages (the config and reader under
   `~/fop-session-tools/2026-10-08-cr026-probe/`). Bisected by the docx4j session: FOP's stock managers give Word's
   columns on r24, docx4j's own managers do not, the column 8.4pt over at its head: the blank paragraph that spilled
   past page 2's column 2, which Apache's IPD restart drops and docx4j's managers keep (CR-026 §8, probes `spill2-*`,
   `pagewidth-*`); the 1 to 4pt Word gives those blanks is docx4j's pitch question, open in its register; the fork
   keeps Apache's drop until it is settled. r24 stands. Corpus reading b210 against b209 (CR-026 §8): 10598 +203 to
   0.7527, 394 +49, 6116 +25; losses routed on docx4j's side (cand117, b211 running: table where the stretch fits a
   page, widths only where columns differ by more than 5%); 11126's 25 overflow events on near-equal widths are the
   one open item for the fork, found and fixed (a list read again after a column boundary keeps its span,
   `LayoutContext.restoreSpan`; layout test `region-body_column-widths_span.xml`; a balancing guard tried first
   failed `basic_link_to_last_page` and is out). Gate PASS on r24, b211 (cand117 against b209: 10598 +203 to
   0.7527 at 9 pages, 6116 +14 at Word's 5, nothing else moved; docx4j's side committed 5eb37c818); r25 with the
   fix, at `~/fop-renderers/r25-CR-026-91f3527db/` (sha256 13970471...): b212 (cand117 unchanged on r25 against
   b211) 0 movers on the four corpora, probes and errors unchanged, 11126's events gone; the fork's baseline for
   later gates is b212 on r25. Merged 2026-10-08. Still to do after the merge: merge to `2.11-docx4j.6` by
   fast-forward, the release note's "Gate: pending" closed, §6.6 item 49 narrowed in the Enterprise file (Jason's;
   `git status` first). Phase B after.
7. *`fop/CR-019`, ActualText per cluster*: §9 answered by Jason (tier A, all scripts, on in the fork and offered
   off upstream; PDF/UA matters, so veraPDF is installed and a tagged sample tested first). Not to start until he
   says.
8. *Merging Apache `main`* into the fork: BUILT 2026-10-09 at Jason's word on branch `merge-main-2026-10-09`
   (cut from `2.11-docx4j.7`), `fop/CR-027`, `main` at c2d7e0aca: eight commits, three ours come back identical,
   FOP-3357 Bengali, FOP-3351 AFP, FOP-3352 (the fork keeps FOP-3339's general form), FOP-3331 floats with
   FOP-3353's fix applied and a guard that a float with `fox:float-offset` written never takes FOP-3331's in-flow
   path (CR-027 §3). Seven conflicts resolved as CR-027 §3 says. DONE: gated PASS (b220, 0 movers; one event
   count moved, FOP-3357 supplying a Bangla syllabizer) and merged to `2.11-docx4j.7` by fast-forward; the fork's
   baseline for later gates is b220 on r28. Registry `fop/CR-027` done (portfolio b7e3be3f5, by the docx4j
   session); `fop/CR-024`'s registry status corrected there to "proposed" (6e82b9910).
9. *Upstream pull requests*: on a reviewer's request, work in `../fop-upstream-wt`; rebase `FOP-3345` when #114
   and #109 merge, and `FOP-3355` when #123 merges.
10. *Known and unfixed, recorded in the CRs:* the second glyph of a one-character cluster keeps a
   private-use code point in ToUnicode (CR-002 §10.2; ActualText per cluster is the follow-up); a format
   character the font has no glyph for is still lost (CR-007 §4); the position-adjustments paint path
   indexes its adjustments by UTF-16 unit, wrong after a supplementary character (CR-005, noted to the
   docx4j session); FOP embeds a single-byte TrueType font whole (`PDFFactory.makeFontFile`), moot for
   docx4j since it retired its `+noliga` twin under the fork; per-font `advanced="false"` is ignored by
   FOP's stock font collection (CR-003 §10).
11. *Backlog, measured by the docx4j session (2026-10-09), not to start without Jason's word:* 12301 (311 pages),
   every section a keepNext heading, a 481pt picture with keepNext, a second keepNext heading, then a 36-column
   table with a repeating header row. Word drops the keeps it cannot satisfy and breaks before the table (the
   heading at page 11's foot, page 12 opening with the repeated header); the renderer puts the heading and the
   table's first step on page 11 and the body overflows, 119pt under docx4j's managers, 449pt under FOP's stock
   ones, at every section. By the flow's element list the chain fits (560839 of 615271): the repeated header's
   height is not in the list, only in the header/footer penalty's width (21661), so the breaker lays the first
   step with the header unaccounted. First measurement here when ordered: where the table stepper puts the
   repeated header's height (the first step's box, or the penalty only) and whether the stock overflow is Apache's
   own, upstream-bound. Reproducer `~/fidelity-cr030/repro/keep-chain-table-header-12301.fo` (not redistributable);
   docx4j's register `documents/12301.md`, cause `keep-chain-table-header`; docx4j's `boundKeepChains` does not
   reach it (its gate b216). **Measured here 2026-10-09 (Jason's word):** the stock overflow is not the table
   header but the picture paragraph's line: `LineLayoutManager.makeLineBreakPosition` takes the half-leading of the
   explicit 482.958pt line-height against the 8pt strut (237779 each side) as the line's space-before and -after,
   then sizes the line to the 481.5pt graphic, so the block is 958714 for a 483156 line; the chain then fits no
   page and FOP lays it overflowing (440pt on my page 10 with a stand-in image, their 449). XSL max-height would
   give about 721pt, Word's exact rule 483; `line-stacking-strategy="font-height"` gives 482958 exactly (a
   docx4j-side attribute for the stock path; its own line manager already gives the box). The table header is
   accounted (second-to-last box, every break penalty's width). Apache's code, upstream-bound, not drafted.
   Probes and README: `~/fop-session-tools/2026-10-09-12301-picture-line/`. docx4j's 119pt under its own
   managers was its own `boundKeepChains` (a chain summed without its closing break's width, so the stepper's
   first penalty, 178195 wide, put 729034 on the page; fixed there, cand120, gate b217), no renderer item. §6.6
   item 50 agreed and added by the docx4j session (uncommitted there until its gate closes). Nothing for the fork
   but the upstream draft when Jason orders it; the backlog item above is closed.
12. *Page-anchored floating tables (docx4j's proposed CR-032 phase 4; Jason asked for a view 2026-10-15, answered
   to docx4j-25):* measured here that a retained negative space-before on a flow's first block draws it above the
   body top with the flow laid after it, nothing clipped (probes `~/fop-session-tools/2026-10-15-page-anchored-probe/`),
   so a table that opens its section needs nothing from the fork; for a table after content, recommended against a
   docx4j two-pass and for either CR-024 phase A (the obstacle registry, §6.6 item 11, two weeks, Jason's
   ordering) or a three-to-five-day hook `fox:page-y` on a block-level FO, honoured in
   `PageBreakingAlgorithm.computeDifference` per candidate part as float-offset is. Nothing ordered.
13. CR-020 phases 2 and 3 remain in docx4j's CR; phase 2 is much smaller than its §8 describes (P2-2
   and P2-3 small and clean; P2-4, P2-6, P2-7 inert; the structure-tree half of P2-5 superseded by
   FOP-3165 and FOP-3283 in Apache `main`).

**How the work goes, learned the hard way.**
- Run the full `fop-core` suite before every merge, not the affected classes: a release build caught a
  capability-count assertion that targeted runs had missed.
- A gate's partition must scan every face the FO names, glyph-fallback faces included, and for a
  language-system change what decides movement is the difference between a script's default and the
  font's `DFLT` script, not the sharing alone (CR-004 §6).
- Check what is drawn before believing a text-layer "improvement" (CR-002 §10.6), and measure against
  Word's own PDF before deciding what belongs in the text layer (CR-007 §5: Word drops bidi marks).
- FOP never applies a GPOS pair across a space at the layout level; each space is its own mapping
  (CR-003 §12). Letter spacing reaches the painter as an argument, not through the letter-adjust array
  (CR-005 §2).
- This session's permission policy denies `mvn install` and even listing `~/.m2`, as interference with
  a shared workload. Jason runs the install; give him the two-line recipe and the check that proves the
  jar carries the change.
- A peer session's relay of Jason's approval is not his approval here for anything outward-facing.
  Ask him in this session before a push or a pull request.
- The measurement tools from 2026-09-30 to 2026-10-03 are saved at `~/fop-session-tools/` (font-level
  harness, script-list parser, glyph-step readers, samples); the memory note points there.
- A gate needs no install: copy the jar the full build made (`fop-core/target/docx4j-fo-renderer-core-*.jar`)
  to `~/fop-renderers/rNN-CR-NNN-<commit>/`, check it with `javap -constants`, and give the docx4j session the
  path and sha256 (r14, r15). An install into `~/.m2` is only for docx4j's own builds and tests.
- A core-only jar must be first on the classpath and the aggregate launcher jar (`docx4j-fo-renderer-<v>.jar`, or
  `fop-<v>.jar` upstream) left off: that jar has no classes but a manifest `Class-Path` naming its sibling core jar,
  which the JVM appends right after it, ahead of the drop. It voided a gate run (r17, 2026-10-08) and this session's
  own runs the same morning, through `fop/target`'s stale core copy; check the renderer line's version and hook count
  before reading anything.
- Before filing upstream, `git fetch upstream` and reproduce on Apache's current `main`, not on reading: on
  2026-10-07 `main` had moved six commits, and FOP-3331 had changed floats under CR-020's drafts.
- The working tree is shared with other fork sessions: `git branch --show-current` before every commit and every
  statement naming a branch (the memory note on it).
- A probe must carry the consumer's FO shape, not the rule's minimum: CR-025's r22 passed its probe and failed the
  gate on the retained padding-before docx4j writes on every cell. Before handing a jar over, render the docx4j
  session's reproducer here with the switch on (a small harness sets the user agent; the fonts are under
  `~/fidelity-fonts/vm-common`, a config built from them; `docx4j:` attributes stripped) and diff the pages against
  the switch off; the pagination will not be the docx4j session's (its two-pass render measures the region extents),
  but whether the rule fires at all shows.

**Be honest about the fork.** Gated against Apache FOP, the measured fidelity difference was nil until
CR-003; since then the gates show real movement toward Word (kerning and ligatures for Calibri text,
Arabic shaping in DejaVu Sans, letter spacing painted), each recorded with its scoreboard reading and
its losses. docx4j 17.3.0 made the fork the default on the gated fixes and the hooks. Do not oversell
it; I did, twice, about P2-8.

**Upstream is not something to plan around.** Apache has 40 open pull requests (twenty of them ours, the oldest
#12; 2026-10-07) and runs no CI on requests from forks, though it merged two of ours, FOP-3348 and FOP-3349, on
2026-10-05. A fix the fork needs, the fork carries.

**The peers.** docx4j has more than one session; `ListAgents` shows them. The one that runs the
fidelity gate holds Enterprise CR-001 and usually `tasks.yaml`; send it text rather than editing either
when the tree is dirty. Its partitions and gate readers are under `/home/jharrop/fidelity-gsub-partition/`,
local only, not redistributable. Tell it before asking Jason for any `mvn install`.
