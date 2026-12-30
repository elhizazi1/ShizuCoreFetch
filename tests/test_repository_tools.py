"""Unit tests for local repository maintenance; no network or credentials."""
import contextlib
import importlib.util
import io
import json
import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

ROOT = Path(__file__).resolve().parents[1]

def import_script(module):
    spec = importlib.util.spec_from_file_location(module, ROOT / "scripts" / f"{module}.py")
    result = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(result)
    return result

firebase = import_script("prepare_firebase")
fastlane = import_script("generate_fastlane")
pages = import_script("stage_pages")

class RepositoryToolsTest(unittest.TestCase):
    def test_firebase_placeholder_rejected(self):
        example = json.loads((ROOT / "app/google-services.json.example").read_text())
        self.assertFalse(firebase.valid_release_config(example))

    def test_firebase_package_check(self):
        # Synthetic structural fixture, not a live key.
        fixture = {
            "project_info": {"project_id": "unit-test-project", "project_number": "123456789123"},
            "client": [{
                "client_info": {"mobilesdk_app_id": "1:123456789123:android:abc123",
                                "android_client_info": {"package_name": firebase.PACKAGE}},
                "api_key": [{"current_key": "AIza" + "A1b2C3d4E5f6G7h8I9j0K1l2M3n4O5p6Q7r"}],
            }],
        }
        self.assertTrue(firebase.valid_release_config(fixture))
        fixture["client"][0]["client_info"]["android_client_info"]["package_name"] = "other.package"
        self.assertFalse(firebase.valid_release_config(fixture))

    def test_firebase_release_without_secret_fails_and_debug_works(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            (root / "scripts").mkdir()
            (root / "app").mkdir()
            shutil.copyfile(ROOT / "scripts/prepare_firebase.py", root / "scripts/prepare_firebase.py")
            shutil.copyfile(ROOT / "app/google-services.json.example", root / "app/google-services.json.example")
            env = dict(os.environ)
            env.pop("GOOGLE_SERVICES_JSON", None)
            script = str(root / "scripts/prepare_firebase.py")
            release = subprocess.run([sys.executable, script, "--release"], env=env, capture_output=True)
            self.assertNotEqual(release.returncode, 0)
            self.assertFalse((root / "app/google-services.json").exists())
            debug = subprocess.run([sys.executable, script], env=env, capture_output=True)
            self.assertEqual(debug.returncode, 0)
            self.assertEqual((root / "app/google-services.json").read_bytes(),
                             (root / "app/google-services.json.example").read_bytes())

    def test_fastlane_uses_standard_default_config_not_foss_override(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            (root / "app").mkdir()
            (root / "app/build.gradle.kts").write_text(
                'android {\n    productFlavors {\n        create("foss") {\n'
                '            versionName = "7.0-foss"\n        }\n    }\n'
                '    defaultConfig {\n        versionCode = 77\n'
                '        versionName = "7.0"\n    }\n}\n')
            with patch.object(fastlane, "ROOT", root):
                self.assertEqual(fastlane.gradle_version(), (77, "7.0"))

    def test_fastlane_refuses_stale_release_notes(self):
        data = json.loads((ROOT / "shizu_store.json").read_text())
        code, name = fastlane.gradle_version()
        data["version_code"] = code
        data["version_name"] = name
        data["changelog"] = "### stale-version\nOld notes"
        with self.assertRaises(ValueError):
            fastlane.generate(data, write_changelog=True)

    def test_fastlane_rebuild_and_canonical_metadata(self):
        data = json.loads((ROOT / "shizu_store.json").read_text())
        with tempfile.TemporaryDirectory() as d:
            output = Path(d) / "fastlane"
            with patch.object(fastlane,"BASE",output),contextlib.redirect_stdout(io.StringIO()):
                fastlane.generate(data)
            expected = {"en-US", *data["locales"]}
            self.assertEqual({p.name for p in output.iterdir()}, expected)
            for locale in expected:
                self.assertTrue((output / locale / "short_description.txt").is_file())
            self.assertEqual(len(list((output / "en-US/images/phoneScreenshots").glob("*.png"))),len(data["screenshots"]))
            self.assertFalse(list(output.rglob("changelogs/*.txt")))
        self.assertEqual((ROOT / "doc/shizu_store.json").read_bytes(), (ROOT / "shizu_store.json").read_bytes())

    def test_pages_excludes_project_and_keys(self):
        with tempfile.TemporaryDirectory() as d:
            output = Path(d) / "public"
            with contextlib.redirect_stdout(io.StringIO()):
                pages.stage(output)
            files = [p.relative_to(output).as_posix() for p in output.rglob("*") if p.is_file()]
            self.assertIn("doc/builder.html", files)
            self.assertIn("doc/builder-validation.js", files)
            self.assertIn("CNAME", files)
            for name in files:
                self.assertFalse(name.startswith(("app/", ".github/", "gradle/", "scripts/", "tests/")))
                self.assertNotIn("google-services", name)

if __name__ == "__main__":
    unittest.main()
