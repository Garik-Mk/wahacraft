"""Offline Linux launcher tests; optional real pinned Modrinth downloads."""
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest
from unittest.mock import patch
import launcher as L


class GitTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.git = shutil.which("git")
        self.cmd("init", "-b", "main")
        self.cmd("config", "user.name", "Launcher test")
        self.cmd("config", "user.email", "test@example.invalid")
        self.cmd("config", "commit.gpgsign", "false")
        (self.root/"one").write_text("one")
        self.cmd("add", "one")
        self.cmd("commit", "-m", "initial")
        self.cmd("branch", "remote-test")

    def cmd(self,*args):
        return subprocess.check_output([self.git,"-C",str(self.root),*args],
                                       stderr=subprocess.STDOUT, text=True)

    def test_status_modes(self):
        self.assertEqual(L.update_status(self.git,self.root,"remote-test"),("current",0,0,False))
        self.cmd("switch","remote-test")
        (self.root/"two").write_text("two")
        self.cmd("add","two")
        self.cmd("commit","-m","remote update")
        self.cmd("switch","main")
        self.assertEqual(L.update_status(self.git,self.root,"remote-test"),("fast-forward",0,1,False))
        (self.root/"one").write_text("local tracked edit")
        self.assertEqual(L.update_status(self.git,self.root,"remote-test")[0],"manual")
        self.cmd("restore","one")
        (self.root/"local").write_text("untracked")
        self.assertEqual(L.update_status(self.git,self.root,"remote-test")[0],"manual")
        self.cmd("add","local")
        self.cmd("commit","-m","local edit")
        self.assertEqual(L.update_status(self.git,self.root,"remote-test"),("manual",1,1,False))

    def test_update_with_real_local_fetch(self):
        remote = self.root/"remote.git"
        subprocess.run([self.git,"init","--bare",str(remote)],check=True,stdout=subprocess.DEVNULL)
        # Store the bare repo outside of the checked-out worktree's status.
        self.cmd("config","status.showUntrackedFiles","normal")
        self.cmd("remote","add","origin",str(remote))
        self.cmd("push","-u","origin","main")
        self.cmd("switch","remote-test")
        (self.root/"two").write_text("two")
        self.cmd("add","two")
        self.cmd("commit","-m","remote update")
        self.cmd("push","origin","HEAD:main")
        self.cmd("switch","main")
        # Ignore the bare repository in this fixture only.
        (self.root/".git/info/exclude").write_text("/remote.git/\n")
        with patch.object(L,"confirm",return_value=True):
            self.assertTrue(L.offer_update(self.git,self.root))
        self.assertEqual(L.update_status(self.git,self.root,"origin/main"),("current",0,0,False))
        self.assertEqual((self.root/"two").read_text(),"two")

    def test_guest_push_guard_and_collaborator(self):
        self.cmd("remote","add","origin",L.URL)
        (self.root/"gradlew").touch()
        L.assert_project(self.git,self.root)
        self.assertEqual(L.configure_access(self.git,self.root,None,False),"read-only")
        self.assertIn("disabled://wahacraft-read-only",self.cmd("remote","get-url","--push","origin"))
        self.assertEqual(L.configure_access(self.git,self.root,{"login":"test","id":42},True),"collaborator")
        self.assertIn(L.URL,self.cmd("remote","get-url","--push","origin"))
        self.assertIn("42+test@users.noreply.github.com",self.cmd("config","user.email"))

    def test_concurrent_launcher_lock(self):
        with L.project_lock(self.root):
            with self.assertRaises(L.LauncherError):
                with L.project_lock(self.root):
                    self.fail("Concurrent lock unexpectedly succeeded")
        with L.project_lock(self.root):
            pass


