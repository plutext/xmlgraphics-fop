# Releasing `docx4j-fo-renderer` to Maven Central

The mechanism is deliberately the same as docx4j's: `nexus-staging-maven-plugin`
against the OSSRH Staging API, the `ossrh` server id in `~/.m2/settings.xml`, and a
`release` profile carrying the sources, javadoc and signing plugins. Matching docx4j
means a first release from here fails or succeeds the way docx4j's releases already
do, rather than introducing a second mechanism to debug at the same time.

docx4j's pom carries a TODO to migrate to the Central Publisher Portal plugin. That
migration is one task across both repositories; do not start it here alone.

## The version is written in one place

The root pom's version is `${revision}`, set by a property of that name, and every module takes
it through `<parent><version>${revision}</version>` while declaring no version of its own. So a
release changes one line. Sibling dependencies use `${project.version}` and need no attention.
This is docx4j's arrangement; compare `../docx4j/docx4j-core/pom.xml`.

**It only works because of `flatten-maven-plugin`.** Maven publishes the original pom, not the
effective one, so without flattening a consumer would receive a literal `${revision}` it cannot
resolve, and could not resolve the parent either to discover what it means. The plugin writes a
`.flattened-pom.xml` with the parent element removed, inherited values inlined and the version
resolved to a literal, and that is what installs and deploys. Verify after any change to it:

    grep -c revision .flattened-pom.xml */.flattened-pom.xml    # every count must be 0

Two deliberate differences from docx4j. Its `flattenDependencyMode` is `all`, which it needs
because its parent declares dependencies for every module; ours is left at the default, because
this parent declares no dependencies and no dependency management and every module dependency
carries an explicit version. Copying `all` would hoist every transitive into a direct dependency
and stop consumers pruning subtrees they exclude. And `updatePomFile` is set here, which docx4j
leaves off: without it the plugin skips pom-packaged projects, so the parent would publish
carrying the raw property. Nothing consumes the parent, since the children come out
self-contained, but a permanently broken artifact on Central is worth one line to avoid.

Do not hand-edit a version. Changing only the root, as happened on 2026-09-25, used to leave the
modules pointing at a parent version that no longer existed in the reactor: they then resolved
the parent from the local repository instead, silently losing the release profile, so no sources,
javadoc or signatures were produced and the build still reported success. The single property
removes that failure mode.

## What the pom now does

- **`<developers>`** — Central rejects a release without at least one.
- **`nexus-staging-maven-plugin`** in the root build, `extensions=true`, so it
  replaces the default deploy. Server `ossrh`, `autoReleaseAfterClose=true`.
- **No `distributionManagement` repository.** Deliberate: fork snapshots are never
  published, docx4j consumes them from the local repository. A `mvn deploy` on a
  `-SNAPSHOT` version therefore fails fast, which is what we want.
- **A `release` profile** adding sources, javadoc and PGP signatures.
- **A `release` profile in `fop/pom.xml`** attaching *empty* sources and javadoc
  jars. That module is a launcher with no Java sources: its manifest carries
  `Main-Class` and the classpath, and the jar holds nothing else. Apache's own `fop`
  artifact is the same shape and publishes with neither jar, but rather than rely on
  that surviving the Portal's stricter validation, both classifiers are present.

## Two environment details that will bite

1. **`JAVA_HOME` must be set.** It is not set in every shell here, and the javadoc
   plugin fails with "Unable to find javadoc command" when it is missing. The build
   otherwise succeeds, so this only appears under `-Prelease`.

        export JAVA_HOME=/usr/lib/jvm/java-21-openjdk

2. **Always `clean` first.** The module target directories accumulate jars under both
   coordinate sets, because the upstream-facing branches build as
   `org.apache.xmlgraphics:fop`. A release built without cleaning can pick up a jar
   from the other identity.

## The release

1. Phase 2 and the release decision are Jason's; see docx4j CR-020 §4 and §8.
2. Set the version by editing the `revision` property in the root pom, and the `<scm>` url and tag
   so they name the branch, and nothing else: `2.11-docx4j.N`, with no `-SNAPSHOT`. Commit and push;
   the release is built from the pushed branch, and CI should be green on that commit.
