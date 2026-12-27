#!/usr/bin/env python3
"""Linux source installer and safe update-aware launcher (stdlib only)."""
import argparse
import contextlib
import fcntl
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import urllib.parse
import urllib.request
import uuid

REPO = "Garik-Mk/wahacraft"
URL = f"https://github.com/{REPO}.git"
AGENT = f"{REPO}-linux-launcher/1.0 (https://github.com/{REPO})"
MANIFEST = Path("tools/windows/mods.lock.json")  # Shared by both launchers
PROJECT_ROOT = Path(__file__).resolve().parents[2]
HASH = re.compile(r"[0-9a-fA-F]{128}")
JAR = re.compile(r"[a-zA-Z0-9][a-zA-Z0-9_.+\-]*\.jar")


class LauncherError(RuntimeError):
    pass


def run(args, *, cwd=None, env=None):
    subprocess.run([str(a) for a in args], cwd=cwd, env=env, check=True)


def read(args, *, cwd=None, env=None):
    return subprocess.check_output([str(a) for a in args], cwd=cwd, env=env,
                                   text=True).strip()


def confirm(message, default=True):
    suffix = "[Y/n]" if default else "[y/N]"
    while True:
        answer = input(f"{message} {suffix} ").strip().lower()
        if not answer:
            return default
        if answer in ("y", "yes"):
            return True
        if answer in ("n", "no"):
            return False


def ensure_package(package):
    """Install through the system package manager only after confirmation."""
    managers = (
        ("apt-get", {"git":"git", "gh":"gh", "jdk":"openjdk-21-jdk"}),
        ("dnf", {"git":"git", "gh":"gh", "jdk":"java-21-openjdk-devel"}),
        ("pacman", {"git":"git", "gh":"github-cli", "jdk":"jdk21-openjdk"}),
        ("zypper", {"git":"git", "gh":"gh", "jdk":"java-21-openjdk-devel"}),
    )
    for manager, names in managers:
        exe = shutil.which(manager)
        if not exe:
            continue
        sudo = shutil.which("sudo")
        if not sudo:
            raise LauncherError(f"Install {names[package]} manually with {manager}, then retry.")
        name = names[package]
        if not confirm(f"Install {name} with {manager} (sudo required)?"):
            raise LauncherError(f"Install {name} manually, then retry.")
        if manager == "apt-get":
            run([sudo, exe, "update"])
        command = [sudo, exe] + {
            "apt-get": ["install", "-y"],
            "dnf": ["install", "-y"],
            "pacman": ["-S", "--needed", "--noconfirm"],
            "zypper": ["--non-interactive", "install"],
        }[manager] + [name]
        try:
            run(command)
        except subprocess.CalledProcessError as exc:
            raise LauncherError(f"Could not install {name}; install it through your distro or set JAVA_HOME to a JDK 21.") from exc
        return
    raise LauncherError(f"Unsupported package manager. Install {package} manually, then retry.")


def ensure_tool(name, install=False):
    path = shutil.which(name)
    if not path and install:
        ensure_package(name)
        path = shutil.which(name)
    if not path:
        raise LauncherError(f"Missing {name}. Run Install-Wahacraft.sh.")
    return path


def find_java21():
    candidates = []
    if os.environ.get("JAVA_HOME"):
        candidates.append(Path(os.environ["JAVA_HOME"]))
    javac = shutil.which("javac")
    if javac:
        candidates.append(Path(javac).resolve().parent.parent)
    for root in (Path("/usr/lib/jvm"), Path("/opt/jdks"), Path("/opt/java"),
                 Path.home()/".sdkman/candidates/java"):
        if root.is_dir():
            candidates.extend(sorted(root.iterdir(), reverse=True))
    for home in dict.fromkeys(candidates):
        compiler = home / "bin/javac"
        runtime = home / "bin/java"
        if not (compiler.is_file() and runtime.is_file()):
            continue
        try:
            version = subprocess.check_output([str(compiler), "-version"],
                                              stderr=subprocess.STDOUT, text=True)
            if re.search(r"^javac 21(?:\.|\s|$)", version, re.M):
                return home.resolve()
        except (OSError, subprocess.CalledProcessError):
            pass
    return None


def use_java21(install=False):
    java = find_java21()
    if not java and install:
        ensure_package("jdk")
        java = find_java21()
    if not java:
        raise LauncherError("JDK 21 was not found. Install it or set JAVA_HOME, then retry.")
    os.environ["JAVA_HOME"] = str(java)
    os.environ["PATH"] = str(java/"bin") + os.pathsep + os.environ.get("PATH", "")
    print(f"Java 21: {java}")


