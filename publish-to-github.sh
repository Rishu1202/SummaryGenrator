#!/usr/bin/env bash
# From-scratch publisher: initializes git, creates the GitHub repo if missing, and pushes.
#
# Quick usage (pass full URL):
#   ./publish-to-github.sh https://github.com/<owner>/<repo>.git
#
# Or use env vars:
#   GITHUB_OWNER=<owner> GITHUB_REPO=<repo> ./publish-to-github.sh
# Optional:
#   GITHUB_VISIBILITY=private|public   (default: private when creating)
#   GITHUB_ORG=<org>                   (create under an org via API when not using gh)
#   GITHUB_TOKEN=<personal_access_token>  (for API creation if gh not available)
#
# Notes:
# - If the remote repo doesn't exist, the script will try to create it:
#     1) Prefer GitHub CLI (`gh`), if installed and authenticated.
#     2) Fallback to GitHub REST API with GITHUB_TOKEN.
# - Branch is normalized to 'main'.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT_DIR"

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    return 1
  fi
}

if ! require_cmd git; then
  echo "Error: git is not installed or not in PATH." >&2
  exit 1
fi

INPUT="${1:-}"
OWNER="${GITHUB_OWNER:-}"
REPO_NAME="${GITHUB_REPO:-}"
VISIBILITY="${GITHUB_VISIBILITY:-private}"

# Determine repo URL
if [[ -n "$INPUT" && "$INPUT" =~ ^(git@|https?://)github\.com[:/].+\.git$ ]]; then
  REPO_URL="$INPUT"
  OWNER="$(echo "$REPO_URL" | sed -E 's#^(git@|https?://)github\.com[:/]|\.git$##g' | cut -d'/' -f1)"
  REPO_NAME="$(echo "$REPO_URL" | sed -E 's#^(git@|https?://)github\.com[:/]|\.git$##g' | cut -d'/' -f2)"
elif [[ -n "$OWNER" && -n "$REPO_NAME" ]]; then
  REPO_URL="https://github.com/${OWNER}/${REPO_NAME}.git"
else
  echo "Usage:"
  echo "  ./publish-to-github.sh https://github.com/<owner>/<repo>.git"
  echo "  OR set GITHUB_OWNER and GITHUB_REPO env vars."
  exit 1
fi

echo "Owner: ${OWNER}"
echo "Repo:  ${REPO_NAME}"
echo "URL:   ${REPO_URL}"
echo "Visibility (for creation): ${VISIBILITY}"

# Optional local git identity setup via env
if [[ -n "${GIT_USER_NAME:-}" ]]; then
  git config user.name "${GIT_USER_NAME}"
fi
if [[ -n "${GIT_USER_EMAIL:-}" ]]; then
  git config user.email "${GIT_USER_EMAIL}"
fi

# Init repo if needed
if [[ ! -d ".git" ]]; then
  echo "Initializing new git repository..."
  git init
fi

# Ensure default branch = main
current_branch="$(git rev-parse --abbrev-ref HEAD 2>/dev/null || echo "")"
if [[ -z "$current_branch" || "$current_branch" == "HEAD" ]]; then
  echo "Checking out main..."
  git checkout -B main
elif [[ "$current_branch" != "main" ]]; then
  echo "Renaming branch $current_branch -> main..."
  git branch -M main
fi

# Stage and commit everything if needed
echo "Staging all files..."
git add -A
if ! git diff --cached --quiet; then
  if git rev-parse --verify HEAD >/dev/null 2>&1; then
    msg="Update project"
  else
    msg="Initial import"
  fi
  echo "Committing: ${msg}"
  git commit -m "${msg}"
else
  echo "No changes to commit."
fi

# Set or update origin
if git remote get-url origin >/dev/null 2>&1; then
  git remote set-url origin "${REPO_URL}"
else
  git remote add origin "${REPO_URL}"
fi

# Check if remote repo exists; create if not
remote_exists() {
  # Try gh first if available
  if require_cmd gh; then
    if gh repo view "${OWNER}/${REPO_NAME}" >/dev/null 2>&1; then
      return 0
    else
      return 1
    fi
  fi
  # Fallback: API HEAD
  if [[ -n "${GITHUB_TOKEN:-}" ]]; then
    code="$(curl -s -o /dev/null -w "%{http_code}" \
      -H "Authorization: Bearer ${GITHUB_TOKEN}" \
      -H "Accept: application/vnd.github+json" \
      "https://api.github.com/repos/${OWNER}/${REPO_NAME}")"
    [[ "$code" == "200" ]] && return 0 || return 1
  fi
  # Last resort: unauthenticated HEAD (limited)
  code="$(curl -s -o /dev/null -w "%{http_code}" "https://api.github.com/repos/${OWNER}/${REPO_NAME}")"
  [[ "$code" == "200" ]]
}

create_repo() {
  echo "Attempting to create repository ${OWNER}/${REPO_NAME} ..."
  if require_cmd gh; then
    # gh will use your logged-in account; visibility flag applied
    flag="--private"
    [[ "${VISIBILITY}" == "public" ]] && flag="--public"
    gh repo create "${OWNER}/${REPO_NAME}" ${flag} --confirm >/dev/null
    echo "Repository created via gh."
    return 0
  fi

  if [[ -n "${GITHUB_TOKEN:-}" ]]; then
    flag_private="true"
    [[ "${VISIBILITY}" == "public" ]] && flag_private="false"

    if [[ -n "${GITHUB_ORG:-}" ]]; then
      # Create under org
      resp_code="$(curl -s -o /dev/null -w "%{http_code}" -X POST \
        -H "Authorization: Bearer ${GITHUB_TOKEN}" \
        -H "Accept: application/vnd.github+json" \
        https://api.github.com/orgs/${GITHUB_ORG}/repos \
        -d "{\"name\":\"${REPO_NAME}\",\"private\":${flag_private}}")"
    else
      # Create under authenticated user
      resp_code="$(curl -s -o /dev/null -w "%{http_code}" -X POST \
        -H "Authorization: Bearer ${GITHUB_TOKEN}" \
        -H "Accept: application/vnd.github+json" \
        https://api.github.com/user/repos \
        -d "{\"name\":\"${REPO_NAME}\",\"private\":${flag_private}}")"
    fi

    if [[ "${resp_code}" == "201" ]]; then
      echo "Repository created via GitHub API."
      return 0
    else
      echo "Failed to create repository via API (HTTP ${resp_code})." >&2
      return 1
    fi
  fi

  echo "Cannot create repo automatically: install 'gh' or set GITHUB_TOKEN." >&2
  return 1
}

if remote_exists; then
  echo "Remote repository exists."
else
  echo "Remote repository not found."
  create_repo || {
    echo "Please create the repository manually, then re-run this script." >&2
    exit 1
  }
fi

# Final push
echo "Pushing to origin/main..."
git push -u origin main

echo "Done. Repository is available at: ${REPO_URL}"
