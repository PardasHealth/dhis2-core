#!/usr/bin/env python3
"""Trusted local producer. No network, subprocess, arbitrary metadata or caller-supplied actor."""
import argparse
from contextlib import contextmanager
import fcntl
import hashlib
import hmac
import os
from pathlib import Path
import re
import sys
import tempfile
import threading
import time
import uuid

CONFIG = {"ENABLEMENT", "SELECTION", "DESTINATION", "STORAGE", "RETENTION",
          "THRESHOLDS", "FAILURE_POLICY"}
DATABASE = {"BACKUP", "RESTORE"}
CLOCK = {"MANUAL", "SYNC_CONFIG", "CORRECTION", "SYNC_FAILURE", "DENIED"}
OPERATIONS = CONFIG | DATABASE | CLOCK
OUTCOMES = {"STARTED", "COMPLETED", "FAILED", "REQUESTED", "PERSISTED", "EFFECTIVE"}


def validate(operation, outcome, failure, before, after):
    if operation not in OPERATIONS or outcome not in OUTCOMES:
        raise ValueError
    if failure not in {"NONE", "DENIED", "IO", "TIMEOUT", "OTHER"}:
        raise ValueError
    if (failure == "NONE") == (outcome == "FAILED"):
        raise ValueError
    if operation in CONFIG and outcome not in {"REQUESTED", "PERSISTED", "EFFECTIVE", "FAILED"}:
        raise ValueError
    if operation in DATABASE and outcome not in {"STARTED", "COMPLETED", "FAILED"}:
        raise ValueError
    if operation in CLOCK and outcome not in {"COMPLETED", "FAILED"}:
        raise ValueError
    if operation in {"DENIED", "SYNC_FAILURE"} and outcome != "FAILED":
        raise ValueError
    if before is None or after is None:
        if before != after or operation == "CORRECTION":
            raise ValueError
    elif operation not in CLOCK or not all(type(v) is int and 0 <= v <= 253402300799999
                                          for v in (before, after)):
        raise ValueError


def sync_dir(directory):
    fd = os.open(directory, os.O_RDONLY | os.O_DIRECTORY)
    try:
        os.fsync(fd)
    finally:
        os.close(fd)


# FAU_STG.4.1-AC-001. POSIX record locks are shared by threads in a process.
_publication = threading.Lock()


@contextmanager
def publication_lock(root):
    if not _publication.acquire(blocking=False):
        raise BlockingIOError
    try:
        with (root / "lock").open("a") as lock:
            fcntl.lockf(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
            yield
    finally:
        _publication.release()


def publish(root, source, key, operation, outcome, correlation, failure="NONE",
            before=None, after=None, limit=10000):
    validate(operation, outcome, failure, before, after)
    if not re.fullmatch(r"[a-zA-Z0-9_.-]{1,80}", source) or len(key) != 32 or limit <= 0:
        raise ValueError
    correlation = str(uuid.UUID(str(correlation)))
    record = str(uuid.uuid4())
    body = "|".join(["v1", source, record, correlation, str(time.time_ns() // 1000000),
                     operation, outcome, failure, "-" if before is None else str(before),
                     "-" if after is None else str(after)]).encode("ascii")
    envelope = body + b"|" + hmac.new(key, body, hashlib.sha256).hexdigest().encode("ascii")
    with publication_lock(root):
        if (root / "STOP").exists() and outcome in {"STARTED", "REQUESTED"}:
            raise BufferError
        count = 0
        for name in ("pending", "buffered", "held"):
            with os.scandir(root / name) as entries:
                for item in entries:
                    if item.name.endswith(".event"):
                        count += 1
                        if count >= limit:
                            raise BufferError
        queue = root / "pending"
        with tempfile.NamedTemporaryFile(dir=queue) as stream:
            stream.write(envelope)
            stream.flush()
            os.fsync(stream.fileno())
            os.link(stream.name, queue / (record + ".event"))
            sync_dir(queue)
    return record


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("directory", "source", "key_file", "operation", "outcome", "correlation"):
        parser.add_argument(name)
    parser.add_argument("--failure", default="NONE")
    parser.add_argument("--before", type=int)
    parser.add_argument("--after", type=int)
    parser.add_argument("--limit", type=int, default=10000)
    args = parser.parse_args()
    try:
        path = Path(args.key_file)
        if path.is_symlink() or path.stat().st_mode & 0o077:
            raise PermissionError
        key = bytes.fromhex(path.read_text().strip())
        print(publish(Path(args.directory), args.source, key, args.operation, args.outcome,
                      args.correlation, args.failure, args.before, args.after, args.limit))
    except (OSError, ValueError, BufferError):
        print("SECURITY_AUDIT_ALERT severity=CRITICAL reason=NOT_ACCEPTED", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