def assert_project(git, project):
    if not (project/".git").exists():
        raise LauncherError("This is not a Wahacraft Git checkout.")
    origin = read([git, "-C", project, "remote", "get-url", "origin"])
    if not re.fullmatch(r"https://github\.com/Garik-Mk/wahacraft(?:\.git)?/?", origin, re.I):
        raise LauncherError(f"Unexpected origin: {origin}. Expected {URL}")
    if not (project/"gradlew").is_file():
        raise LauncherError("Gradle wrapper missing from checkout.")


def update_status(git, project, upstream):
    ahead, behind = map(int, read([git, "-C", project, "rev-list", "--left-right",
                                  "--count", f"HEAD...{upstream}"]).split())
    dirty = bool(read([git, "-C", project, "status", "--porcelain",
                       "--untracked-files=normal"]))
    mode = "current" if ahead == behind == 0 else (
        "fast-forward" if ahead == 0 and behind > 0 and not dirty else "manual")
    return mode, ahead, behind, dirty


def offer_update(git, project):
    command = [git, "-C", project]
    print("Installed revision:", read(command + ["rev-parse", "--short", "HEAD"]))
    try:
        upstream = read(command + ["rev-parse", "--abbrev-ref", "--symbolic-full-name", "@{upstream}"])
        if not upstream.startswith("origin/"):
            raise LauncherError("No origin tracking branch.")
        print(f"Checking GitHub ({upstream})...")
        env = dict(os.environ, GIT_TERMINAL_PROMPT="0")
        run(command + ["fetch", "--no-tags", "--prune", "origin"], env=env)
        remote = read(command + ["rev-parse", "--short", "--verify", upstream])
    except (subprocess.CalledProcessError, LauncherError):
        print("Cannot check GitHub or tracking branch is unavailable.")
        return confirm("Launch the current local version?")
    mode, ahead, behind, dirty = update_status(git, project, upstream)
    print("GitHub revision:", remote)
    if mode == "current":
        print("You are on the latest GitHub revision.")
        if dirty:
            print("Local uncommitted changes will be preserved.")
    elif mode == "fast-forward":
        print(f"Update available: {behind} new commit(s).")
        if confirm("Update now? Back up important worlds before changing versions."):
            # Re-check after confirmation; never merge over a newly dirty checkout.
            if update_status(git, project, upstream)[0] != "fast-forward":
                raise LauncherError("Checkout changed during confirmation. Retry when ready.")
            run(command + ["merge", "--ff-only", upstream])
            print("Project updated successfully.")
        else:
            print("Keeping the installed revision.")
    else:
        print(f"Local changes or commits prevent automatic update (ahead={ahead}, behind={behind}, dirty={dirty}).")
        print("No reset, stash, force-push or automatic commit will be performed.")
        return confirm("Launch your local working version?")
    return True


@contextlib.contextmanager
def project_lock(project):
    run_dir = project/"run"
    run_dir.mkdir(parents=True, exist_ok=True)
    lock = open(run_dir/".wahacraft-launch.lock", "a+b")
    try:
        try:
            fcntl.flock(lock.fileno(), fcntl.LOCK_EX | fcntl.LOCK_NB)
        except BlockingIOError as exc:
            raise LauncherError("Another Wahacraft setup or launcher is running.") from exc
        yield
    finally:
        lock.close()


def file_hash(path):
    digest = hashlib.sha512()
    with path.open("rb") as src:
        for block in iter(lambda: src.read(1024*1024), b""):
            digest.update(block)
    return digest.hexdigest()


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def safe_name(name):
    return isinstance(name, str) and bool(JAR.fullmatch(name))


def valid_hash(value):
    return isinstance(value, str) and bool(HASH.fullmatch(value))


def checked_file(path, digest):
    return (valid_hash(digest) and not path.is_symlink() and path.is_file()
            and file_hash(path) == digest.lower())


def safe_records(state):
    if not isinstance(state, dict) or not isinstance(state.get("files"), list):
        return []
    return [r for r in state["files"] if isinstance(r, dict)
            and safe_name(r.get("filename")) and valid_hash(r.get("sha512"))]


def cache_valid(state, manifest_hash, manifest, mod_dir):
    records = safe_records(state)
    return (isinstance(state, dict) and isinstance(state.get("files"), list)
            and state.get("manifestHash") == manifest_hash
            and len(records) == len(state["files"]) == len(manifest["mods"]) > 0
            and len({r["filename"].lower() for r in records}) == len(records)
            and all(checked_file(mod_dir/r["filename"], r["sha512"]) for r in records))


