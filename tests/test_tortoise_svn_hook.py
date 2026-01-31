import sys
import tempfile
import types
import unittest
from unittest import mock

import tools.tortoise_svn_hook as hook


class HookTests(unittest.TestCase):
    def test_missing_patch_line_blocks_commit(self):
        with tempfile.NamedTemporaryFile("w+", delete=False) as temp:
            temp.write("No patch line")
            temp.flush()

        argv_backup = sys.argv
        sys.argv = ["hook", "--commit", temp.name, "Alex", "123", "http://localhost:8000"]
        try:
            result = hook.main()
        finally:
            sys.argv = argv_backup
        self.assertEqual(result, 1)

    def test_successful_commit_posts_payload(self):
        with tempfile.NamedTemporaryFile("w+", delete=False) as temp:
            temp.write("Patch: 1.2.3\nFix bug")
            temp.flush()

        response = types.SimpleNamespace(status=200)
        response_context = mock.MagicMock()
        response_context.__enter__.return_value = response

        with mock.patch("urllib.request.urlopen", return_value=response_context) as urlopen:
            argv_backup = sys.argv
            sys.argv = ["hook", "--commit", temp.name, "Alex", "123", "http://localhost:8000"]
            try:
                result = hook.main()
            finally:
                sys.argv = argv_backup

        self.assertEqual(result, 0)
        request_arg = urlopen.call_args[0][0]
        body = request_arg.data.decode("utf-8")
        self.assertIn("\"commitNumber\": \"123\"", body)
        self.assertIn("\"patchName\": \"1.2.3\"", body)

    def test_backend_unavailable_raises(self):
        with tempfile.NamedTemporaryFile("w+", delete=False) as temp:
            temp.write("Patch: 1.2.3\nFix bug")
            temp.flush()

        with mock.patch("urllib.request.urlopen", side_effect=OSError("no backend")):
            argv_backup = sys.argv
            sys.argv = ["hook", "--commit", temp.name, "Alex", "123", "http://localhost:8000"]
            try:
                with self.assertRaises(OSError):
                    hook.main()
            finally:
                sys.argv = argv_backup

    def test_check_mode_requires_backend(self):
        with tempfile.NamedTemporaryFile("w+", delete=False) as temp:
            temp.write("Patch: 9.9.9\nCheck only")
            temp.flush()

        response = types.SimpleNamespace(status=200)
        response_context = mock.MagicMock()
        response_context.__enter__.return_value = response

        with mock.patch("urllib.request.urlopen", return_value=response_context):
            argv_backup = sys.argv
            sys.argv = ["hook", "--check", temp.name, "http://localhost:8000"]
            try:
                result = hook.main()
            finally:
                sys.argv = argv_backup

        self.assertEqual(result, 0)


if __name__ == "__main__":
    unittest.main()