3. Dry run first, which builds and signs but publishes nothing:

        export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
        mvn -Prelease clean verify -Dgpg.passphrase=…

   `verify` is the phase signing binds to, so this is the first step that proves the
   key works. The release profile also skips SpotBugs, which the core module otherwise
   binds to that same phase; CI runs it on every push, so a release built from a
   committed tree has already been analysed. Check that each of the four modules
   produced a main, a sources and a javadoc jar, each with a `.asc` beside it.
4. Then publish:

        mvn -Prelease clean deploy -Dgpg.passphrase=…

   `autoReleaseAfterClose` means the staging repository closes and releases without a
   visit to the web interface. Drop that flag if you would rather inspect first.
5. Confirm the five artifacts appear on Central, each with sources, javadoc, `.asc`, `.md5` and
   `.sha1`, and that the core manifest's `Implementation-Version` is the release.
6. Only then tag the commit the deploy was built from: `git tag -a v2.11-docx4j.N <commit>`. See
   Tagging below; the `v` prefix avoids a collision with the branch name. Push the tag by name.
7. Tell the docx4j session so it can score the released artifact and move `docx4j-export-fo`
   off the snapshot. Then cut `2.11-docx4j.N+1` from the release commit (CLAUDE.md, Branches).

## Tagging

Release tags are the Maven version with a `v` prefix: **`v2.11-docx4j.1`**. Annotated, not
lightweight, with the artifact list and what the release contains; see that tag for the
shape.

**The prefix is not decoration.** The long-lived branch is named for a version, so a tag
named exactly `2.11-docx4j.2` would collide with the branch of that name, and git does not
silently prefer one: it refuses, with `error: refname ... is ambiguous`. Every later
command naming that ref breaks. The prefix keeps the two namespaces apart by construction.

**Never push with `--tags`.** This repository holds tags from the other forks, fetched
with their remotes, including Metanorma's own `v2.11.1` through `v2.11.5` release tags.
Pushing all tags would publish those to plutext's repository. Push the one tag by name:

    git push origin v2.11-docx4j.N

Tags here are unsigned. Signing one needs the key passphrase; the published artifacts are
signed regardless, which is what a consumer verifies.

**Tag after the deployment is confirmed, not before** (Jason, 2026-10-07). A tag made before the
deploy marks a commit that may not ship: `v2.11-docx4j.2` was placed at the version commit, a test
fix then followed, and the deploy went from the fix. Tagging once Central serves the artifacts
marks exactly the commit that was built, and a deploy that fails leaves no tag to move. The
version commit is the only commit at the release version, so there is nothing to reconstruct:
`git tag -a v2.11-docx4j.N <that commit>`. This replaces the earlier rule of tagging first,
written after `2.11-docx4j.1` was tagged a day late on 2026-09-26.

## Signing

Three secret keys are on this machine; only one is ultimately trusted:

    rsa4096/873D9B7B  Jason Harrop (gpg2) <jharrop@gmail.com>

`maven-gpg-plugin` uses gpg's default key unless told otherwise, so pass
`-Dgpg.keyname=873D9B7B` if the default is not that one. What Central serves is signed with another of them,
though: `.6`, `.7` and `.8` are all signed by `C641C2A9AFA87A3B` (rsa2048, 2011, `Jason Harrop
<jason@plutext.org>`), checked with `gpg --verify` against the published `.asc` on 2026-10-30. Keep to that key
unless Jason says otherwise; a consumer pinning the signer would notice a change. The `--pinentry-mode
loopback` argument is already configured, which is what lets `-Dgpg.passphrase=`
work without a prompt.

## Proven by the first release, 2.11-docx4j.1 on 2026-09-25

Everything in this document worked end to end. What had been unknown is now answered:

- **Signing works.** The loopback pinentry configuration lets `-Dgpg.passphrase=` sign
  without a prompt, across all five modules.
- **The namespace authorises these artifacts.** Nexus reported `Using staging profile
  ID "org.docx4j" (matched by Nexus)`, so authorisation is by namespace as expected and
  the new artifact names needed no separate registration.
