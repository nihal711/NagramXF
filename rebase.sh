#!/usr/bin/env bash
# Rebases the patch branch (the current checkout) onto a newer upstream commit.
#
# Environment:
#   UPSTREAM_REPO     owner/name of the upstream repository
#   UPSTREAM_BRANCH   upstream branch to follow
#   TARGET_SHA        upstream commit to build on (optional, defaults to the branch tip)
#   PATCH_AUTHOR      author email every patch commit must carry
#
# Outputs (written to $GITHUB_OUTPUT): upstream_sha, head_sha, tree, rebased, patches, conflict
# Exit codes: 0 ok, 3 rebase conflict (file list in $CONFLICT_FILE), anything else is a failure.
set -euo pipefail

: "${UPSTREAM_REPO:?}" "${UPSTREAM_BRANCH:?}" "${PATCH_AUTHOR:?}"
MAX_PATCHES=40
CONFLICT_FILE=${CONFLICT_FILE:-/tmp/rebase-conflicts.txt}
out() { echo "$1=$2" >> "${GITHUB_OUTPUT:-/dev/stdout}"; }

git remote remove upstream 2>/dev/null || true
git remote add upstream "${UPSTREAM_URL:-https://github.com/$UPSTREAM_REPO.git}"
git fetch --quiet --no-tags upstream "+refs/heads/$UPSTREAM_BRANCH:refs/remotes/upstream/$UPSTREAM_BRANCH"
tip=$(git rev-parse "upstream/$UPSTREAM_BRANCH")

target=${TARGET_SHA:-}
if [ -z "$target" ]; then
  echo "No verified upstream commit given, using the branch tip."
  target=$tip
elif ! git cat-file -e "$target^{commit}" 2>/dev/null || ! git merge-base --is-ancestor "$target" "$tip"; then
  echo "::warning::Upstream commit $target is not part of $UPSTREAM_BRANCH any more, using the branch tip."
  target=$tip
fi

base=$(git merge-base HEAD "$tip")
patches=$(git rev-list --count "$base..HEAD")
if [ "$patches" -lt 1 ] || [ "$patches" -gt "$MAX_PATCHES" ]; then
  echo "::error::Expected 1 to $MAX_PATCHES patch commits on top of upstream, found $patches. Upstream history may have been rewritten."
  exit 1
fi
foreign=$(git log --format='%h %ae' "$base..HEAD" | grep -v -F " $PATCH_AUTHOR" || true)
if [ -n "$foreign" ]; then
  echo "::error::Commits that are not ours sit between upstream and the patch branch. Upstream history may have been rewritten:"
  echo "$foreign"
  exit 1
fi

rebased=false
if git merge-base --is-ancestor "$target" "$base"; then
  echo "Patch branch already sits on $(git rev-parse --short "$base"); nothing to rebase."
  target=$base
else
  echo "Rebasing $patches commits from $(git rev-parse --short "$base") onto $(git rev-parse --short "$target")."
  if ! git -c user.name="github-actions[bot]" \
          -c user.email="41898282+github-actions[bot]@users.noreply.github.com" \
          rebase --onto "$target" "$base"; then
    git diff --name-only --diff-filter=U > "$CONFLICT_FILE" || true
    git rebase --abort || true
    echo "::error::Rebase stopped on a conflict:"
    cat "$CONFLICT_FILE"
    out conflict true
    exit 3
  fi
  rebased=true
fi

out upstream_sha "$target"
out head_sha "$(git rev-parse HEAD)"
out tree "$(git rev-parse 'HEAD^{tree}')"
out rebased "$rebased"
out patches "$patches"
out conflict false
