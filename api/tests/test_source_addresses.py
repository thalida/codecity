"""Which ?src= addresses the api will hand to git, asked through every route.

The routes come from the OpenAPI schema rather than a list here, so a new one
that takes a `src` is covered the day it is added."""

from __future__ import annotations

import subprocess
from pathlib import Path

import pytest
from fastapi.testclient import TestClient

from api.app import create_app
from api.git import SourceKind, classify, clone
from api.git.hosts import is_public_host
from api.tests.conftest import commit_all, init_repo

# Whatever else a route requires, so the request fails on `src` and not on it.
_OTHER_PARAMS = {"sha": "0" * 40, "path": "README.md"}


def _routes_taking_src() -> list[str]:
    return [
        path
        for path, methods in create_app().openapi()["paths"].items()
        if any(p["name"] == "src" for p in methods.get("get", {}).get("parameters", []))
    ]


SRC_ROUTES = _routes_taking_src()


@pytest.fixture()
def client(
    tmp_path: Path, redirect_cache_root: Path, monkeypatch: pytest.MonkeyPatch
) -> TestClient:
    """A server with local repos off: its default, and how it is hosted."""
    monkeypatch.setenv("CODECITY_ALLOW_LOCAL_REPOS", "0")
    clone._ls_remote_cache.clear()
    static = tmp_path / "static"
    static.mkdir()
    (static / "index.html").write_text("x")
    return TestClient(create_app(static_dir=static))


def test_the_schema_still_lists_the_routes_this_file_is_about() -> None:
    assert {
        "/api/branches",
        "/api/commit",
        "/api/file",
        "/api/manifest",
        "/api/manifest/cached",
        "/api/manifest/signature",
        "/api/timeline",
    } <= set(SRC_ROUTES)


@pytest.mark.parametrize("route", SRC_ROUTES)
@pytest.mark.parametrize(
    "address", ["file://{repo}", "FILE://{repo}", "file://localhost{repo}"]
)
def test_a_file_url_is_refused_and_never_cloned(
    client: TestClient, make_fake_remote, tmp_path: Path, route: str, address: str
) -> None:
    repo, _ = make_fake_remote(tmp_path)
    r = client.get(route, params={"src": address.format(repo=repo), **_OTHER_PARAMS})
    # The two streams answer 200 and carry the refusal as an `error` event.
    if r.headers["content-type"].startswith("text/event-stream"):
        assert "event: error" in r.text
    else:
        assert r.status_code == 400
    assert "https://" in r.text, "the message should say what is accepted"
    assert not clone.CLONES_ROOT.exists()


@pytest.mark.parametrize(
    "src",
    [
        "https://github.com/owner/repo",
        "https://user@example.com:8443/owner/repo.git",
        "http://gitea.lan:3000/owner/repo",
        "http://[::1]:3000/owner/repo",
        "ssh://git@example.com:2222/owner/repo.git",
        "git@github.com:owner/repo.git",
        "deploy-user@git.example.com:~/repo.git",
        "git@[::1]:owner/repo",
    ],
)
def test_remote_addresses(src: str) -> None:
    assert classify(src) is SourceKind.REMOTE


@pytest.mark.parametrize(
    "src",
    [
        "file:///srv/repo",
        "git://example.com/repo.git",
        "ftp://example.com/repo.git",
        "ext::sh -c id",
        # Each of these also satisfies a loose `user@host:path` match.
        "ext::sh -c id a@b:c",
        "ext::sh://a@b:c",
        "fd::17/a@b:c",
        "file::/srv/repo@x:y",
        "-oProxyCommand=id@host:path",
        "--upload-pack=id@host:path",
        "git@-oProxyCommand=id:path",
        "git@host:-path",
        "ssh://-oProxyCommand=id/path",
        # A slash before the colon makes git read the whole thing as a path.
        "a@b/../../srv/repo:x",
        "x/https://example.com/repo",
        " https://example.com/repo",
        "https://example.com/repo\nfile:///srv/repo",
        "https://",
        "bare-name",
        "",
    ],
)
def test_everything_else_is_invalid(src: str) -> None:
    assert classify(src) is SourceKind.INVALID


