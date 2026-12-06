# NagramXF automatic builds

This branch holds only the automation for this fork. The code lives on other branches.

- `hq-video-messages`: a short series of patches for higher quality video messages, kept on
  top of upstream's `canary` branch.
- `.github/workflows/rebase-build.yml`: rebases those patches onto the newest upstream commit
  that passed upstream's own build, builds one arm64 APK and publishes it as a release tagged
  `auto-<upstream commit>-<source tree>`.
- `rebase.sh`: the rebase step, runnable on its own for testing.

The released APK is signed with a throwaway key generated during the run. It is meant to be
re-signed before use.

When a rebase hits a conflict or the build fails, nothing is published and an issue titled
"Automatic build needs attention" is opened here. Fix the branch, push it, and run the
workflow again from the Actions tab.