- **The `ossrh` credentials work** against `ossrh-staging-api.central.sonatype.com`.
- **`autoReleaseAfterClose` closed and released without a visit to the web interface**,
  and the artifacts were resolvable from Central within minutes.
- **Flattening produced the right poms.** Verified against what Central serves, not
  just what was generated: every published pom carries a literal `2.11-docx4j.1`, no
  property reference and no parent element, and the parent is the 2422-byte flattened
  form rather than the original.

The staging repository was `org.docx4j--a01c8c30-1e51-4bf1-9cfd-f587bc11ce8a`. Note
that the URLs differ from pre-migration releases, which named `oss.sonatype.org` and
numbered staging repositories like `orgdocx4j-1095`.

## Proven by the second release, 2.11-docx4j.2 on 2026-10-02

- **The one-line version change works.** `revision` went to `2.11-docx4j.2` in one commit
  (ae4d4bc59) and every module followed; the published poms carry the literal, no property, no
  parent, as Central serves them.
- **The release built on another host from the pushed branch**, not from this working tree, so
  what shipped is exactly what the branch said. The full suite there failed once, on a test this
  session had not run after adding a capability; one commit fixed it (3a68b4c57) and the deploy
  went from that. Run the full `fop-core` suite before every merge.
- **Tagged before deploying this time**, as this document asked: Jason's annotated `v2.11-docx4j.2`
  at ae4d4bc59, the version commit, 09:43 local, deploy after. The test fix that followed changed no
  shipped class. The tag is local until pushed by name (`git push origin v2.11-docx4j.2`).
- **Verified from Central after publication**: five artifacts, each with sources, javadoc, `.asc`,
  `.md5`, `.sha1`; the core manifest's `Implementation-Version` is `2.11-docx4j.2`, so
  `Docx4jFop.version()` reports it.
- The next development version is `2.11-docx4j.3-SNAPSHOT`, set right after the release so a local
  `mvn install` cannot shadow the published `2.11-docx4j.2` in `~/.m2`.

## Proven by the third release, 2.11-docx4j.4 on 2026-10-04

- **The first release on Apache `main`'s base** (`fop/CR-009`). It still builds against the released
  `xmlgraphics-commons` 2.11 and Batik 1.19, where `main` pins snapshots. The two commits that needed
  the snapshot API (FOP-3311, FOP-3326) are left out.
- **Tagged before deploying**: `v2.11-docx4j.4`, annotated, on the version commit `75f9b0262`. That commit
  also carries the final release notes, the project url and the five artifact descriptions. The branch
  and the tag were pushed by name. CI was green on that commit on JDK 8, 11, 17, 21 and 25.
- **Verified from Central after publication**: the five artifacts, each with sources, javadoc, `.asc`,
  `.md5` and `.sha1` (the parent a pom only). The core manifest's `Implementation-Version` is
  `2.11-docx4j.4`, and the published core carries `fop/CR-010` (`processWordMapping` takes the letter
  space).
- The next development version is `2.11-docx4j.5-SNAPSHOT`, on branch `2.11-docx4j.5`, cut from the
  release commit and added to CI's branch list.

## Proven by the fourth release, 2.11-docx4j.5 on 2026-10-07

- **Released by Jason from the pushed branch** at the version commit `724e92d1c`, which changes the `revision`
  and the `<scm>` lines and nothing else; CI was green on it (run 37591001572). The release notes were still
  marked draft at that commit and were closed on the next branch, so a reader of the tag finds the draft
  wording; the content is the same.
- **Tagged after the deployment was confirmed**: `v2.11-docx4j.5`, annotated, created at `724e92d1c` once
  Central served the artifacts. Jason made that the rule the same day (Tagging above): the tag marks the
  commit that was built, and nothing is tagged that did not ship.
- **Verified from Central after publication**: the five artifacts, each with sources, javadoc, `.asc`, `.md5`
  and `.sha1` (the parent a pom only). The core manifest's `Implementation-Version` is `2.11-docx4j.5`; the
  published poms carry no property reference and no parent element; `Docx4jFop` in the published core names
  the four capabilities new in `.5` (`page-number-zero`, `measured-region-extents`, `side-float-edges`,
  `simulate-style-per-face`). Core jar sha256
  `dff5ffe1b3ef5425a20f6fe392729e9c69faa86c11c163e175a46b3cf11f2af3`.
