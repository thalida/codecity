"""Everything that shells out to git.

This file is the package's front door. Everything the rest of the api uses is
listed below; everything else in api/git/ is internal. If a name isn't in
__all__, nothing outside this package depends on it — which means a submodule
can be reorganised without touching a caller.

    cmd       how a git command against a local repo is invoked
    source    what a `src` string is, and where it resolves on disk
    clone     fetching and updating a remote into the local cache
    hosts     which hosts a public deployment will connect to
    egress    the proxy that holds git to those hosts
    objects   the object database (ls-tree, cat-file, blob stats)
    edits     how many times each file was edited
    meta      history walks, working-tree state, the repo footer

The package's operational notes — why safe.directory is not optional, what
blobless clones force on the timeline, how large clones fail — are in README.md.
"""

from .clone import (
    CloneProgress,
    BranchNotFoundError,
    CloneError,
    HostUnreachableError,
    RepoNotFoundError,
    clone_dir_for,
    ensure_clone,
    fetch_lfs_history,
    hydrate_blobs,
    list_remote_branches,
)
from .cmd import git_argv, run_git
from .egress import guard_outbound
from .meta import (
    GitHistory,
    GitState,
    build_authors_list,
    collect_git_history,
    collect_git_state,
    empty_repo_info,
    is_git_repo,
    reconstructed_repo_info,
)
from .objects import (
    BlobStats,
    BlobUnavailable,
    TreeBlob,
    blob_sizes_batch,
    blob_stats_batch,
    is_lfs_pointer,
    ls_tree_files,
    read_blob,
    read_lfs_pointer,
    resolve_ref,
)
from .source import (
    ResolveError,
    SourceKind,
    UNRECOGNIZED_SOURCE_ERROR,
    SourceRef,
    classify,
    RepoFile,
    get_repo_root,
    repo_file,
    resolve_local,
    resolve_source,
    within,
)

__all__ = [
    "BlobStats",
    "BlobUnavailable",
    "BranchNotFoundError",
    "CloneError",
    "CloneProgress",
    "GitHistory",
    "GitState",
    "HostUnreachableError",
    "RepoFile",
    "RepoNotFoundError",
    "ResolveError",
    "SourceKind",
    "UNRECOGNIZED_SOURCE_ERROR",
    "SourceRef",
    "TreeBlob",
    "blob_sizes_batch",
    "blob_stats_batch",
    "build_authors_list",
    "classify",
    "clone_dir_for",
    "collect_git_history",
    "collect_git_state",
    "empty_repo_info",
    "ensure_clone",
    "fetch_lfs_history",
    "get_repo_root",
    "git_argv",
    "guard_outbound",
    "hydrate_blobs",
    "is_git_repo",
    "is_lfs_pointer",
    "list_remote_branches",
    "ls_tree_files",
    "read_blob",
    "read_lfs_pointer",
    "reconstructed_repo_info",
    "repo_file",
    "resolve_local",
    "resolve_ref",
    "resolve_source",
    "run_git",
    "within",
]
