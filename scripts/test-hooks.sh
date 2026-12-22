#!/bin/sh
# Run from the repository root after both installs. Only synthetic data enters Git.
set -eu
root=$PWD
fixture=$(mktemp -d)
trap 'rm -rf "$fixture"' EXIT
unset GIT_DIR GIT_WORK_TREE GIT_INDEX_FILE GIT_COMMON_DIR HUSKY
export GIT_CONFIG_GLOBAL=/dev/null GIT_CONFIG_NOSYSTEM=1 XDG_CONFIG_HOME="$fixture"
cd "$fixture"
git init -q -b main
git config user.name Fixture
git config user.email fixture@example.invalid
mkdir .husky frontend
cp "$root"/.husky/pre-commit "$root"/.husky/commit-msg "$root"/.husky/pre-push .husky/
cp "$root"/package.json "$root"/commitlint.config.mjs "$root"/lint-staged.config.mjs .
ln -s "$root/node_modules" node_modules
printf 'baseline\n' > unrelated.txt
git add unrelated.txt
git commit -qm 'test(repo): seed fixture'
npm run prepare
test "$(git config --get core.hooksPath)" = .husky/_
git switch -qc docs/example

expect_failure() {
  reason=$1
  shift
  if "$@" > result.log 2>&1 || ! grep -Fq "$reason" result.log; then
    cat result.log >&2
    echo "Expected failure containing $reason" >&2
    exit 1
  fi
}

# Feed Git's ref update format to the installed hook without contacting a remote.
new_branch() {
  printf 'refs/heads/example %s refs/heads/example %040d\n' "$(git rev-parse HEAD)" 0 |
    .husky/_/pre-push origin unused
}

printf 'notes\n' > frontend/README.md
git add frontend/README.md
expect_failure scope-empty git commit -qm 'docs: omit scope'
expect_failure type-enum git commit -qm 'temp(repo): try a change'
test "$(git rev-parse HEAD)" = "$(git rev-parse main)"
git commit -qm 'docs(repo): add notes'
new_branch
echo 'PASS message validation and docs-only commit and push checks with root tools alone'

# A stand-in checks routing and arguments only. Run real Spotless separately.
base=$(git rev-parse HEAD)
mkdir backend
cat > backend/mvnw <<'WRAPPER'
#!/bin/sh
test "$*" = spotless:check && echo checked >> ../calls
WRAPPER
chmod +x backend/mvnw
git add backend/mvnw
git commit -qm 'test(backend): add fixture wrapper'
tip=$(git rev-parse HEAD)
{
  printf 'HEAD %s refs/heads/example %s\n' "$tip" "$base"
  printf 'HEAD %s refs/heads/second %s\n' "$tip" "$base"
  printf '(delete) %040d refs/heads/old %s\n' 0 "$base"
} | .husky/_/pre-push origin unused
test "$(cat calls)" = checked
echo 'PASS two backend updates and a deletion requested only one Spotless check'

cp "$root"/frontend/package.json "$root"/frontend/eslint.config.mjs "$root"/frontend/.prettierrc frontend/
ln -s "$root/frontend/node_modules" frontend/node_modules
mkdir frontend/src
file='frontend/src/test example.tsx'
printf 'export const value = 1;\n' > "$file"
git add "$file"
staged=$(git rev-parse ":$file")
printf 'export const extra: any = 2;\n' >> "$file"
printf 'local change\n' >> unrelated.txt
working=$(git hash-object "$file")
unrelated=$(git hash-object unrelated.txt)
git commit -qm 'test(ui): add example'
test "$(git rev-parse "HEAD:$file")" = "$staged"
test "$(git hash-object "$file")" = "$working"
test "$(git hash-object unrelated.txt)" = "$unrelated"
git diff --cached --quiet
echo 'PASS only staged content committed, unstaged and unrelated edits preserved'

git add "$file"
before=$(git rev-parse HEAD)
printf '// still editing\n' >> "$file"
edited=$(git hash-object "$file")
expect_failure 'pre-commit script failed' git commit -qm 'test(ui): reject explicit any'
test "$(git rev-parse HEAD)" = "$before"
test "$(git rev-parse ":$file")" = "$working"
test "$(git hash-object "$file")" = "$edited"
test "$(git hash-object unrelated.txt)" = "$unrelated"
echo 'PASS ESLint blocked commit and preserved index and worktree'

# Seed a bad outgoing commit to exercise the independent full lint check.
git commit -q --no-verify -m 'test(ui): seed broken push'
expect_failure '@typescript-eslint/no-explicit-any' new_branch
echo 'PASS pre-push rejected broken frontend without publishing'