def check_conflicts(manifest, mod_dir, allowed):
    for file in mod_dir.iterdir():
        if file.suffix.lower() != ".jar":
            continue
        name = file.name
        if name.lower().startswith("geckolib"):
            raise LauncherError(f"Duplicate GeckoLib JAR: {file}. Move it out of run/mods; Gradle provides GeckoLib.")
        for mod in manifest["mods"]:
            if re.match("^" + re.escape(mod["filenamePrefix"]) + "[0-9]", name, re.I) and name not in allowed:
                raise LauncherError(f"Conflicting unmanaged mod: {file}. Move it out of run/mods; no files will be deleted.")


def allowed_url(url, host):
    u = urllib.parse.urlparse(url)
    return u.scheme == "https" and u.hostname == host and u.port in (None, 443) and not u.username and not u.password


def response(url, host, timeout):
    if not allowed_url(url, host):
        raise LauncherError(f"Unexpected download host: {url}")
    req = urllib.request.Request(url, headers={"User-Agent": AGENT})
    result = urllib.request.urlopen(req, timeout=timeout)
    if not allowed_url(result.geturl(), host):
        result.close()
        raise LauncherError("Unexpected final download host.")
    return result


def fetch_json(url):
    with response(url, "api.modrinth.com", 60) as src:
        return json.load(src)


def download_file(url, path):
    with response(url, "cdn.modrinth.com", 120) as src, path.open("xb") as dst:
        shutil.copyfileobj(src, dst)


def resolve_mods(manifest):
    resolved = []
    for mod in manifest["mods"]:
        project = urllib.parse.quote(mod["project"], safe="")
        version_id = urllib.parse.quote(mod["version"], safe="")
        version = fetch_json(f"https://api.modrinth.com/v2/project/{project}/version/{version_id}")
        if (mod["version"] not in (version.get("id"), version.get("version_number"))
                or manifest["minecraft"] not in version["game_versions"]
                or manifest["loader"] not in version["loaders"]):
            raise LauncherError(f"Incompatible pinned version for {mod['project']}.")
        primary = [f for f in version["files"] if f.get("primary") and safe_name(f.get("filename"))]
        if len(primary) != 1:
            raise LauncherError(f"Expected one primary JAR for {mod['project']}.")
        jar = primary[0]
        if not allowed_url(jar["url"], "cdn.modrinth.com") or not valid_hash(jar["hashes"]["sha512"]):
            raise LauncherError(f"Invalid download metadata for {mod['project']}.")
        resolved.append((version, jar))
    if not resolved or len({j["filename"].lower() for _,j in resolved}) != len(resolved):
        raise LauncherError("Empty or duplicate runtime mod manifest.")
    for version, _ in resolved:
        for dep in version.get("dependencies", []):
            if dep["dependency_type"] != "required":
                continue
            if not any((candidate["id"] == dep["version_id"] if dep.get("version_id")
                        else bool(dep.get("project_id")) and candidate.get("project_id") == dep["project_id"])
                       for candidate, _ in resolved):
                raise LauncherError(f"Required dependency not pinned for {version['id']}: {dep}.")
    return resolved


