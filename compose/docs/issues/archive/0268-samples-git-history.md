---
status: closed
---

# samples/git-history

A sample of compose-raven's own, with no C example behind it: a small git history viewer, the first
step towards a Raven take on `gitk`. A `HorizontalSplitter` holds the commits of a repository as a
list on the left, and on the right the diff of the commit selected, in a `DiffView`. It shows the
binding's widgets working together on real data, where the ports each show one widget. Start small:
the history of one branch and one commit's diff, nothing more.

**Depends on:** [Documents: DiffView](archive/0266-documents-diffview.md), for `DiffView` and
`DiffContent.Patch`.

## Scope of the first version

- **The repository**: the one given on the command line, else the current directory. Not a git
  repository: a message in the window instead of the panes. No `git` is needed on the machine.
- **Left pane**: the commits of `HEAD`, newest first (a revision walk): the short hash, the subject, the
  author and the date, one row each, in a `ListView` (or a `LazyColumn` of rows). The first commit
  is selected at the start.
- **Right pane**: the selected commit's changes as a patch (its parent's tree to its own), in
  `DiffView(DiffContent.Patch(...))`, every file under its names. Above it, the commit's full
  message, its author and date. Previous and Next change, and the unified or split mode, as the
  `diff-view` sample has them.
- **Git in-process, over libgit2**: a cinterop of the sample's own over libgit2's C API (no
  maintained Kotlin/Native binding exists: `kgit2/kgit2` is unpublished, unlicensed and on Kotlin
  1.7), as `samples/viewport-vulkan` has a cinterop of its own; compose-raven's library gains no
  dependency.
  - **Built from source** by a Gradle task of the sample, with CMake, before the cinterop runs, as
    `compose-raven-native` builds Raven: libgit2 at a pinned release tag, static, local-only
    (`BUILD_SHARED_LIBS=OFF`, `BUILD_TESTS=OFF`, `BUILD_CLI=OFF`, `USE_HTTPS=OFF`, `USE_SSH=OFF`), its
    bundled zlib, regex and HTTP parser: nothing to install. Check the option names and the latest
    release when building.
  - **A `libgit2.def`** over `git2.h`, with `compilerOpts`/`linkerOpts` per OS (`.osx`, `.linux`),
    the static library linked into the sample.
  - **The calls**, a dozen: `git_libgit2_init`/`_shutdown`, `git_repository_open_ext`, `git_revwalk_*`
    (push `HEAD`, sort by time), `git_commit_lookup` and its id, summary, message, author, time and
    parents, `git_commit_tree`, `git_diff_tree_to_tree`, `git_diff_to_buf(GIT_DIFF_FORMAT_PATCH)`,
    and the frees.
  - **Threading**: `git_libgit2_init` once; one background coroutine owns the repository, reads the
    log and the patches, and hands their Kotlin values to the UI thread.
  - **Licence**: GPLv2 with the linking exception, which allows linking it into compose-raven's
    sample; the sample's README says so and links libgit2's `COPYING`.
- **Large histories**: the list reads the first few hundred commits and more as it is scrolled to the
  end; a commit's patch is read when it is selected, and cancelled when another is selected first.

## Not in the first version

The commit graph and its branch lines, other branches and tags, a file tree per commit, searching
the history, comparing two chosen commits, and blame. Each can come as its own ticket once this one
is built.

## Deliverables

- [x] `samples/git-history` on macOS and Linux: the splitter, the commit list, the selected commit's message and diff. *(Built and run on macOS; Linux not tried.)*
- [x] ~~libgit2 built from source by the sample's Gradle~~ libgit2 installed (Homebrew on macOS, `libgit2-dev` on Linux), found by the sample's build, and its cinterop. *(Changed on 2026-11-28, with the user: link the installed library.)*
- [x] The repository read off the UI thread by one coroutine owning it: a large patch not freezing the window, a new selection dropping the previous read.
- [x] The message for a folder that isn't a git repository.
- [x] A headless test over a small repository the test creates in a temporary folder through libgit2 too (`git_repository_init`, the index, `git_commit_create`; no `git` command), a few commits, one touching two files: the list's rows, selecting a commit, the diff shown, more commits read at the end of the list.
- [x] The roadmap's sample table, and the sample's README with how to run it on a repository and libgit2's licence.

## Resolution

Built on 2026-11-28.

- **libgit2, installed, not built**: with the user, the sample links the libgit2 on the machine
  (Homebrew's 1.9.7 here) rather than building a pinned release from source. Its
  `build.gradle.kts` looks under `-Plibgit2Prefix`, then Homebrew's prefixes, then `/usr`, and fails
  with what to install when `git2.h` isn't there. Homebrew's dylib has an absolute install name, so
  no rpath is needed. `libgit2.def` covers `git2.h` and `git2/**`; compose-raven's library gains no
  dependency.
- **`Git.kt`**: `GitRepository` over libgit2.
  - `open` uses `git_repository_open_ext`, so a folder inside a repository finds it.
  - `nextCommits(count)` keeps one revision walk of HEAD, by time; an unborn HEAD is an empty
    history.
  - `patch(id)` diffs the first parent's tree to the commit's (from nothing for the first commit)
    and writes it with `git_diff_to_buf(GIT_DIFF_FORMAT_PATCH)`.
  - Each object is freed.
  - `Commit` carries the id, summary, message, author, email, time and offset; `date()` writes it
    in the author's time.
- **Threading**: `History` owns the repository on a single-threaded dispatcher of its own. The
  log, a page at a time (300), and each patch are read there with `withContext`. A patch's
  `LaunchedEffect` is keyed by the commit, so selecting another cancels it and its patch is dropped.
  `close` frees the repository on that thread, then ends it.
- **The window**:
  - the repository's folder and the count read so far ("300+ commits");
  - a `HorizontalSplitter`: a `LazyColumn` of rows (short id and summary, author and date), the
    first selected at the start, another page read as the last row comes into view;
  - beside it, the message, byline and id over the patch in a `DiffView`, with Previous and Next
    change, side by side, and "Change i of N";
  - a folder outside a repository shows a message instead of the panes.
- **`GitHistoryTest`** (4) makes its repository in a temporary folder through libgit2
  (`git_repository_init`, the index, `git_commit_create`): five commits, the third touching two
  files. It checks:
  - paging two at a time to the end, the first commit's patch, and the two-file commit's message
    and patch;
  - the window reading all five two at a time, the newest row and its message, a click on the
    third showing both files' changes with its byline, and Next change;
  - the message for a folder outside a repository;
  - dates in the author's time.
- **By hand**: run on Raven's own repository (1,153 commits), it opens and reads with nothing logged.
- **The sample's README** says how to install libgit2 and run it on a repository, and links
  libgit2's `COPYING` (GPLv2 with the linking exception). The compose README lists it, and the
  roadmap's table marks `git-history` built, as compose-raven's own.
- **Not tried**: Linux, and a patch large enough to test the window staying responsive (it is read
  off the UI thread, but no test measures it).
