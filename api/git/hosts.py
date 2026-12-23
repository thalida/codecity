"""Which hosts a public deployment will connect to on a visitor's behalf.

A first line only: git resolves the name again and follows redirects itself, so
the deployment's own egress rules have to back this up (see README)."""

from __future__ import annotations

import ipaddress
import re
import socket
from urllib.parse import urlsplit

_SCP_HOST = re.compile(r"^[^@/]+@(\[[^\]]+\]|[^:/]+):")


def _host_of(url: str) -> str | None:
    if scp := _SCP_HOST.match(url):
        return scp[1].strip("[]")
    try:
        return urlsplit(url).hostname
    except ValueError:
        return None


def is_public_host(url: str) -> bool:
    """Whether every address `url`'s host resolves to is publicly routable.

    A name that doesn't resolve passes: git fails on it too, and says why."""
    host = _host_of(url)
    if not host:
        return False
    try:
        found = socket.getaddrinfo(host, None, type=socket.SOCK_STREAM)
    except (OSError, UnicodeError):
        return True
    # Any one of them, not just the first: git may connect to whichever answers.
    return all(
        ipaddress.ip_address(str(entry[4][0]).partition("%")[0]).is_global
        for entry in found
    )