def sync_runtime_mods(project):
    manifest_path = project/MANIFEST
    manifest = read_json(manifest_path)
    manifest_hash = file_hash(manifest_path)
    run_dir = project/"run"
    mod_dir = run_dir/"mods"
    mod_dir.mkdir(parents=True, exist_ok=True)
    state_path = run_dir/".wahacraft-mods.json"
    try:
        state = read_json(state_path)
    except (OSError, ValueError):
        state = None
    if cache_valid(state, manifest_hash, manifest, mod_dir):
        check_conflicts(manifest, mod_dir, {r["filename"] for r in safe_records(state)})
        print("Runtime mods are up to date.")
        return
    print("Checking pinned runtime dependencies...")
    resolved = resolve_mods(manifest)
    old_names = {r["filename"] for r in safe_records(state)
                 if checked_file(mod_dir/r["filename"], r["sha512"])}
    new_names = {jar["filename"] for _,jar in resolved}
    check_conflicts(manifest, mod_dir, old_names | new_names)
    with tempfile.TemporaryDirectory(prefix="mod-stage-", dir=run_dir) as stage_dir:
        stage = Path(stage_dir)
        records = []
        for version, jar in resolved:
            name, digest = jar["filename"], jar["hashes"]["sha512"].lower()
            target = mod_dir/name
            if target.exists() or target.is_symlink():
                if not checked_file(target, digest):
                    raise LauncherError(f"Unexpected contents for {target}. Move it out of mods and retry.")
            else:
                print(f"Downloading {name}...")
                download_file(jar["url"], stage/name)
                if not checked_file(stage/name, digest):
                    raise LauncherError(f"SHA-512 verification failed: {name}")
            records.append({"filename": name, "sha512": digest, "versionId": version["id"]})
        # Only verified, previously managed files may be moved; all downloads
        # are staged and checked before the installed set is modified.
        backup = run_dir/"mod-backups"/uuid.uuid4().hex
        moved, installed = [], []
        try:
            for name in sorted(old_names - new_names):
                backup.mkdir(parents=True, exist_ok=True)
                os.replace(mod_dir/name, backup/name)
                moved.append(name)
            for name in sorted(new_names):
                if (stage/name).is_file():
                    if (mod_dir/name).exists() or (mod_dir/name).is_symlink():
                        raise LauncherError(f"Unexpected file appeared: {mod_dir/name}")
                    os.replace(stage/name, mod_dir/name)
                    installed.append(name)
            new_state = {"manifestHash": manifest_hash, "files": records}
            state_tmp = stage/"state.json"
            state_tmp.write_text(json.dumps(new_state, indent=2)+"\n", encoding="utf-8")
            os.replace(state_tmp, state_path)
        except BaseException:
            for name in installed:
                (mod_dir/name).unlink(missing_ok=True)
            for name in moved:
                os.replace(backup/name, mod_dir/name)
            raise
    print("Runtime dependencies installed and verified.")


def authorize_github(guest=False):
    if guest or not confirm("Sign in to GitHub to check collaborator access?"):
        print("Guest installation: pull/launch only.")
        return None, False
    gh = ensure_tool("gh", install=True)
    env = dict(os.environ, GH_HOST="github.com")
    for key in ("GH_TOKEN", "GITHUB_TOKEN", "GH_PROMPT_DISABLED"):
        env.pop(key, None)
    signed_in = subprocess.run([gh,"auth","status","--hostname","github.com"],
                               env=env, stdout=subprocess.DEVNULL,
                               stderr=subprocess.DEVNULL).returncode == 0
    if signed_in:
        user = read([gh,"api","--hostname","github.com","user","--jq",".login"], env=env)
        signed_in = confirm(f"Use existing GitHub account {user}?")
    if not signed_in:
        print("Complete authentication on the official GitHub browser page.")
        run([gh,"auth","login","--hostname","github.com","--git-protocol","https","--web"], env=env)
    account = json.loads(read([gh,"api","--hostname","github.com","user"], env=env))
    permission = read([gh,"api","--hostname","github.com",f"repos/{REPO}","--jq",".permissions.push"], env=env)
    if permission not in ("true", "false"):
        raise LauncherError("GitHub did not return a valid push permission.")
    can_push = permission == "true"
    if can_push:
        print("Collaborator detected. GitHub CLI can configure the credential helper for github.com on this Linux account.")
        can_push = confirm("Configure authenticated Git push access?")
        if can_push:
            run([gh,"auth","setup-git","--hostname","github.com"], env=env)
    return account, can_push


def configure_access(git, project, account, can_push):
    cmd = [git, "-C", project, "config", "--local"]
    if can_push:
        run(cmd + ["user.name", account["login"]])
        run(cmd + ["user.email", f"{account['id']}+{account['login']}@users.noreply.github.com"])
        run(cmd + ["push.default", "simple"])
        run(cmd + ["--replace-all", "remote.origin.pushurl", URL])
    else:
        run(cmd + ["--replace-all", "remote.origin.pushurl", "disabled://wahacraft-read-only"])
    access = "collaborator" if can_push else "read-only"
    run(cmd + ["wahacraft.access", access])
    return access


def desktop_entry(project):
    # The application-menu entry is sufficient for desktop environments
    # implementing the freedesktop standard. No desktop trust prompt needed.
    path = str(project/"Launch-Wahacraft.sh")
    if any(c in path for c in "\r\n\0"):
        raise LauncherError("Unsupported control character in install path.")
    # Escape the Exec argument for Desktop Entry quoting, not a shell.
    # The desktop parser performs general string unescaping before Exec parsing.
    quoted = '"' + ''.join(('\\' + c) if c in '\\"$`' else ('%%' if c == '%' else c)
                          for c in path) + '"'
    quoted = quoted.replace("\\", "\\\\")
    return ("[Desktop Entry]\nType=Application\nName=Wahacraft\n"
            "Comment=Launch Wahacraft and check GitHub updates\n"
            f"Exec=bash {quoted}\nTerminal=true\nCategories=Game;\n"
            "Icon=applications-games\n")