class DependencyTests(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root=Path(self.tmp.name)
        self.mods=self.root/"run/mods"
        self.manifest_path=self.root/L.MANIFEST
        self.manifest_path.parent.mkdir(parents=True)
        self.payloads={}
        self.versions={}
        self.manifest={"minecraft":"1.21.1","loader":"neoforge","mods":[]}
        self.add_mod("create","v1","create-1.jar",b"create v1")
        self.add_mod("copycats","v2","copycats-2.jar",b"copycats v2",[
            {"dependency_type":"required","version_id":"v1","project_id":"create-id"}])
        self.write_manifest()

    def add_mod(self, project, version, file, payload, deps=()):
        self.manifest["mods"]=[x for x in self.manifest["mods"] if x["project"]!=project]
        self.manifest["mods"].append({"project":project,"version":version,"filenamePrefix":project+"-"})
        url="https://cdn.modrinth.com/data/"+file
        self.payloads[url]=payload
        self.versions[(project,version)]={"id":version,"project_id":project+"-id",
            "game_versions":["1.21.1"],"loaders":["neoforge"],"dependencies":list(deps),
            "files":[{"primary":True,"filename":file,"url":url,
                      "hashes":{"sha512":hashlib.sha512(payload).hexdigest()}}]}

    def write_manifest(self):
        self.manifest_path.write_text(json.dumps(self.manifest))

    def fake_metadata(self,url):
        _,project,_,version=url.rsplit("/",3)
        return self.versions[(project,version)]

    def fake_download(self,url,path):
        path.write_bytes(self.payloads[url])

    def sync(self):
        with patch.object(L,"fetch_json",side_effect=self.fake_metadata), patch.object(L,"download_file",side_effect=self.fake_download):
            L.sync_runtime_mods(self.root)

    def test_install_cache_and_updated_manifest(self):
        self.sync()
        self.assertEqual((self.mods/"create-1.jar").read_bytes(),b"create v1")
        self.assertEqual((self.mods/"copycats-2.jar").read_bytes(),b"copycats v2")
        (self.mods/"extra-mod.jar").write_bytes(b"user")
        # Verified cache is usable offline.
        with patch.object(L,"fetch_json",side_effect=AssertionError("unexpected network")):
            L.sync_runtime_mods(self.root)
        self.add_mod("create","v3","create-3.jar",b"create v3")
        self.versions[("copycats","v2")]["dependencies"]=[{"dependency_type":"required","version_id":"v3"}]
        self.write_manifest()
        self.sync()
        self.assertFalse((self.mods/"create-1.jar").exists())
        self.assertEqual((self.mods/"create-3.jar").read_bytes(),b"create v3")
        backups=list((self.root/"run/mod-backups").glob("*/create-1.jar"))
        self.assertEqual(len(backups),1)
        self.assertEqual(backups[0].read_bytes(),b"create v1")
        self.assertEqual((self.mods/"extra-mod.jar").read_bytes(),b"user")

    def test_checksum_failure_leaves_previous_mods(self):
        self.sync()
        self.add_mod("create","v3","create-3.jar",b"create v3")
        self.versions[("copycats","v2")]["dependencies"]=[{"dependency_type":"required","version_id":"v3"}]
        self.payloads["https://cdn.modrinth.com/data/create-3.jar"]=b"bad hash"
        self.write_manifest()
        with self.assertRaisesRegex(L.LauncherError,"SHA-512"):
            self.sync()
        self.assertEqual((self.mods/"create-1.jar").read_bytes(),b"create v1")
        self.assertFalse((self.mods/"create-3.jar").exists())

    def test_conflicting_mod_preserved(self):
        self.mods.mkdir(parents=True)
        extra=self.mods/"create-9.jar"; extra.write_bytes(b"user")
        with self.assertRaisesRegex(L.LauncherError,"Conflicting"):
            self.sync()
        self.assertEqual(extra.read_bytes(),b"user")

    def test_corrupted_installed_file_not_overwritten(self):
        self.sync()
        existing=self.mods/"create-1.jar"; existing.write_bytes(b"changed")
        with self.assertRaises(L.LauncherError):
            self.sync()
        self.assertEqual(existing.read_bytes(),b"changed")

    def test_missing_required_dependency_and_bad_url(self):
        self.versions[("copycats","v2")]["dependencies"]=[{"dependency_type":"required","version_id":"missing"}]
        with self.assertRaisesRegex(L.LauncherError,"not pinned"):
            self.sync()
        self.versions[("copycats","v2")]["dependencies"]=[]
        self.versions[("copycats","v2")]["files"][0]["url"]="https://other.example/mod.jar"
        with self.assertRaisesRegex(L.LauncherError,"metadata"):
            self.sync()
        self.assertFalse(list(self.mods.glob("*.jar")))

    def test_unsafe_filename_and_invalid_cache(self):
        self.assertFalse(L.safe_name("../evil.jar"))
        self.assertFalse(L.safe_name("/abs.jar"))
        self.assertTrue(L.safe_name("create-6.0.10.jar"))
        self.assertFalse(L.cache_valid({"manifestHash":"x","files":None},"x",self.manifest,self.mods))
        self.versions[("create","v1")]["files"][0]["filename"]="../escaped.jar"
        with self.assertRaises(L.LauncherError):
            self.sync()
        self.assertFalse((self.root/"run/escaped.jar").exists())


class MiscTests(unittest.TestCase):
    def test_shortcut_spaces(self):
        text=L.desktop_entry(Path("/home/test/Waha craft"))
        self.assertIn('Exec=bash "/home/test/Waha craft/Launch-Wahacraft.sh"',text)
        self.assertIn("Terminal=true",text)
        self.assertIn("%%",L.desktop_entry(Path("/home/test/100%")))

    @unittest.skipUnless(os.environ.get("WAHACRAFT_TEST_ONLINE")=="1","online download test is opt-in")
    def test_real_modrinth_download_and_cache(self):
        with tempfile.TemporaryDirectory() as tmp:
            project=Path(tmp)
            manifest=project/L.MANIFEST
            manifest.parent.mkdir(parents=True)
            shutil.copyfile(L.PROJECT_ROOT/L.MANIFEST,manifest)
            L.sync_runtime_mods(project)
            state=L.read_json(project/"run/.wahacraft-mods.json")
            self.assertEqual(len(state["files"]),len(L.read_json(manifest)["mods"]))
            with patch.object(L,"fetch_json",side_effect=AssertionError("unexpected network")):
                L.sync_runtime_mods(project)


if __name__=="__main__":
    unittest.main()