def test_git_itself_refuses_a_local_repo(
    make_fake_remote, tmp_path: Path, redirect_cache_root: Path
) -> None:
    """The second layer, asked directly: git's refusal, not classify()'s."""
    repo, _ = make_fake_remote(tmp_path)
    for url in (f"file://{repo}", str(repo)):
        with pytest.raises(clone.CloneError, match="not allowed"):
            clone.ensure_clone(url)
        with pytest.raises(clone.CloneError, match="not allowed"):
            clone.list_remote_branches(url)


def test_a_clone_already_made_from_a_file_url_stops_updating(
    make_fake_remote,
    tmp_path: Path,
    redirect_cache_root: Path,
    monkeypatch: pytest.MonkeyPatch,
) -> None:
    repo, _ = make_fake_remote(tmp_path)
    url = f"file://{repo}"
    with monkeypatch.context() as widened:
        widened.setattr(clone, "REMOTE_PROTOCOLS", ("file",))
        assert clone.ensure_clone(url).is_dir()
    with pytest.raises(clone.CloneError, match="not allowed"):
        clone.ensure_clone(url)


@pytest.mark.parametrize(
    "src",
    [
        "http://127.0.0.1:9000/o/r",
        "http://2130706433/o/r",
        "http://localhost/o/r",
        "http://10.0.0.5/o/r",
        "http://169.254.169.254/latest/meta-data",
        "http://user@192.168.1.4/o/r",
        "http://[::1]/o/r",
        "http://[::ffff:127.0.0.1]/o/r",
        "ssh://git@127.0.0.1/o/r",
        "git@10.0.0.5:o/r",
        "git@[::1]:o/r",
    ],
)
def test_a_hosted_deployment_only_reaches_public_hosts(
    client: TestClient, monkeypatch: pytest.MonkeyPatch, src: str
) -> None:
    def _no_git(*_a: object, **_kw: object) -> None:
        raise AssertionError("git was run")

    monkeypatch.setenv("CODECITY_HOSTED", "1")
    monkeypatch.setattr(clone.subprocess, "run", _no_git)
    monkeypatch.setattr(clone.subprocess, "Popen", _no_git)
    for route in ("/api/branches", "/api/manifest/signature"):
        r = client.get(route, params={"src": src})
        assert (r.status_code, "public address" in r.text) == (400, True)
    for route in ("/api/manifest", "/api/timeline"):
        assert "public address" in client.get(route, params={"src": src}).text


def test_public_and_unresolvable_hosts_are_left_to_git() -> None:
    assert is_public_host("https://1.1.1.1/o/r")
    assert is_public_host("git@1.1.1.1:o/r")
    assert is_public_host("https://no-such-host.invalid/o/r")


def test_a_self_hosted_instance_may_use_its_own_network(
    monkeypatch: pytest.MonkeyPatch,
) -> None:
    monkeypatch.delenv("CODECITY_HOSTED", raising=False)
    clone._require_public_host("http://127.0.0.1:3000/o/r")


def test_lfs_cannot_read_a_store_on_this_machine(
    tmp_path: Path, redirect_cache_root: Path, allow_file_remotes: None
) -> None:
    """A repo that names a local path in .lfsconfig, by the object's real oid."""
    if subprocess.run(["git", "lfs", "version"], capture_output=True).returncode:
        pytest.skip("git-lfs is not installed")
    store, repo = tmp_path / "store", tmp_path / "repo"
    for root in (store, repo):
        init_repo(root)
        (root / ".gitattributes").write_text("*.bin filter=lfs -text\n")
    (store / "s.bin").write_text("PRIVATE")
    commit_all(store)
    pointer = subprocess.run(
        ["git", "-C", str(store), "cat-file", "blob", "HEAD:s.bin"],
        capture_output=True,
        check=True,
    ).stdout
    assert pointer.startswith(b"version https://git-lfs")
    (repo / "s.bin").write_bytes(pointer)
    (repo / ".lfsconfig").write_text(f"[lfs]\n\turl = file://{store}\n")
    commit_all(repo)

    with pytest.raises(clone.CloneError):
        clone.ensure_clone(f"file://{repo}")
    assert not any(p.is_file() for p in clone.CLONES_ROOT.rglob("s.bin"))