- The next development version is `2.11-docx4j.6-SNAPSHOT`, on branch `2.11-docx4j.6`, cut from the
  release commit and added to CI's branch list.

## Proven by the fifth release, 2.11-docx4j.6 on 2026-10-09

- **Released by Jason from the pushed branch** at the version commit `76a413acf` (the `revision` and the `<scm>`
  lines, nothing else), CI green on it (run 37858658826). The branch had never been pushed before that day, so the
  fork session ran the CI steps locally first (`mvn -B package checkstyle:check spotbugs:check`, clean) beside the
  full `fop-core` suite on the last code commit; and the docx4j session read the release code before the release
  (b218 on r27, the last code commit's jar): one mover, its own.
- **Tagged after the deployment was confirmed**: `v2.11-docx4j.6`, annotated, at `76a413acf` once Central served
  the artifacts; pushed by name.
- **Verified from Central after publication**: the five artifacts, each with sources, javadoc, `.asc`, `.md5` and
  `.sha1` (the parent a pom only), every file answering 200; the core jar's sha1 as Central's `.sha1` states; the
  core manifest's `Implementation-Version` is `2.11-docx4j.6`; the published core pom carries no property
  reference and no parent element; `Docx4jFop` in the published core names the twenty-five capabilities, the six
  new in `.6` among them (`clear-after-side-float`, `float-offset`, `float-overflow-below`, `row-first-part-room`,
  `column-widths`, `column-balancing`). Core jar sha256
  `c0a8f9e48206e45da5175ba4b584d05c545163d115ba880bbdecacd2ab9e2900`.
- The release notes were still marked draft at the version commit, as for `.5`, and were closed on the next
  branch. The next development version is `2.11-docx4j.7-SNAPSHOT`, on branch `2.11-docx4j.7`, cut from the
  release commit and added to CI's branch list.

## Proven by the sixth release, 2.11-docx4j.7 on 2026-10-16

- **Released by Jason from the pushed branch** at the version commit `ecaa37c40` (the `revision` and the `<scm>`
  lines, nothing else), built on his host with JDK 17 (the published classes differ byte for byte from the fork
  session's JDK 21 build of the same source, class target 8 in both, so the docx4j session's read of the published
  jar is the measure). CI's command had been run locally on the last code commit (`mvn -B package checkstyle:check
  spotbugs:check`, 3927/0, clean) and the docx4j session had gated that commit's jar (b273 on r46, 0 movers).
- **The version commit was made three times.** The branch was first pushed at a version commit on 2026-10-15; two
  fixes then came in from Jason's testing of the sample (m1's tables, then its bordered paragraph), and each time
  the version commit was taken off the tip (`git reset --mixed <fix base>`, the pom restored), the fix committed,
  and the version commit re-applied from its saved diff, so the tip stayed the version commit and nothing was
  committed after it. The pushed branch therefore had to be replaced: `git push --force-with-lease=<branch>:<old
  tip> origin <branch>`, Jason's choice between that and rebasing the fixes onto the pushed version commit, and
  his to run, since the session's permissions deny a force push. Nothing had been deployed or tagged from the old
  tip (checked: Central 404, no tag on origin, CI green on it).
- **Tagged after the deployment was confirmed**: `v2.11-docx4j.7`, annotated, at `ecaa37c40` once Central served
  the artifacts; pushed by name by Jason.
- **Verified from Central after publication**: the five artifacts, each with sources, javadoc, `.asc`, `.md5` and
  `.sha1` (the parent a pom only), every file answering 200; the core jar's sha1 as Central's `.sha1` states;
  Jason's signature good; the core manifest's `Implementation-Version` is `2.11-docx4j.7`; the published core pom
  carries no property reference; `SpaceResolver.borderAndPaddingBeforeBreak` (the last fix) present.
- The release note was closed on the next branch, as before. The next development version is
  `2.11-docx4j.8-SNAPSHOT`, on branch `2.11-docx4j.8`, cut from the release commit and added to CI's branch list.

## Proven by the seventh release, 2.11-docx4j.8 on 2026-10-30

- **Released by Jason from the pushed branch** at the version commit `b7f6ad8bf` (the `revision` and the `<scm>`
  lines, nothing else). The branch's 14 commits since `.7` were pushed first and CI was green on their tip
  `fbbdfe358` (run 41003253600), then on the version commit (run 41008116868). Built on this machine with
  `JAVA_HOME=/usr/lib/jvm/java-21-openjdk` (the manifest's `Build-Jdk` is 21.0.12).
- **Built with the gate's JDK, the published classes are the gated ones.** The published core's 2692 entries are
  byte for byte those of r49, the jar the fork session built from the merged tree and the docx4j session gated as
  b288; only `MANIFEST.MF` and the two `maven/` pom files differ. `.7`, built with JDK 17, differed from the
  session's JDK 21 build of the same source. So build a release with JDK 21, as the session's gate jars are built.
- **Tagged after the deployment was confirmed**: `v2.11-docx4j.8`, annotated, at `b7f6ad8bf`, made by the fork
  session once the files below were verified, pushed by name by Jason.
- **Verified from Central after publication**: 68 files, every one answering 200 (the parent pom; for each of
  the four modules its pom, jar, sources and javadoc; each with `.asc`, `.md5` and `.sha1`); every md5 and sha1 as
  stated; every signature good, by `C641C2A9AFA87A3B` as for `.6` and `.7` (see Signing); the core manifest's
  `Implementation-Version` is `2.11-docx4j.8`; no published pom carries `${revision}` or a parent;
  `Docx4jFop.version()` is `2.11-docx4j.8` and `capabilities()` names 27, `svg-embedded-resources-only` new.
  Core jar sha256 `1292e53155effe1a3383907154acfd887a89ed26d69b8a0fd6bb0b5b53eaddb3`.
- The release note was closed on the next branch, as before. The next development version is
  `2.11-docx4j.9-SNAPSHOT`, on branch `2.11-docx4j.9`, cut from the release commit and added to CI's branch list.

## Proven by the eighth release, 2.12-docx4j.1 on 2026-11-07

- **The first release on Apache FOP 2.12's base** (`fop/CR-030`), released by Jason from the pushed branch at the
  version commit `c69e89ffb` (the `revision` and the `<scm>` lines, nothing else). The branch's commits since the last
  push were pushed first and CI was green on their tip `dd756f0d2` (run 41997950698), then on the version commit (run
  42315395137). The manifest's `Build-Jdk` is 21.0.13.
- **The release build was run unsigned before the version commit was pushed**: `mvn -B -Prelease clean verify
  -DskipTests -Dgpg.skip=true` on JDK 21, by the fork session. Javadoc and the sources jars are built under `-Prelease`
  only, so CI does not reach them, and a failure after the push means replacing the pushed branch, as for `.7`. It needs
  no passphrase. Its core jar was r70's but for the manifest and the two `maven/` pom files.
- **The published classes are the gated ones again.** The published core's 2707 entries are byte for byte those of
  r70, the jar the docx4j session gated as b368 and b369; only `MANIFEST.MF` and the two `maven/` pom files differ. From
  the unsigned build at the version commit, on JDK 21.0.12.1, only `MANIFEST.MF` differs.
- **Tagged after the deployment was confirmed**: `v2.12-docx4j.1`, annotated, at `c69e89ffb`, made by the fork session
  once the files below were verified, pushed by name by Jason.
- **Verified from Central after publication**: 68 files, every one answering 200; every md5 and sha1 as stated; all 17
  signatures good, by `C641C2A9AFA87A3B` as for `.6`, `.7` and `.8` (see Signing); the core manifest's
  `Implementation-Version` is `2.12-docx4j.1`; no published pom carries `${revision}` or a parent;
  `Docx4jFop.version()` is `2.12-docx4j.1` and `capabilities()` names 34.
  Core jar sha256 `979ce48e537fadff134e43cd918a44ca1c8127678f1dff1ecec93201dff89726`.
- The release note was closed on the next branch, as before. The next development version is
  `2.12-docx4j.2-SNAPSHOT`, on branch `2.12-docx4j.2`, cut from the release commit and added to CI's branch list.

## Proven by the ninth release, 2.12-docx4j.2 on 2026-11-27

- **Released by Jason from the pushed branch** at the version commit `ad42bc3c9`. That commit holds only the `revision`
  and the `<scm>` lines: Jason took the `-SNAPSHOT` off, and the fork session set the `<scm>` url and tag. The commits
  since the last push (e888ec74f) went up with it, 17 in all, and CI was green on the version commit (run 45979019024).
- **The release build was run unsigned before the version commit was made**, as for `.1`: `mvn -B -Prelease clean
  verify -DskipTests -Dgpg.skip=true` on JDK 21. The build was green on the merged head b6da5119d and again at the
  release version. Its classes were r103's.
- **The published classes are the gated ones.** The published core's 2718 entries are byte for byte r103's, the jar
  docx4j-76 gated as b558; only `MANIFEST.MF` and the two `maven/` pom files differ. The same holds for util (20) and
  events (31). From the unsigned build at the release version, only `MANIFEST.MF` differs.
- **Verified from Central after publication**: 68 files, every one answering 200; every md5 and sha1 as stated; all 17
  signatures good, by `C641C2A9AFA87A3B`; the core manifest's `Implementation-Version` is `2.12-docx4j.2` (Build-Jdk
  21.0.13); no published pom carries `${revision}` or a parent; `Docx4jFop.version()` is `2.12-docx4j.2` and
  `capabilities()` names 41. Core jar sha256 `1da911cee89a5b232f21786533ae1faef0f2cc0483c581acc412af5cab4e8b13`.
- **The tag is lightweight.** Jason made `v2.12-docx4j.2` at `ad42bc3c9` and pushed it before the verification. It is
  not annotated, unlike `v2.12-docx4j.1`, and Jason kept it as it is ("v2.12-docx4j.2 can stay lightweight"). It marks
  the right commit, which is what Tagging asks.
- The release note was closed on the next branch, as before. The next development version is
  `2.12-docx4j.3-SNAPSHOT`, on branch `2.12-docx4j.3`, which Jason cut from the release commit. The fork session added
  the branch to CI's branch list.

## Proven by the tenth release, 2.12-docx4j.3 on 2026-12-06

- **The branch was pushed for the first time the same day**, its 77 commits since `ad42bc3c9` (CR-055 to CR-069) in
  one push at 1b5cabe79, on Jason's word. Locally they had only ever been tested on JDK 21; the build enforces the Java
  8 API there (`--release 8`, the `java-8-api` profile), but the tests on JDK 8, 11, 17 and 25 first ran in CI. CI was
  green on that tip (run 47619934101).
- **The release build was run unsigned before the version commit was made**, with the version given on the command
  line so nothing in the tree changed: `mvn -B -Prelease clean verify -DskipTests -Dgpg.skip=true
  -Drevision=2.12-docx4j.3` on JDK 21.0.12.1. Its classes were r111's.
- **Released by Jason from the pushed branch** at the version commit `1ebcdfac1`, made by the fork session on Jason's
  word once CI was green. It holds only the `revision` line: the `<scm>` lines had named `2.12-docx4j.3` since the
  branch was cut. CI was green on it (run 47620403136). Built on another host (`Built-By: ubuntu`, Build-Jdk 21.0.13).
- **The published classes are the gated ones.** The published core's 2722 entries are byte for byte r111's, the jar
  docx4j-76 gated as b610; only `MANIFEST.MF` and the two `maven/` pom files differ. The same holds for util (20) and
  events (31). From the unsigned build at the release version, only `MANIFEST.MF` differs (`Built-By` and `Build-Jdk`).
- **Verified from Central after publication**: 68 files, every one answering 200; every md5 and sha1 as stated; all 17
  signatures good, by `C641C2A9AFA87A3B`; the core manifest's `Implementation-Version` is `2.12-docx4j.3`; no published
  pom carries `${revision}` or a parent; `Docx4jFop.version()` is `2.12-docx4j.3` and `capabilities()` names 41. Core
  jar sha256 `675904946ab2aeb8c67996e485765857fbd9337041746ba6c63f2c00f9f19de0`; events `41fbc31e2bc4c368...`, util
  `ee2deaa7f196811f...`.
- **Tagged after the deployment was confirmed**: `v2.12-docx4j.3`, annotated, at `1ebcdfac1`, made by the fork session
  once the files were verified and pushed by name on Jason's word.
- **docx4j's read of the Central jars** passed the same day (b611 against b610, 0 movers, events equal), and docx4j
  17.3.8 takes this version (docx4j 5c5773b3c on `VERSION_17_3_8`).
- The release note was closed on the next branch, as before. The next development version is
  `2.12-docx4j.4-SNAPSHOT`, on branch `2.12-docx4j.4`, cut by the fork session from the release commit on Jason's word
  and added to CI's branch list.

## Proven by the eleventh release, 2.12-docx4j.4 on 2026-12-15

- **The release word came through docx4j-76** ("ok let's Release 2.12-docx4j.4 - tell the fork"). The push and the
  version commit were Jason's word in this session ("push", "go"), each after the local work was done.
- **The unsigned release build was run before the version commit** in docx4j-portfolio-9e's slot (09:46:20 to
  09:46:50): `mvn -B -Prelease clean verify -DskipTests -Dgpg.skip=true -Drevision=2.12-docx4j.4`, JDK 21.0.12.1. Its
  classes were r152's, and every `.flattened-pom.xml` had 0 `revision`.
- **The branch was pushed** at ec5002ee2, 236 commits since `661fbfeae` (CR-070 to CR-091, CR-094, CR-095), CI green
  on JDK 8 to 25 (run 49413652363); then the version commit `2935a3b75`, the `revision` alone (the `<scm>` lines had
  named `.4` since the cut), CI green (run 49415316920).
- **Released by Jason from the pushed branch** at `2935a3b75`, built on another host (`Built-By: ubuntu`, Build-Jdk
  21.0.13). Central was slow to serve it, and Jason cut `2.12-docx4j.5` from the version commit meanwhile, so
  work went on.
- **Verified from Central after publication:** 68 files, every one answering 200; every md5 and sha1 as stated; all 17
  signatures good, by `C641C2A9AFA87A3B`; no published pom carries `${revision}` or a parent; the core manifest's
  `Implementation-Version` is `2.12-docx4j.4`; `Docx4jFop.version()` is `2.12-docx4j.4` and `capabilities()` names 53.
  The core's 2842 entries are byte for byte r152's, the jar docx4j-76 gated as x812/x813, but `MANIFEST.MF` and the two
  `maven/` pom files; the same for events (42) and util (29). Core sha256 `5edb0aa0e4238986...`, events
  `d773ef33b5220e4e...`, util `55e33e8b37af4a18...`.
- **Tagged after the deployment was confirmed:** `v2.12-docx4j.4`, annotated, at `2935a3b75`, made by the fork session
  once the files were verified, and pushed by name on Jason's word ("push the tag").
- **docx4j's read of the Central jars** passed the same day (x818/x819 against x816/x817 on r153, every set unchanged,
  events equal), with docx4j's held `.4` edits committed at 1a8121e94 on `VERSION_17_3_9`.
- The release note was closed on the next branch, as before.

## Two things that look wrong and are not

**The published pom lists fewer dependencies than the module's own pom.** For the core
module it is 19 against 25. Five of the six are test-scoped, which a published pom has
no reason to carry. The sixth is `net.sf.saxon:saxon`, which is not a project dependency
at all: it sits inside a build plugin, supplying Saxon to the stylesheet code generation.
Apache's own published pom has it in exactly the same place. Nothing consumer-facing is
missing. Do not "fix" this.

**Never write the upstream part as `2.11.0`.** Maven normalises the trailing zero, so
`2.11-docx4j.1` and `2.11.0-docx4j.1` compare as exactly equal. Writing it the other way
would produce a version Maven considers identical to one already published, which cannot
be undone. Keep quoting `2.11` as Apache tagged it.

## The name

No Apache mark in the product name, and the README's modified-distribution notice
stays. CR-020 §2.2. Apache FOP is a trademark of the Apache Software Foundation, and
this is a modified distribution derived from it, not Apache FOP.
