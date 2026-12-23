"""The outbound proxy, asked by the real git and git-lfs that will use it."""

from __future__ import annotations

import os
import socket
import subprocess
import threading
from collections.abc import Iterator
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

import pytest
from fastapi.testclient import TestClient

from api.app import create_app
from api.git import clone, egress
from api.git.hosts import public_addresses
from api.tests.conftest import commit_all, init_repo

Hits = list[str]


@pytest.fixture()
def server() -> Iterator[tuple[int, Hits]]:
    """Records every path asked for. /moved/* redirects to inside.test/*."""
    hits: Hits = []

    class Handler(BaseHTTPRequestHandler):
        def do_GET(self) -> None:
            hits.append(self.path)
            if self.path.startswith("/moved/"):
                self.send_response(302)
                port = self.server.server_address[1]
                rest = self.path.removeprefix("/moved")
                self.send_header("Location", f"http://inside.test:{port}{rest}")
            else:
                self.send_response(404)
            self.send_header("Content-Length", "0")
            self.end_headers()

        do_POST = do_GET

        def log_message(self, format: str, *args: object) -> None:
            pass

    httpd = ThreadingHTTPServer(("127.0.0.1", 0), Handler)
    threading.Thread(target=httpd.serve_forever, daemon=True).start()
    yield httpd.server_address[1], hits
    httpd.shutdown()
    httpd.server_close()


@pytest.fixture()
def proxied(monkeypatch: pytest.MonkeyPatch) -> Iterator[dict[str, str]]:
    """An environment that goes through a proxy where public.test counts as
    public. Every other name gets the real check, and inside.test is loopback."""
    names = {"public.test": ["127.0.0.1"], "inside.test": public_addresses("127.0.0.1")}
    monkeypatch.setattr(
        egress,
        "public_addresses",
        lambda host: names[host] if host in names else public_addresses(host),
    )
    proxy = egress.start_proxy()
    yield {**os.environ, **egress.proxy_env(proxy), "GIT_TERMINAL_PROMPT": "0"}
    proxy.shutdown()
    proxy.server_close()


def _git(env: dict[str, str], *args: str) -> str:
    return subprocess.run(
        ["git", *args], env=env, capture_output=True, text=True, timeout=30
    ).stderr


def test_git_reaches_a_public_host(
    server: tuple[int, Hits], proxied: dict[str, str]
) -> None:
    port, hits = server
    _git(proxied, "ls-remote", f"http://public.test:{port}/o/r")
    assert hits == ["/o/r/info/refs?service=git-upload-pack"]


def test_a_redirect_to_a_private_host_goes_nowhere(
    server: tuple[int, Hits], proxied: dict[str, str]
) -> None:
    port, hits = server
    _git(proxied, "ls-remote", f"http://public.test:{port}/moved/secret")
    assert hits == ["/moved/secret/info/refs?service=git-upload-pack"]


@pytest.mark.parametrize("host", ["127.0.0.1", "localhost", "[::1]", "10.0.0.5"])
@pytest.mark.parametrize("scheme", ["http", "https"])
def test_git_cannot_reach_a_private_address(
    server: tuple[int, Hits], proxied: dict[str, str], scheme: str, host: str
) -> None:
    port, hits = server
    assert "403" in _git(proxied, "ls-remote", f"{scheme}://{host}:{port}/o/r")
    assert hits == []


def test_ssh_is_not_a_way_around(proxied: dict[str, str]) -> None:
    assert "Could not read from remote" in _git(proxied, "ls-remote", "git@1.1.1.1:o/r")


@pytest.mark.parametrize(
    ("host", "reached"), [("public.test", True), ("inside.test", False)]
)
def test_lfs_posts_only_to_public_hosts(
    tmp_path: Path,
    server: tuple[int, Hits],
    proxied: dict[str, str],
    host: str,
    reached: bool,
) -> None:
    if subprocess.run(["git", "lfs", "version"], capture_output=True).returncode:
        pytest.skip("git-lfs is not installed")
    port, hits = server
    init_repo(tmp_path)
    (tmp_path / ".lfsconfig").write_text(f"[lfs]\n\turl = http://{host}:{port}/lfs\n")
    (tmp_path / "s.bin").write_text(
        f"version https://git-lfs.github.com/spec/v1\noid sha256:{'a' * 64}\nsize 7\n"
    )
    commit_all(tmp_path)
    (tmp_path / ".gitattributes").write_text("*.bin filter=lfs -text\n")
    _git(proxied, "-C", str(tmp_path), "lfs", "pull")
    assert ("/lfs/objects/batch" in hits) is reached


def test_a_connection_carries_one_request(
    server: tuple[int, Hits], proxied: dict[str, str]
) -> None:
    """A second one could name another host after the first passed the check."""
    port, hits = server
    proxy_port = int(proxied["http_proxy"].rpartition(":")[2])
    with socket.create_connection(("127.0.0.1", proxy_port), 10) as sock:
        sock.sendall(
            f"GET http://public.test:{port}/a HTTP/1.1\r\nHost: x\r\n"
            "Connection: keep-alive\r\n\r\n".encode()
        )
        while sock.recv(4096):
            pass
    assert hits == ["/a"]


@pytest.mark.parametrize(
    "line", ["nonsense", "GET /local HTTP/1.1", "CONNECT x:y HTTP/1.1"]
)
def test_a_malformed_request_is_refused(proxied: dict[str, str], line: str) -> None:
    proxy_port = int(proxied["http_proxy"].rpartition(":")[2])
    with socket.create_connection(("127.0.0.1", proxy_port), 10) as sock:
        sock.sendall(f"{line}\r\n\r\n".encode())
        assert sock.recv(4096).startswith(b"HTTP/1.1 400")


@pytest.mark.parametrize(
    ("status", "error"),
    [("403", clone.HostNotAllowedError), ("502", clone.HostUnreachableError)],
)
def test_the_visitor_is_told_which_it_was(status: str, error: type[Exception]) -> None:
    stderr = f"fatal: unable to access 'x': CONNECT tunnel failed, response {status}"
    with pytest.raises(error):
        clone._maybe_raise_clean_clone_error("x", None, stderr)


@pytest.mark.parametrize("hosted", ["0", "1"])
def test_only_a_hosted_server_starts_it(
    monkeypatch: pytest.MonkeyPatch, tmp_path: Path, hosted: str
) -> None:
    monkeypatch.setattr(os, "environ", {**os.environ, "CODECITY_HOSTED": hosted})
    os.environ.pop("https_proxy", None)
    (tmp_path / "index.html").write_text("x")
    with TestClient(create_app(static_dir=tmp_path)):
        assert ("https_proxy" in os.environ) == (hosted == "1")
