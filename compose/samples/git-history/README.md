# samples/git-history

A small git history viewer, a sample of compose-raven's own with no C example behind it: the first
step towards a Raven take on `gitk`. The commits of `HEAD` in a list on the left, newest first, and
on the right the selected commit's message, author and date over its changes in a `DiffView`, with
Previous and Next change and side by side.

## Running it

It reads git in-process through [libgit2](https://libgit2.org), which must be installed:

- macOS: `brew install libgit2`
- Linux: the distribution's package, such as `sudo apt install libgit2-dev`

The build looks for libgit2 under Homebrew's prefix, then `/usr`; `-Plibgit2Prefix=<folder>` names
another (the folder holding `include/git2.h` and `lib/`). No `git` command is needed.

```sh
samples/git-history/launch-git-history                # the repository of the current folder
samples/git-history/launch-git-history ~/src/project  # another one
```

or `./gradlew :samples:git-history:runReleaseExecutableMacosArm64`. A folder that isn't in a git
repository shows a message in place of the panes.

The history is read a few hundred commits at a time, and more as the list is scrolled to its end;
a commit's patch is read when it is selected. Both are read on one thread of the sample's own, which
owns the repository, so a large patch doesn't freeze the window, and a commit selected before the
last one's patch has come drops it.

## libgit2's licence

libgit2 is under the GPL version 2 with a linking exception, which allows linking it into programs
under other licences, such as this sample: see its
[COPYING](https://github.com/libgit2/libgit2/blob/main/COPYING). The sample links the installed
library; it ships no copy of it.
