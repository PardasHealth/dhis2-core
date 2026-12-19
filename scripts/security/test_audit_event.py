from concurrent.futures import ThreadPoolExecutor
import hashlib
import hmac
import tempfile
import unittest
import uuid
from pathlib import Path

from audit_event import publication_lock, publish


class ProducerTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        for queue in ("pending", "buffered", "held"):
            (self.root / queue).mkdir()
        self.key = bytes(range(32))
        self.correlation = uuid.uuid4()

    def send(self, action="BACKUP", outcome="STARTED", **options):
        return publish(self.root, "pg-agent", self.key, action, outcome,
                       self.correlation, **options)

    def test_signature_and_no_actor_field(self):
        event = self.send()
        content = (self.root / "pending" / (event + ".event")).read_bytes()
        body, tag = content.rsplit(b"|", 1)
        self.assertEqual(tag.decode(), hmac.new(self.key, body, hashlib.sha256).hexdigest())
        parts = body.decode().split("|")
        self.assertEqual(["v1", "pg-agent", event, str(self.correlation)], parts[:4])
        self.assertEqual(["BACKUP", "STARTED", "NONE", "-", "-"], parts[5:])

    def test_thread_contention_and_retry_at_capacity(self):
        # FAU_STG.4.1-AC-001. A second thread must not open and close the POSIX lock.
        with ThreadPoolExecutor(max_workers=1) as pool:
            with publication_lock(self.root):
                with self.assertRaises(BlockingIOError):
                    pool.submit(self.send, limit=1).result(timeout=5)
                self.assertFalse(list(self.root.glob("*/*.event")))
            event = pool.submit(self.send, limit=1).result(timeout=5)
            with self.assertRaises(BufferError):
                self.send(limit=1)
            self.assertEqual([event], [p.stem for p in self.root.glob("*/*.event")])

    def test_no_overwrite_on_overflow(self):
        self.send(limit=1)
        for name in ("pending", "buffered", "held"):
            original = next(self.root.glob("*/*.event"))
            moved = original.rename(self.root / name / original.name)
            before = moved.read_bytes()
            with self.assertRaises(BufferError):
                self.send(limit=1)
            self.assertEqual(before, moved.read_bytes())

    def test_stop_blocks_start_but_retains_observed_outcomes(self):
        (self.root / "STOP").touch()
        for op, stage in [("RESTORE", "STARTED"), ("STORAGE", "REQUESTED")]:
            with self.assertRaises(BufferError):
                self.send(op, stage)
        self.send("RESTORE", "FAILED", failure="IO")
        self.send("CORRECTION", "COMPLETED", before=1, after=2000)

    def test_rejects_unsafe_fields(self):
        for args in [("RESTORE|root", "COMPLETED"), ("MANUAL", "STARTED"),
                     ("BACKUP", "FAILED"), ("CORRECTION", "COMPLETED")]:
            with self.assertRaises(ValueError):
                self.send(*args)
        with self.assertRaises(ValueError):
            self.send("BACKUP", "FAILED", failure="password=unsafe")
        self.assertFalse(list(self.root.glob("*/*.event")))