def create_shortcut(project):
    data_home = Path(os.environ.get("XDG_DATA_HOME") or (Path.home()/".local/share"))
    apps = data_home/"applications"
    apps.mkdir(parents=True, exist_ok=True)
    dest = apps/"wahacraft.desktop"
    dest.write_text(desktop_entry(project), encoding="utf-8")
    print(f"Created application-menu shortcut: {dest}")


def install(args):
    print("=== WAHACRAFT / LINUX SETUP ===")
    if os.geteuid() == 0:
        raise LauncherError("Run setup as your normal Linux user, not root; it will request sudo only for missing packages.")
    default = str(Path.home()/"Wahacraft")
    location = args.path or input(f"Installation folder [{default}] ").strip() or default
    project = Path(os.path.expandvars(location)).expanduser().resolve()
    branch = args.branch or input("Git branch [main] (test branch only if requested) ").strip() or "main"
    git = ensure_tool("git", install=True)
    if branch.startswith("-"):
        raise LauncherError("Invalid branch name.")
    run([git, "check-ref-format", "--branch", branch])
    use_java21(install=True)
    account, can_push = authorize_github(args.guest)
    if (project/".git").exists():
        assert_project(git, project)
        print("Using existing checkout: no reset, branch switch or automatic pull.")
    else:
        if project.exists() and (not project.is_dir() or any(project.iterdir())):
            raise LauncherError("Install folder is not empty and not a Wahacraft checkout.")
        project.parent.mkdir(parents=True, exist_ok=True)
        run([git, "clone", "--branch", branch, "--", URL, project])
    assert_project(git, project)
    if not (project/"Launch-Wahacraft.sh").is_file() or not (project/"tools/linux/launcher.py").is_file():
        raise LauncherError("This branch has no Linux launcher. Select the Linux launcher test branch or update main.")
    with project_lock(project):
        access = configure_access(git, project, account, can_push)
        sync_runtime_mods(project)
        print("Preparing project. First Gradle downloads can take several minutes.")
        run(["bash", project/"gradlew", "classes"], cwd=project)
    try:
        create_shortcut(project)
    except (OSError, LauncherError) as exc:
        print(f"Could not create optional application shortcut: {exc}")
    print(f"Setup complete: {project}")
    print(f"Repository access: {access}")
    print("Use the Wahacraft application-menu entry or Launch-Wahacraft.sh.")
    if not args.no_launch and confirm("Launch the game now?"):
        run(["bash", project/"Launch-Wahacraft.sh"])


def launch(args):
    project = PROJECT_ROOT
    print("=== WAHACRAFT / LINUX LAUNCHER ===")
    if os.geteuid() == 0:
        raise LauncherError("Launch the game as your normal Linux user, not root.")
    git = ensure_tool("git")
    assert_project(git, project)
    use_java21()
    updated = False
    with project_lock(project):
        if not args.skip_update:
            before = read([git, "-C", project, "rev-parse", "HEAD"])
            if not offer_update(git, project):
                return
            updated = before != read([git, "-C", project, "rev-parse", "HEAD"])
        if not updated:
            sync_runtime_mods(project)
            print("Starting Minecraft...")
            run(["bash", project/"gradlew", "runClient"], cwd=project)
    if updated:
        # Re-enter the checked-out launcher to use updated dependency code too.
        # Release the lock before re-entering; the new process acquires it.
        os.execv(sys.executable, [sys.executable, str(project/"tools/linux/launcher.py"),
                                  "launch", "--skip-update"])


def main():
    if sys.version_info < (3, 8):
        print("Python 3.8 or newer is required.", file=sys.stderr)
        return 1
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    setup = commands.add_parser("install")
    setup.add_argument("--path", help="installation directory")
    setup.add_argument("--branch", help="branch to clone (default: main)")
    setup.add_argument("--guest", action="store_true", help="skip GitHub authentication")
    setup.add_argument("--no-launch", action="store_true", help="prepare without starting Minecraft")
    start = commands.add_parser("launch")
    start.add_argument("--skip-update", action="store_true", help="skip Git fetch and update prompt")
    args = parser.parse_args()
    try:
        (install if args.command == "install" else launch)(args)
        return 0
    except (LauncherError, OSError, ValueError, KeyError, TypeError,
            subprocess.CalledProcessError, EOFError, KeyboardInterrupt) as exc:
        print(f"Launcher error: {exc or 'cancelled'}", file=sys.stderr)
        if args.command == "launch":
            print(f"Game logs: {PROJECT_ROOT/'run/logs'}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
