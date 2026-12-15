"""Build a local APK from a JDK and Android SDK, without a dependency download."""
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
ANDROID = ROOT / "app/src/main"
BUILD = ROOT / "build"
SDK = Path(os.environ.get("ANDROID_HOME", Path.home() / "Android/Sdk"))
TOOLS = SDK / "build-tools" / os.environ.get("BUILD_TOOLS", "36.0.0")
PLATFORM = SDK / "platforms" / os.environ.get("ANDROID_PLATFORM", "android-37.0") / "android.jar"


def run(*args):
    subprocess.run([str(a) for a in args], check=True)


def build():
    BUILD.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=BUILD) as directory:
        work = Path(directory)
        apk = work / "base.apk"
        resources = []
        if (ANDROID / "res").is_dir():
            compiled = work / "resources.zip"
            run(TOOLS / "aapt2", "compile", "--dir", ANDROID / "res", "-o", compiled)
            resources.append(compiled)
        run(TOOLS / "aapt2", "link", "-I", PLATFORM, "--manifest",
            ANDROID / "AndroidManifest.xml", "-o", apk, *resources)
        sources = sorted((ANDROID / "java").rglob("*.java"))
        if sources:
            classes = work / "classes"
            classes.mkdir()
            run("javac", "--release", "8", "-cp", PLATFORM, "-d", classes, *sources)
            run(TOOLS / "d8", "--min-api", "28", "--lib", PLATFORM, "--output", work,
                *sorted(classes.rglob("*.class")))
            with ZipFile(apk, "a") as archive:
                archive.write(work / "classes.dex", "classes.dex")
        aligned = work / "aligned.apk"
        run(TOOLS / "zipalign", "-f", "4", apk, aligned)
        key = BUILD / "development.p12"
        if not key.exists():
            run("keytool", "-genkeypair", "-keystore", key, "-storetype", "PKCS12",
                "-storepass", "android", "-keypass", "android", "-alias", "development",
                "-keyalg", "RSA", "-keysize", "2048", "-validity", "10000",
                "-dname", "CN=Local GlideKey Development")
        result = work / "glidekey-debug.apk"
        run(TOOLS / "apksigner", "sign", "--ks", key, "--ks-pass", "pass:android",
            "--out", result, aligned)
        run(TOOLS / "apksigner", "verify", result)
        shutil.copyfile(result, BUILD / result.name)
        print(BUILD / result.name)


if __name__ == "__main__":
    build()
